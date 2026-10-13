package com.michaelsebero.betagraphics.client;

import net.minecraft.block.material.MapColor;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * Restores Beta 1.7.3's map colours.
 *
 * Beta had 14 map colours. 1.12.2 keeps them at the same indices
 * (MapColor.COLORS[0..13], AIR..WOOD) and only changed three values:
 *   3  CLOTH  0xA7A7A7 (1.12.2: 0xC7C7C7)
 *   10 DIRT   0xB76A2F (1.12.2: 0x976D4D)
 *   13 WOOD   0x685332 (1.12.2: 0x8F7748)
 * Colours for blocks added after Beta are left alone.
 *
 * colorValue is final, so it is set reflectively; ReflectionHelper resolves
 * the MCP name in development and the SRG name (field_76291_p) in a normal
 * install.
 */
public final class BetaMapColorHelper {

    private BetaMapColorHelper() {}

    private static final int[][] BETA_COLORS = {
        { 3,  0xA7A7A7 },
        { 10, 0xB76A2F },
        { 13, 0x685332 },
    };

    public static void patchMapColors() {
        Field colorValue;
        try {
            colorValue = ReflectionHelper.findField(MapColor.class, "colorValue", "field_76291_p");
        } catch (ReflectionHelper.UnableToFindFieldException e) {
            System.err.println("[BetaGraphics] MapColor.colorValue not found; map colours left at 1.12.2 values.");
            return;
        }

        for (int[] entry : BETA_COLORS) {
            MapColor color = MapColor.COLORS[entry[0]];
            if (color == null) continue;
            try {
                colorValue.setInt(color, entry[1]);
            } catch (IllegalAccessException e) {
                System.err.println("[BetaGraphics] Could not set map colour " + entry[0] + ": " + e);
            }
        }
    }
}
