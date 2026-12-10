package com.michaelsebero.betagraphics.client.compat;

import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;
import com.michaelsebero.embeddiumlegacy.extra.client.gui.ExtraGameOptions;
import net.minecraft.client.Minecraft;
import org.taumc.celeritas.CeleritasVintage;
import org.taumc.celeritas.impl.render.terrain.CeleritasWorldRenderer;

/**
 * Embeddium Legacy (a required dependency) integration.
 *
 * Beta Graphics replaces some vanilla renderers outright (sky, rain and snow), so the
 * Embeddium Legacy / Extra options that switch parts of those vanilla renderers on and
 * off would otherwise be ignored; these accessors let the Beta renderers honour them.
 * Every call is guarded, so an options object that isn't loaded yet reads as the default.
 */
public final class EmbeddiumCompat {

    private EmbeddiumCompat() {}

    private static ExtraGameOptions extra() {
        try {
            return ExtraClientMod.options();
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean skyEnabled() {
        ExtraGameOptions o = extra();
        return o == null || o.detailSettings.sky;
    }

    public static boolean sunEnabled() {
        ExtraGameOptions o = extra();
        return o == null || o.detailSettings.sun;
    }

    public static boolean moonEnabled() {
        ExtraGameOptions o = extra();
        return o == null || o.detailSettings.moon;
    }

    public static boolean starsEnabled() {
        ExtraGameOptions o = extra();
        return o == null || o.detailSettings.stars;
    }

    public static boolean rainSnowEnabled() {
        ExtraGameOptions o = extra();
        return o == null || o.detailSettings.rainSnow;
    }

    /** Extra's cloud height, or -1 when the player hasn't set one (use the world's). */
    public static int cloudHeightOverride() {
        ExtraGameOptions o = extra();
        return o == null ? -1 : Math.max(-1, o.renderSettings.cloudHeight);
    }

    /** Embeddium Legacy's Weather quality option (Default follows the Graphics setting). */
    public static boolean fancyWeather() {
        boolean fancy = Minecraft.getMinecraft().gameSettings.fancyGraphics;
        try {
            return CeleritasVintage.options().quality.weatherQuality.isFancy(fancy);
        } catch (Throwable t) {
            return fancy;
        }
    }

    /** Whether Embeddium Legacy's world renderer is active and batches entity shadows. */
    public static boolean batchesShadows() {
        try {
            return CeleritasWorldRenderer.instanceNullable() != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
