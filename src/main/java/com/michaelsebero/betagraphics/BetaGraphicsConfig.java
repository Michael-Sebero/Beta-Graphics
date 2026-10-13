package com.michaelsebero.betagraphics;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;

/**
 * config/betagraphics.cfg
 *
 * Every option defaults to Beta 1.7.3 behaviour. Options without
 * {@link Config.RequiresMcRestart} apply immediately, including from the
 * in-game Mods > Beta Graphics > Config screen.
 */
@Config(modid = BetaGraphicsMod.MOD_ID, name = BetaGraphicsMod.MOD_ID)
public final class BetaGraphicsConfig {

    private BetaGraphicsConfig() {}

    @Config.Comment("Sky, sun, moon and star rendering.")
    public static final Sky sky = new Sky();

    @Config.Comment("Lighting and smooth lighting.")
    public static final Lighting lighting = new Lighting();

    @Config.Comment("Entity, item and weather rendering.")
    public static final Entities entities = new Entities();

    @Config.Comment("Internal bookkeeping. Not meant to be edited.")
    public static final Defaults defaults = new Defaults();

    public static final class Sky {
        @Config.Comment({
            "Show the moon cycling through its eight phases like modern Minecraft.",
            "Beta 1.7.3 had no moon phases: it always drew a full moon."
        })
        public boolean vanillaMoonPhases = false;

        @Config.Comment({
            "Move the sun and moon along Beta's north-south arc.",
            "Beta 1.7.3 rotated the celestial bodies about the X axis only, so",
            "(in modern coordinates) the sun rose in the north and set in the south.",
            "Disable to keep the modern east-west path."
        })
        public boolean betaSunPath = true;
    }

    public static final class Lighting {
        @Config.Comment({
            "Give opaque blocks Beta's smooth-lighting occlusion strength.",
            "Beta averaged the brightness of the four blocks around each vertex, and",
            "an opaque block contributed lightBrightnessTable[0] (0.05), so inner",
            "corners were darker than modern smooth lighting (which uses 0.2).",
            "Transparent full cubes such as glass no longer darken corners at all,",
            "matching Beta, where light passed through them."
        })
        public boolean betaAmbientOcclusion = true;
    }

    public static final class Entities {
        @Config.Comment({
            "Render dropped items and thrown items (snowballs, eggs, potions...) the",
            "Beta way: flat camera-facing sprites for items, quarter-size spinning",
            "cubes for blocks, Beta's hover height and Beta's stack-size copy counts."
        })
        public boolean betaItemRendering = true;

        @Config.Comment({
            "Draw rain and snow as Beta's fixed crossed sheets, lit by sky light only.",
            "Disable to keep the modern camera-facing precipitation."
        })
        public boolean betaWeather = true;

        @Config.Comment({
            "Remove the pig's snout. Beta's pig model had none, and the bundled Beta",
            "pig texture has no snout artwork. Disable if a resource pack supplies a",
            "modern pig texture."
        })
        @Config.RequiresMcRestart
        public boolean betaPigModel = true;
    }

    public static final class Defaults {
        @Config.Comment({
            "Set to true after the mod has applied its one-time smooth lighting",
            "default. Once true, the player's own setting is never overridden again."
        })
        public boolean aoDefaultApplied = false;
    }

    /** Writes the in-memory values back to disk. */
    public static void save() {
        ConfigManager.sync(BetaGraphicsMod.MOD_ID, Config.Type.INSTANCE);
    }
}
