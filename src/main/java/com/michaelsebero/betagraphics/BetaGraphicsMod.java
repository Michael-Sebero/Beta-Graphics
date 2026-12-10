package com.michaelsebero.betagraphics;

import com.michaelsebero.betagraphics.client.BetaMapColorHelper;
import com.michaelsebero.betagraphics.client.BetaWaterColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Beta Graphics, by michaelsebero.
 *
 * Restores Minecraft Beta 1.7.3's rendering on 1.12.2. Every behaviour below
 * was checked against a decompile of the official b1.7.3 client jar (RetroMCP
 * mappings) and the MCP-named 1.12.2/Forge sources, so it is only changed
 * where the two versions actually differ.
 *
 *  Lighting
 *   - Lightmap: Beta's max(sky - skylightSubtracted, block) through
 *     lightBrightnessTable, neutral white, no torch flicker, no gamma.
 *   - lightBrightnessTable: Beta's 0.05 overworld ambient floor (1.12.2 uses
 *     0.0). The Nether's 0.1 floor is the same in both versions.
 *   - skylightSubtracted is recomputed on the client world every tick, as
 *     Beta's World.tick did. 1.12.2 never updates it client-side, so shadows,
 *     fog darkening and getLightBrightness were stuck at world-load time.
 *   - No brightness/gamma setting (Beta 1.7.3 had none) and no lightning flash
 *     on terrain; the Brightness slider is opt-in via config.
 *   - Entities lit from two thirds up their hitbox, burning entities not
 *     full-bright, spider eyes fading in with darkness.
 *   - Smooth lighting: Beta's exact per-corner brightness average, baked into
 *     the chunk and re-rendered at every dusk/dawn step as Beta did
 *     (BetaSmoothLighting, MixinVertexLighterSmoothAo). Smooth-lit blocks always
 *     go through Forge's light pipeline while it's on, and light-emitting cubes
 *     are smooth-lit too, as in Beta.
 *
 *  Fog and sky
 *   - Fog colour: Beta's sky/fog blend weight, no sunrise tint, no void
 *     fog, fixed underwater/lava colours, Beta's render-distance-weighted
 *     cave darkening.
 *   - Fog distance: linear from 25% of the render distance (1.12.2: 75%).
 *   - Sky: Beta's north-south sun path, a single full moon, Beta's star
 *     fade-in and the lower sky plane that follows the camera.
 *   - Clouds at Beta's height of 108. No sky pass at Short render distance.
 *
 *  Entities and weather
 *   - Dropped and thrown items, entity shadows (Fancy graphics only), rain
 *     and snow, and the snout-less pig model.
 *   - Beta's three map colours that changed (cloth, dirt, wood).
 *   - Beta boats, untinted water.
 *
 *  Menus
 *   - Dirt title-screen background, plain tooltip box, Beta durability bar.
 *
 * Bow poses (player and skeleton) intentionally stay modern.
 */
@Mod(
    modid                     = BetaGraphicsMod.MOD_ID,
    name                      = "Beta Graphics",
    version                   = "1.0.0",
    acceptedMinecraftVersions = "[1.12.2]",
    dependencies              = "required-after:embeddiumlegacy",
    clientSideOnly            = true
)
public class BetaGraphicsMod {

    public static final String MOD_ID = "betagraphics";
    public static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger(MOD_ID);

    @Mod.Instance(MOD_ID)
    public static BetaGraphicsMod instance;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide() != Side.CLIENT) return;

        MinecraftForge.EVENT_BUS.register(new BetaGraphicsEventHandler());

        // Map colours aren't resource-pack dependent, so patching once is enough.
        BetaMapColorHelper.patchMapColors();
        BetaWaterColor.register();
    }
}
