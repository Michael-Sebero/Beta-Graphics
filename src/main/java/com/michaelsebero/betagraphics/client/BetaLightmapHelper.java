package com.michaelsebero.betagraphics.client;

import net.minecraft.world.World;

/**
 * Beta 1.7.3's lighting model.
 *
 * Beta had no lightmap: RenderBlocks coloured each vertex with
 *   lightBrightnessTable[max(skyLight - skylightSubtracted, blockLight)]
 * where skylightSubtracted is an integer 0..11 recomputed once per tick, so
 * daylight fades in eleven distinct steps. Filling 1.12.2's 16x16 lightmap
 * (u = block light, v = sky light) with that same expression reproduces it
 * exactly: neutral white, no torch flicker, no gamma curve, and no separate
 * sky/block colour mix.
 */
public final class BetaLightmapHelper {

    /** Beta's WorldProvider.generateLightBrightnessTable ambient term (1.12.2: 0.0). */
    private static final float BETA_OVERWORLD_AMBIENT = 0.05F;

    /**
     * Brightness an opaque block contributes to a smooth-lighting vertex
     * average: lightBrightnessTable[0] of the current client world, since
     * opaque blocks store no light in Beta. Read from chunk-builder threads.
     */
    private static volatile float occluderBrightness = BETA_OVERWORLD_AMBIENT;

    private BetaLightmapHelper() {}

    /**
     * Rewrites a client world's lightBrightnessTable with Beta's. Only tables
     * still on 1.12.2's default 0.0 floor are touched: the Nether's 0.1 floor
     * is identical in both versions, and modded dimensions with their own
     * table are left alone.
     */
    public static void patchLightBrightnessTable(World world) {
        float[] table = world.provider.getLightBrightnessTable();
        if (table[0] == 0.0F) {
            for (int i = 0; i <= 15; i++) {
                float darkness = 1.0F - (float) i / 15.0F;
                table[i] = (1.0F - darkness) / (darkness * 3.0F + 1.0F)
                    * (1.0F - BETA_OVERWORLD_AMBIENT) + BETA_OVERWORLD_AMBIENT;
            }
        }
        occluderBrightness = table[0];
    }

    public static float getOccluderBrightness() {
        return occluderBrightness;
    }

    /**
     * Fills {@code colors} (256 ARGB texels, index = sky * 16 + block).
     *
     * @param nightVision 0..1 night vision strength. Beta had no potions, but
     *                    the effect is kept so the potion still works; for a
     *                    grey lightmap vanilla's formula reduces to a lerp to 1.
     * @param gamma       1.12.2's Brightness setting, or -1 for none (Beta had none).
     */
    public static void fillLightmap(World world, int[] colors, float nightVision, float gamma) {
        float[] table = world.provider.getLightBrightnessTable();
        int skylightSubtracted = world.calculateSkylightSubtracted(1.0F);

        for (int sky = 0; sky < 16; sky++) {
            int effectiveSky = Math.max(0, sky - skylightSubtracted);
            for (int block = 0; block < 16; block++) {
                float brightness = table[Math.max(effectiveSky, block)];
                if (nightVision > 0.0F) {
                    brightness += (1.0F - brightness) * nightVision;
                }
                if (gamma >= 0.0F) {
                    // 1.12.2's Brightness slider, only when the player opts in.
                    float inv = 1.0F - Math.min(Math.max(brightness, 0.0F), 1.0F);
                    brightness = brightness * (1.0F - gamma) + (1.0F - inv * inv * inv * inv) * gamma;
                    brightness = brightness * 0.96F + 0.03F;
                }
                int c = (int) (Math.min(Math.max(brightness, 0.0F), 1.0F) * 255.0F);
                colors[sky * 16 + block] = 0xFF000000 | c << 16 | c << 8 | c;
            }
        }
    }

    /**
     * Brightness of rain sheets: Beta sampled getLightBrightness(x, 128, z),
     * which in a 128-high world is always open sky, i.e. sky light 15.
     */
    public static float getOpenSkyBrightness(World world) {
        float[] table = world.provider.getLightBrightnessTable();
        return table[Math.max(0, 15 - world.getSkylightSubtracted())];
    }
}
