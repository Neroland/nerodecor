package za.co.neroland.nerodecor.telemetry;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import za.co.neroland.nerolandcore.telemetry.RegistrationKnockOn;

/**
 * Log4j2 appender that feeds {@link NeroDecorTelemetry}. Minecraft routes essentially every failure
 * through log4j, so listening on the root logger catches NeroDecor failures without mixins. Filtering
 * (NeroDecor-only), de-dup, rate-limiting and PII scrubbing all happen in {@link NeroDecorTelemetry};
 * this only selects candidate log events.
 */
final class SentryLogAppender extends AbstractAppender {

    SentryLogAppender() {
        super("NeroDecorSentry", null, null, true, Property.EMPTY_ARRAY);
    }

    /**
     * Never throws: this appender sits on the root logger, so an exception here would turn another mod's
     * ordinary error log into a game crash.
     */
    @Override
    public void append(LogEvent event) {
        try {
            appendGuarded(event);
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            // Telemetry is best effort; drop this event.
        }
    }

    private static void appendGuarded(LogEvent event) {
        if (!NeroDecorTelemetry.isActive()) {
            return;
        }
        Level level = event.getLevel();
        if (!level.isMoreSpecificThan(Level.ERROR)) {
            return;
        }
        Throwable thrown = event.getThrown();
        if (thrown != null) {
            // Seen first: a failed registration of another mod explains the errors that follow it.
            RegistrationKnockOn.observe(thrown);
            if (NeroDecorTelemetry.touchesNeroDecor(thrown)) {
                NeroDecorTelemetry.capture(thrown);
            }
        } else if (level == Level.FATAL) {
            String message = event.getMessage() == null ? null : event.getMessage().getFormattedMessage();
            if (message != null && message.contains("za.co.neroland.nerodecor")) {
                NeroDecorTelemetry.captureMessage(message);
            }
        }
    }
}
