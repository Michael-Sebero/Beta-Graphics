package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.BetaGraphicsMod;
import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;
import com.michaelsebero.embeddiumlegacy.extra.client.gui.ExtraGameOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import org.embeddedt.embeddium.impl.gui.SodiumGameOptions;
import org.taumc.celeritas.CeleritasVintage;

/**
 * Sets every setting Beta Graphics depends on, once, the first time it runs.
 *
 * Covers Minecraft's video settings, Embeddium Legacy's options and its Extra options, so
 * the game starts out looking like Beta 1.7.3 (whose own defaults were Fancy graphics and
 * smooth lighting at a 70 degree field of view). Afterwards the player's choices stand:
 * {@code defaults.firstRunApplied} records that this ran. Render distance, frame rate,
 * vsync, GUI scale, sound and controls are left alone: they are performance and comfort
 * choices, not something the Beta look depends on.
 */
public final class BetaFirstRun {

    private BetaFirstRun() {}

    public static void applyIfNeeded(Minecraft mc) {
        if (BetaGraphicsConfig.defaults.firstRunApplied) return;
        BetaGraphicsConfig.defaults.firstRunApplied = true;
        BetaGraphicsConfig.defaults.aoDefaultApplied = true;
        BetaGraphicsConfig.save();

        boolean mipmapsChanged = applyMinecraft(mc.gameSettings);
        applyEmbeddium();
        applyExtra();
        BetaGraphicsMod.LOGGER.info("Applied Beta Graphics' first-run settings (Minecraft, Embeddium Legacy, Extra)");

        if (mipmapsChanged) {
            mc.getTextureMapBlocks().setMipmapLevels(0);
            mc.scheduleResourcesRefresh();
        } else if (mc.renderGlobal != null && mc.world != null) {
            mc.renderGlobal.loadRenderers();
        }
    }

    /** @return whether the mipmap level changed (needs a texture reload). */
    private static boolean applyMinecraft(GameSettings s) {
        boolean mipmapsChanged = s.mipmapLevels != 0;
        s.fancyGraphics = true;              // Beta default
        s.ambientOcclusion = 1;              // smooth lighting, Beta default
        s.mipmapLevels = 0;                  // Beta had no mipmaps
        s.fovSetting = 70.0F;                // Beta's fixed field of view
        s.gammaSetting = 0.0F;               // Beta had no brightness setting ("Moody")
        s.viewBobbing = true;
        s.anaglyph = false;
        s.entityShadows = true;
        s.clouds = 2;                        // on; Beta Graphics picks fancy/fast from the Graphics setting
        s.particleSetting = 0;               // all particles
        s.heldItemTooltips = false;          // Beta didn't name the held item above the hotbar
        s.attackIndicator = 0;               // no attack cooldown in Beta
        s.saveOptions();
        return mipmapsChanged;
    }

    private static void applyEmbeddium() {
        try {
            SodiumGameOptions o = CeleritasVintage.options();
            o.performance.useFasterClouds = false;   // vanilla cloud geometry, as Beta
            o.quality.useSkyFog = false;             // Beta fogged to a flat colour
            o.quality.chunkFadeInDuration = 0;       // chunks appeared at once
            o.quality.enableVignette = true;         // Beta's Fancy vignette
            o.quality.weatherQuality = SodiumGameOptions.GraphicsQuality.DEFAULT;
            o.quality.leavesQuality = SodiumGameOptions.GraphicsQuality.DEFAULT;
            o.quality.useRgssTextureFiltering = false;
            o.advanced.hasAppliedMipmapDefault = true;
            o.writeChanges();
        } catch (Throwable t) {
            BetaGraphicsMod.LOGGER.warn("Couldn't apply Beta Graphics' Embeddium Legacy settings", t);
        }
    }

    private static void applyExtra() {
        try {
            ExtraGameOptions o = ExtraClientMod.options();
            o.renderSettings.fog = true;
            o.renderSettings.fogStart = 100;         // leave the start to Beta Graphics' own fog
            o.renderSettings.fogDistance = 0;
            o.renderSettings.clouds = true;
            o.renderSettings.modernClouds = false;
            o.renderSettings.cloudHeight = ExtraGameOptions.RenderSettings.USE_WORLD_CLOUD_HEIGHT; // Beta's 108
            o.renderSettings.cloudDistance = 0;
            o.renderSettings.cloudScale = ExtraGameOptions.RenderSettings.CLOUD_SCALE_VANILLA;
            o.renderSettings.cloudTranslucency = ExtraGameOptions.CloudTranslucency.DEFAULT;
            o.renderSettings.lightUpdates = true;    // needed to relight dark light sources
            o.detailSettings.sky = true;
            o.detailSettings.stars = true;
            o.detailSettings.sun = true;
            o.detailSettings.moon = true;
            o.detailSettings.rainSnow = true;
            o.detailSettings.voidFog = false;        // Beta had no void fog
            o.detailSettings.totalStars = 1500;      // Beta's star count
            o.writeChanges();
        } catch (Throwable t) {
            BetaGraphicsMod.LOGGER.warn("Couldn't apply Beta Graphics' Extra settings", t);
        }
    }
}
