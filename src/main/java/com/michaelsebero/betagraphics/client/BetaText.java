package com.michaelsebero.betagraphics.client;

import net.minecraft.client.resources.I18n;

/** Beta 1.7.3's English UI strings, overridable through betagraphics.text.* lang keys. */
public final class BetaText {

    private BetaText() {}

    public static String get(String key, String english) {
        String full = "betagraphics.text." + key;
        return I18n.hasKey(full) ? I18n.format(full) : english;
    }
}
