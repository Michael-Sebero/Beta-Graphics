package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.resources.I18n;

/**
 * Beta 1.7.3's world loading screens (Minecraft.startWorld / func_6255_d).
 *
 * Beta titled the screen "Generating level" for a new world and "Loading level"
 * otherwise, then showed "Building terrain" with a 100-pixel progress bar while
 * the spawn area generated. 1.12.2 draws the same dirt screen and bar, but titles
 * it "Loading world" and never fills the bar for the integrated server. In
 * multiplayer Beta said "Downloading terrain" (1.12.2: "Loading terrain").
 */
public final class BetaLoadingScreen {

    private BetaLoadingScreen() {}

    /** Set when the integrated server starts: was this world just created? */
    public static boolean newWorld;

    public static boolean isActive() {
        return BetaGraphicsConfig.gui.betaLoadingScreens;
    }

    public static String title() {
        return newWorld ? text("betagraphics.loading.generatingLevel", "Generating level")
                        : text("betagraphics.loading.loadingLevel", "Loading level");
    }

    public static String buildingTerrain() {
        return I18n.format("menu.generatingTerrain");
    }

    public static String simulating() {
        return text("betagraphics.loading.simulating", "Simulating world for a bit");
    }

    public static String downloadingTerrain() {
        return text("betagraphics.loading.downloadingTerrain", "Downloading terrain");
    }

    private static String text(String key, String fallback) {
        return I18n.hasKey(key) ? I18n.format(key) : fallback;
    }
}
