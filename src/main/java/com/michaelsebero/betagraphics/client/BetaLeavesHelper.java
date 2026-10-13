package com.michaelsebero.betagraphics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockRenderLayer;

/**
 * Beta 1.7.3 leaf transparency (BlockLeaves / BlockLeavesBase).
 *
 *  - Fast graphics: isOpaqueCube() = true, so the faces of blocks touching
 *    leaves are culled. 1.12.2 returns false regardless of graphics mode.
 *  - Fancy graphics: plain alpha-tested cutout. Beta had no mipmapping, so
 *    1.12.2's CUTOUT_MIPPED is replaced with CUTOUT.
 *
 * Beta rendered leaves as ordinary render-type-0 blocks, with the usual
 * 0.5/0.8/0.6 face shading and smooth lighting, so neither is touched here.
 */
public final class BetaLeavesHelper {

    private BetaLeavesHelper() {}

    private static boolean isFancy() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc == null || mc.gameSettings == null || mc.gameSettings.fancyGraphics;
    }

    public static BlockRenderLayer getLeafRenderLayer() {
        return isFancy() ? BlockRenderLayer.CUTOUT : BlockRenderLayer.SOLID;
    }

    public static boolean isLeafOpaque() {
        return !isFancy();
    }
}
