package com.michaelsebero.betagraphics.client;

/**
 * Beta 1.7.3's render-distance-dependent fog constants.
 *
 * Beta's renderDistance option was an index: 0 = Far (256 blocks), 1 = Normal
 * (128), 2 = Short (64), 3 = Tiny (32), with farPlaneDistance = 256 >> index.
 * 1.12.2 counts chunks instead, so the index is recovered continuously as
 * log2(16 / chunks), clamped to Beta's 0..3 range. Every Beta setting maps
 * back onto itself exactly (16 -> 0, 8 -> 1, 4 -> 2, 2 -> 3) and the values in
 * between interpolate smoothly.
 */
public final class BetaFogHelper {

    /** Beta setupFog: linear fog starts at a quarter of the far plane (1.12.2: 0.75). */
    public static final float FOG_START_FACTOR = 0.25F;
    /** Beta setupFog: the sky pass ends its fog at 80% of the far plane (1.12.2: 100%). */
    public static final float SKY_FOG_END_FACTOR = 0.8F;

    private BetaFogHelper() {}

    /** Beta's renderDistance index (0 = Far .. 3 = Tiny) for a chunk count. */
    public static float betaRenderDistance(int renderDistanceChunks) {
        double index = Math.log(16.0D / Math.max(renderDistanceChunks, 1)) / Math.log(2.0D);
        return (float) Math.min(Math.max(index, 0.0D), 3.0D);
    }

    /**
     * EntityRenderer.updateFogColor: how far the fog colour is pulled toward
     * the sky colour, 1 - (1 / (4 - renderDistance))^0.25. About 0.29 on Far,
     * so distant fog is noticeably bluer than 1.12.2's (about 0.11 at 16 chunks).
     */
    public static float skyBlendFactor(float betaRenderDistance) {
        return 1.0F - (float) Math.pow(1.0F / (4.0F - betaRenderDistance), 0.25D);
    }

    /**
     * EntityRenderer.updateRenderer: the brightness the fog darkening factor
     * eases toward, brightness * (1 - w) + w with w = (3 - renderDistance) / 3.
     * On Far, w = 1 and the fog never darkens; on Tiny it follows the light
     * at the camera fully.
     */
    public static float ambientTarget(float brightnessAtCamera, float betaRenderDistance) {
        float w = (3.0F - betaRenderDistance) / 3.0F;
        return brightnessAtCamera * (1.0F - w) + w;
    }
}
