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

    @Config.Comment("World colours.")
    public static final World world = new World();

    @Config.Comment("Menus, tooltips and the item durability bar.")
    public static final Gui gui = new Gui();

    @Config.Comment("Internal bookkeeping. Not meant to be edited.")
    public static final Defaults defaults = new Defaults();

    public static final class Sky {
        @Config.Comment({
            "Show the moon cycling through its eight phases like modern Minecraft (the default).",
            "Disable for Beta 1.7.3's moon, which was always full."
        })
        public boolean vanillaMoonPhases = true;

        @Config.Comment({
            "Move the sun and moon along Beta's north-south arc.",
            "Beta 1.7.3 rotated the celestial bodies about the X axis only, so",
            "(in modern coordinates) the sun rose in the north and set in the south.",
            "Disable to keep the modern east-west path."
        })
        public boolean betaSunPath = true;

        @Config.Comment({
            "Draw clouds like Beta: Fancy (3D) clouds with Fancy graphics, flat clouds with Fast,",
            "at every render distance (1.12.2 hides them below 4 chunks). Clouds set to OFF stay off."
        })
        public boolean betaClouds = true;
    }

    public static final class Lighting {
        @Config.Comment({
            "Use Beta's smooth lighting exactly. Beta averaged the brightness of the four",
            "blocks in front of each face corner (an opaque block counts as the darkest",
            "level), baked it into the block's colours and re-rendered the world at every",
            "step of dusk and dawn. Disable for 1.12.2's smooth lighting."
        })
        public boolean betaAmbientOcclusion = true;

        @Config.Comment({
            "Light mobs, players and items the Beta way: brightness is read two thirds of the way",
            "up the hitbox (1.12.2 reads at eye height), burning entities aren't drawn full-bright,",
            "and spider eyes fade in with darkness instead of always glowing."
        })
        public boolean betaEntityLighting = true;

        @Config.Comment({
            "Let the Brightness slider in Video Settings brighten the world, as in 1.12.2.",
            "Beta 1.7.3 had no brightness setting (it arrived in Beta 1.8), so by default the",
            "slider does nothing and the world is exactly as bright as it was in Beta."
        })
        public boolean vanillaBrightnessSlider = false;

        @Config.Comment({
            "Light up torches, lava and other light sources that arrive without light. Structures and",
            "lava lakes generated next to unloaded chunks are often saved unlit, and 1.12.2 only repairs",
            "them a few blocks at a time over many minutes. Client-side: the save isn't changed."
        })
        public boolean repairUnlitLightSources = true;
    }

    public static final class Entities {
        @Config.Comment({
            "Render dropped items and thrown items (snowballs, eggs, potions...) the",
            "Beta way: flat camera-facing sprites for items, quarter-size spinning",
            "cubes for blocks, Beta's hover height and Beta's stack-size copy counts."
        })
        public boolean betaItemRendering = true;

        @Config.Comment({
            "Hold items the Beta way, in first and third person: Beta's fixed tilts and sizes",
            "instead of each model's display transform, and no lowering of the held item after",
            "every swing (the 1.9 attack cooldown). Bows, shields, the off hand and items being",
            "used keep their modern look."
        })
        public boolean betaHeldItems = true;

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

        @Config.Comment({
            "Draw boats as Beta's five-plank hull with Beta's boat texture, for every wood type.",
            "1.12.2 uses the larger 1.9 boat with paddles. Beta also let water show inside the boat."
        })
        public boolean betaBoat = true;

        @Config.Comment({
            "Only draw entity shadows with Fancy graphics, as Beta did. Fast graphics had no shadows.",
            "The separate Entity Shadows video setting still applies."
        })
        public boolean betaShadowsFancyOnly = true;

        @Config.Comment({
            "Beta's mob models where 1.12.2 changed them: zombies (and pigmen) hold their arms straight",
            "out and swing them up, cows have Beta's horns and udder, wolves sit one pixel off-centre",
            "like Beta's model with no collar, sheep wool uses Beta's fleece colours (white wool pure white),",
            "and no arrows are drawn stuck in players or mobs."
        })
        @Config.RequiresMcRestart
        public boolean betaMobModels = true;

        @Config.Comment({
            "Keep the field of view fixed while sprinting, flying or under speed effects, as in Beta",
            "(which had none of these). Zooming with a bow still works."
        })
        public boolean betaFov = true;

        @Config.Comment("Tint hurt and dying mobs red at Beta's 40% strength (1.12.2 uses 30%).")
        public boolean betaHurtFlash = true;
    }

    public static final class World {
        @Config.Comment({
            "Leave water untinted. Beta's water block always used colour 0xFFFFFF; 1.12.2 tints it",
            "by biome (swamps, and every Biomes O' Plenty biome with custom water). Applies to newly",
            "rendered chunks; press F3+A to refresh the whole view."
        })
        public boolean betaWaterColor = true;

        @Config.Comment({
            "Generate fire the way Beta did: a heat field rising and cooling every tick,",
            "instead of 1.12.2's hand-drawn animation. Takes effect after F3+T."
        })
        public boolean betaFire = true;

        @Config.Comment({
            "Use Beta's generated swirling Nether portal texture instead of 1.12.2's.",
            "Takes effect after F3+T."
        })
        public boolean betaPortal = true;

        @Config.Comment({
            "Draw beds as Beta's block bed (a slab-height block with the legs painted on its sides,",
            "always red) and the bed item as Beta's flat icon. The item changes after F3+T."
        })
        public boolean betaBed = true;

        @Config.Comment({
            "Beta's block details where 1.12.2 changed them: fire's tilted planes, flowers without",
            "a random offset, tall grass offset per block including height, and lit torches drawn",
            "at full brightness, and Beta's crack timing while mining (the first crack shows at once).",
            "Torch, stair and slab models stay 1.12.2's."
        })
        public boolean betaBlockShapes = true;

        @Config.Comment({
            "Draw water, ice and other translucent blocks the Beta way: only the nearest translucent",
            "surface shows (Fancy graphics drew a depth-only pass first), so you can't see one water",
            "surface through another."
        })
        public boolean betaWaterRendering = true;
    }

    public static final class Gui {
        @Config.Comment({
            "Beta's title screen: the dirt background instead of the panorama, and Beta's buttons",
            "(no Realms button; Mods takes the full-width third row)."
        })
        public boolean betaTitleScreen = true;

        @Config.Comment("Draw item tooltips as Beta's plain translucent black box instead of the purple-bordered panel.")
        public boolean betaTooltips = true;

        @Config.Comment({
            "Colour the item durability bar like Beta: red rising as green falls, over a dim track line.",
            "1.12.2 uses a bright hue sweep with no track line."
        })
        public boolean betaDurabilityBar = true;

        @Config.Comment({
            "Show advancements as Beta's \"Achievement get!\" popup sliding down from the top, and hide",
            "recipe and tutorial popups, which Beta didn't have."
        })
        public boolean betaAchievements = true;

        @Config.Comment({
            "Beta's world loading screens: \"Generating level\" / \"Loading level\" with \"Building terrain\"",
            "and a filling progress bar, and \"Downloading terrain\" when joining a server."
        })
        public boolean betaLoadingScreens = true;

        @Config.Comment({
            "Turn block icons in inventories to Beta's angle: Beta showed a different pair of side",
            "faces, so a furnace or pumpkin shows its front on the left."
        })
        public boolean betaBlockIcons = true;

        @Config.Comment({
            "Beta's pause and death screen text: \"Game menu\", and \"Game over!\" without a death",
            "message and with Beta's \"Score: &e\" line. Buttons keep 1.12.2's layout."
        })
        public boolean betaMenus = true;

        @Config.Comment("Draw chat line backgrounds Beta's width (1.12.2 pads them a few pixels wider).")
        public boolean betaChat = true;

        @Config.Comment("Hide the attack cooldown indicator (crosshair or hotbar), which Beta didn't have.")
        public boolean betaHideAttackIndicator = true;
    }

    public static final class Defaults {
        @Config.Comment({
            "Set to true after the mod has applied its one-time smooth lighting",
            "default. Once true, the player's own setting is never overridden again."
        })
        public boolean aoDefaultApplied = false;

        @Config.Comment({
            "Set to true after the first run, when Beta Graphics set Minecraft's, Embeddium Legacy's",
            "and Extra's settings for the Beta look. Set back to false to apply them again."
        })
        public boolean firstRunApplied = false;

        @Config.Comment("Set to true once the moon-phase default has been switched to modern phases.")
        public boolean moonDefaultApplied = false;
    }

    /** Writes the in-memory values back to disk. */
    public static void save() {
        ConfigManager.sync(BetaGraphicsMod.MOD_ID, Config.Type.INSTANCE);
    }
}
