package za.co.neroland.nerodecor.content.block.furniture;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The {@code look} a piece of furniture can be switched to with an empty hand. Each kind has its own set. */
public final class Looks {

    private Looks() {
    }

    public enum Counter implements StringRepresentable {
        DRAWERS, CUPBOARD, SINK, SHELF;

        public static final EnumProperty<Counter> LOOK = EnumProperty.create("look", Counter.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Tableware implements StringRepresentable {
        PLATES, MUGS, PLACE_SETTING, FRUIT_BOWL;

        public static final EnumProperty<Tableware> LOOK = EnumProperty.create("look", Tableware.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Shelf implements StringRepresentable {
        BOOKS, MODELS, PLANTS, EMPTY;

        public static final EnumProperty<Shelf> LOOK = EnumProperty.create("look", Shelf.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Picture implements StringRepresentable {
        NEBULA, RINGED_PLANET, STATION, COMET, LAUNCH, MOON_BASE, GALAXY, SUNRISE;

        public static final EnumProperty<Picture> LOOK = EnumProperty.create("look", Picture.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Glassware implements StringRepresentable {
        FLASKS, TEST_TUBES, BURNER, SAMPLES;

        public static final EnumProperty<Glassware> LOOK = EnumProperty.create("look", Glassware.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Whiteboard implements StringRepresentable {
        FORMULAS, STAR_MAP, ROCKET, BLANK;

        public static final EnumProperty<Whiteboard> LOOK = EnumProperty.create("look", Whiteboard.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
