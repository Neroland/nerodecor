package za.co.neroland.nerodecor.telemetry;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;

import io.sentry.IScopes;
import io.sentry.Scope;
import io.sentry.Scopes;
import io.sentry.SentryClient;
import io.sentry.SentryEvent;
import io.sentry.SentryLevel;
import io.sentry.SentryOptions;
import io.sentry.UncaughtExceptionHandlerIntegration;
import io.sentry.protocol.Message;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.SentryStackFrame;
import io.sentry.protocol.SentryStackTrace;

import za.co.neroland.nerolandcore.telemetry.RegistrationKnockOn;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.config.NeroDecorConfig;
import za.co.neroland.nerodecor.platform.Services;

/**
 * Crash/error reporting for NeroDecor via Sentry (EU ingest), built to satisfy both the CurseForge
 * moderation rule (external analytics must be disclosed and opt-out-able) and POPIA/GDPR
 * data-minimisation — the same shape as the other Neroland mods:
 *
 * <ul>
 *   <li><b>Opt-out:</b> gated on {@code telemetryEnabled} in {@link NeroDecorConfig} (default ON,
 *       disclosed). Set it false to stop reporting (takes effect on restart).</li>
 *   <li><b>NeroDecor errors only:</b> {@code beforeSend} drops any event whose stack trace does not
 *       touch {@code za.co.neroland.nerodecor}.</li>
 *   <li><b>No personal data:</b> {@code sendDefaultPii=false} (no IP), no server/host name, no user
 *       identity, and OS-account names are scrubbed from file paths. Remaining payload: stack trace,
 *       mod/MC/loader/OS/Java versions.</li>
 *   <li><b>Bounded volume:</b> per-session de-duplication plus a hard cap of
 *       {@value #MAX_EVENTS_PER_SESSION} events per game session.</li>
 * </ul>
 *
 * <p>{@link #init()} is called once per loader at bootstrap and reads loader facts through
 * {@link Services#PLATFORM}. Dev/IDE runs report too, tagged {@code environment=development} so they
 * stay out of release metrics. Automated test runs (game tests, client game tests, CI) never report:
 * see {@link #automatedTestRun()}.</p>
 */
public final class NeroDecorTelemetry {

    /** Sentry DSN — a public client key (write-only ingest), safe to ship in the jar. */
    private static final String DSN =
            "https://b156e2925cbfadd003edafbedfbf4afc@o4511183823241216.ingest.de.sentry.io/4511747479240784";

    /** Stack traces must contain this package for an event to be sent. */
    private static final String PACKAGE_MARKER = "za.co.neroland.nerodecor";

    /** Hard cap on events per game session (data minimisation + noise control). */
    private static final int MAX_EVENTS_PER_SESSION = 10;

    /** Cap on how many mod ids are attached as crash context (payload bound). */
    private static final int MAX_MODS_REPORTED = 300;

    /** Masks OS-account names in Windows/macOS/Linux home-directory paths. */
    private static final Pattern USER_PATH =
            Pattern.compile("(?i)(?:[A-Z]:)?[/\\\\](?:Users|home)[/\\\\][^/\\\\\\s:;,'\"]+");

    /** Player / entity UUIDs (personal data under POPIA + GDPR). */
    private static final Pattern UUID_TEXT =
            Pattern.compile("(?i)\\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\b");

    /** NBT int-array UUIDs ({@code [I; a, b, c, d]}), the form a UUID takes inside a saved-data dump. */
    private static final Pattern UUID_INT_ARRAY = Pattern.compile(
            "\\[I;\\s*-?\\d+\\s*,\\s*-?\\d+\\s*,\\s*-?\\d+\\s*,\\s*-?\\d+\\s*]");

    /** World coordinates: {@code BlockPos{x=1, y=2, z=3}}, {@code x=1, y=2, z=3} and {@code [1, 2, 3]} triples. */
    private static final Pattern COORDINATES = Pattern.compile(
            "(?i)(?:BlockPos\\{\\s*)?x\\s*=\\s*-?\\d+(?:\\.\\d+)?\\s*,\\s*y\\s*=\\s*-?\\d+(?:\\.\\d+)?\\s*,\\s*z\\s*=\\s*"
                    + "-?\\d+(?:\\.\\d+)?\\s*}?|\\[\\s*-?\\d+\\s*,\\s*-?\\d+\\s*,\\s*-?\\d+\\s*]");

    private static volatile boolean active;
    private static final AtomicInteger eventsSent = new AtomicInteger();
    private static final Set<String> seenFingerprints = ConcurrentHashMap.newKeySet();
    private static SentryLogAppender appender;
    /**
     * NeroDecor's own Sentry scopes and client, never the global {@code Sentry} hub: every Nero mod bundles the
     * same Sentry jar, and a global {@code Sentry.init} by any of them would replace the others' client.
     * {@code null} until {@link #start()} succeeds.
     */
    private static volatile IScopes scopes;
    /** Process lifetime; a field so ecj does not flag it as a leaked resource. */
    private static UncaughtExceptionHandlerIntegration uncaughtHandler;

    private NeroDecorTelemetry() {
    }

    /**
     * Called once per loader at bootstrap. Starts reporting iff the player has not opted out
     * ({@code telemetryEnabled=true}, the default). Dev (IDE) runs also report, tagged
     * {@code environment=development} so they are trivially filtered out of production metrics.
     */
    public static void init() {
        if (!NeroDecorConfig.isTelemetryEnabled()) {
            return;
        }
        String testRun = automatedTestRun();
        if (testRun != null) {
            NeroDecorCommon.LOGGER.info("[NeroDecor] Telemetry off for this run ({}).", testRun);
            return;
        }
        start();
    }

    /** Mod ids of the test-only harness mods (NeoForge GameTest server, Fabric client game tests). */
    private static final String[] TEST_HARNESS_MODS = {"nerodecor_gametest", "nerodecor_showcase"};

    /**
     * Why this launch is an automated test run that must never report (a deliberately failing assertion or a
     * half-built test world is not a player's crash), or {@code null} for a normal client/server, dev runs
     * included. Checks an explicit {@code -Dnerodecor.telemetry.disabled=true}, the loaders' game-test switches,
     * CI, and the test harness mods being loaded.
     */
    static String automatedTestRun() {
        if (Boolean.getBoolean("nerodecor.telemetry.disabled")) {
            return "nerodecor.telemetry.disabled";
        }
        // Not forge.enabledGameTestNamespaces: the Forge build sets it on every dev run, client included.
        if (System.getProperty("neoforge.enabledGameTestNamespaces") != null
                || System.getProperty("neoforge.gameTestServer") != null) {
            return "game test server";
        }
        if (System.getProperty("fabric.client.gametest") != null || System.getProperty("fabric-api.gametest") != null) {
            return "fabric game test";
        }
        if (System.getenv("CI") != null) {
            return "CI";
        }
        try {
            for (String mod : TEST_HARNESS_MODS) {
                if (Services.PLATFORM.isModLoaded(mod)) {
                    return "test harness mod loaded";
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // Mod list not available this early; the system-property checks above still apply.
        }
        return null;
    }

    private static synchronized void start() {
        if (active) {
            return;
        }
        String modVersion = Services.PLATFORM.getModVersion();
        boolean dev = Services.PLATFORM.isDevelopmentEnvironment();
        SentryOptions options = baseOptions(modVersion, dev ? "development" : environmentOf(modVersion));
        options.setBeforeSend((event, hint) -> ForeignMixinFailure.matches(event)
                || RegistrationKnockOn.matches(event.getThrowable()) ? null : filterAndScrub(event));
        IScopes own = isolatedScopes(options, "nerodecor");
        scopes = own;
        own.configureScope(scope -> {
            scope.setTag("loader", Services.PLATFORM.getPlatformName().toLowerCase(Locale.ROOT));
            scope.setTag("mc_side", Services.PLATFORM.isClient() ? "client" : "dedicated_server");
            scope.setTag("build", dev ? "development" : "production");
            scope.setTag("mc_version", minecraftVersion());
            // Client-local render toggles — surfaces crashes tied to a non-default rendering config.
            scope.setTag("cfg_connected_textures", Boolean.toString(NeroDecorConfig.connectedTexturesEnabled()));
            scope.setTag("cfg_emissive", Boolean.toString(NeroDecorConfig.emissiveRenderingEnabled()));
            // Loaded-mod list (public manifest ids + versions only) for mod-conflict triage.
            try {
                List<String> mods = Services.PLATFORM.getLoadedModIds();
                if (mods != null && !mods.isEmpty()) {
                    if (mods.size() > MAX_MODS_REPORTED) {
                        mods = mods.subList(0, MAX_MODS_REPORTED);
                    }
                    scope.setTag("mod_count", Integer.toString(mods.size()));
                    java.util.Map<String, Object> modContext = new java.util.HashMap<>();
                    modContext.put("count", mods.size());
                    modContext.put("ids", mods);
                    scope.setContexts("loaded_mods", modContext);
                }
            } catch (RuntimeException | LinkageError e) {
                // Mod list not available this early — skip it; the rest of the report is unaffected.
            }
        });
        // Manual release-health session for this play session; closed on a clean JVM shutdown.
        own.startSession();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                own.endSession();
                own.flush(2000L);
            } catch (RuntimeException ignored) {
                // best-effort flush on shutdown
            }
        }, "nerodecor-sentry-shutdown"));
        if (appender == null) {
            appender = new SentryLogAppender();
            appender.start();
            ((org.apache.logging.log4j.core.Logger) LogManager.getRootLogger()).addAppender(appender);
        }
        active = true;
        NeroDecorCommon.LOGGER.info(
                "[NeroDecor] Telemetry enabled (anonymous error reports, EU servers; opt out via "
                        + "telemetryEnabled=false in the NeroDecor config).");
    }

    /**
     * NeroDecor's Sentry options. Nothing identifying is ever sent: no IP or identity, no server name, and no
     * breadcrumbs at all (they could carry log lines with player-typed text or positions). The shutdown hook is ours
     * and never closes the global hub, which may belong to another mod. Release health is managed by hand (random
     * per-launch session, not linked).
     */
    static SentryOptions baseOptions(String modVersion, String environment) {
        SentryOptions options = new SentryOptions();
        options.setDsn(DSN);
        options.setRelease("nerodecor@" + modVersion);
        options.setEnvironment(environment);
        // POPIA/GDPR: never store the sender's IP address or identity.
        options.setSendDefaultPii(false);
        // The machine's hostname is identifying; never attach it.
        options.setAttachServerName(false);
        options.setMaxBreadcrumbs(0);
        options.setEnableUncaughtExceptionHandler(true);
        options.setEnableShutdownHook(false);
        options.setEnableAutoSessionTracking(false);
        return options;
    }

    /**
     * Scopes bound to a client of NeroDecor's own, independent of the global {@code Sentry} hub. The options are
     * activated here (what {@code Sentry.init} would otherwise do), and the uncaught-exception handler chains to
     * whichever handler was installed before it.
     */
    static IScopes isolatedScopes(SentryOptions options, String creator) {
        options.activate();
        Scopes own = new Scopes(new Scope(options), new Scope(options), new Scope(options), creator);
        own.bindClient(new SentryClient(options));
        if (options.isEnableUncaughtExceptionHandler()) {
            uncaughtHandler = new UncaughtExceptionHandlerIntegration();
            uncaughtHandler.register(own, options);
        }
        return own;
    }

    static boolean isActive() {
        return active;
    }

    /** Capture an exception already known to touch NeroDecor code. */
    static void capture(Throwable t) {
        IScopes s = scopes;
        if (!active || s == null || t == null) {
            return;
        }
        s.captureException(t);
    }

    /** Capture a handled exception if it is still clearly from NeroDecor code. */
    public static void captureHandledException(Throwable t) {
        if (t != null && touchesNeroDecor(t)) {
            capture(t);
        }
    }

    /** Capture a (scrubbed, truncated) FATAL log line that names NeroDecor without a throwable. */
    static void captureMessage(String message) {
        IScopes s = scopes;
        if (!active || s == null) {
            return;
        }
        String scrubbed = scrub(message);
        if (scrubbed.length() > 4000) {
            scrubbed = scrubbed.substring(0, 4000) + "…[truncated]";
        }
        SentryEvent event = new SentryEvent();
        event.setLevel(SentryLevel.FATAL);
        Message msg = new Message();
        msg.setFormatted(scrubbed);
        event.setMessage(msg);
        s.captureEvent(event);
    }

    /** Most throwables {@link #touchesNeroDecor} inspects; a cause/suppressed graph can be cyclic or very wide. */
    static final int MAX_THROWABLES = 64;

    /**
     * True if any frame of the throwable (or its causes/suppressed) is NeroDecor code. Walks the graph
     * iteratively with an identity set, so a cycle (an exception suppressed by its own cause, as log4j and
     * some render mods produce) can never recurse without end.
     */
    static boolean touchesNeroDecor(Throwable root) {
        if (root == null) {
            return false;
        }
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Throwable> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty() && seen.size() < MAX_THROWABLES) {
            Throwable t = queue.poll();
            if (!seen.add(t)) {
                continue;
            }
            for (StackTraceElement el : t.getStackTrace()) {
                if (el.getClassName().startsWith(PACKAGE_MARKER)) {
                    return true;
                }
            }
            Throwable cause = t.getCause();
            if (cause != null) {
                queue.add(cause);
            }
            for (Throwable s : t.getSuppressed()) {
                if (s != null) {
                    queue.add(s);
                }
            }
        }
        return false;
    }

    /**
     * The single privacy/noise gate every outgoing event passes through: keep only NeroDecor-related
     * events, de-duplicate, rate-limit, and scrub PII. Returning {@code null} drops the event.
     */
    private static SentryEvent filterAndScrub(SentryEvent event) {
        if (!isNeroDecorRelated(event)) {
            return null;
        }
        String fingerprint = fingerprintOf(event);
        if (!seenFingerprints.add(fingerprint)) {
            return null; // already reported this session
        }
        if (eventsSent.incrementAndGet() > MAX_EVENTS_PER_SESSION) {
            return null;
        }
        // POPIA/GDPR scrubbing: no user identity, no hostname, no OS-account names in paths.
        event.setUser(null);
        event.setServerName(null);
        event.setBreadcrumbs(null);
        List<SentryException> scrubExceptions = event.getExceptions();
        if (scrubExceptions != null) {
            for (SentryException ex : scrubExceptions) {
                String value = ex.getValue();
                if (value != null) {
                    ex.setValue(scrub(value));
                }
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        frame.setAbsPath(null);
                    }
                }
            }
        }
        Message message = event.getMessage();
        if (message != null && message.getFormatted() != null) {
            message.setFormatted(scrub(message.getFormatted()));
        }
        return event;
    }

    private static boolean isNeroDecorRelated(SentryEvent event) {
        Throwable t = event.getThrowable();
        if (t != null && touchesNeroDecor(t)) {
            return true;
        }
        List<SentryException> exceptions = event.getExceptions();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames == null) {
                    continue;
                }
                for (SentryStackFrame frame : frames) {
                    String module = frame.getModule();
                    if (module != null && module.startsWith(PACKAGE_MARKER)) {
                        return true;
                    }
                }
            }
        }
        Message message = event.getMessage();
        String formatted = message == null ? null : message.getFormatted();
        return formatted != null && formatted.contains(PACKAGE_MARKER);
    }

    private static String fingerprintOf(SentryEvent event) {
        StringBuilder sb = new StringBuilder();
        List<SentryException> exceptions = event.getExceptions();
        Message message = event.getMessage();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                sb.append(ex.getType()).append('|');
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        String module = frame.getModule();
                        if (module != null && module.startsWith(PACKAGE_MARKER)) {
                            sb.append(module).append(':').append(frame.getLineno()).append('|');
                        }
                    }
                }
            }
        } else if (message != null) {
            String formatted = message.getFormatted();
            if (formatted != null) {
                sb.append(formatted, 0, Math.min(200, formatted.length()));
            }
        }
        return sb.toString();
    }

    /**
     * The running Minecraft version, read from the loader's mod list (where "minecraft" is always
     * present) so we stay off version-specific vanilla APIs. "unknown" if unavailable.
     */
    private static String minecraftVersion() {
        try {
            for (String mod : Services.PLATFORM.getLoadedModIds()) {
                if (mod.startsWith("minecraft ")) {
                    return mod.substring("minecraft ".length());
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // fall through to unknown
        }
        return "unknown";
    }

    /** Maps the mod version's release channel to a Sentry environment. */
    private static String environmentOf(String version) {
        String v = version.toLowerCase(Locale.ROOT);
        if (v.contains("-alpha")) {
            return "alpha";
        }
        if (v.contains("-beta")) {
            return "beta";
        }
        return "production";
    }

    /**
     * Replaces home-directory paths (which contain the OS account name), UUIDs and world coordinates with neutral
     * markers. Exception values and FATAL messages pass through here before they leave the machine.
     */
    static String scrub(String text) {
        String out = USER_PATH.matcher(text).replaceAll("/~");
        out = UUID_TEXT.matcher(out).replaceAll("<uuid>");
        out = UUID_INT_ARRAY.matcher(out).replaceAll("<uuid>");
        return COORDINATES.matcher(out).replaceAll("<pos>");
    }
}
