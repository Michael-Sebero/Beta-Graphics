package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.BiomeColorHelper;

/**
 * Beta 1.7.3 never tinted water: BlockFluid.colorMultiplier returned 0xFFFFFF.
 * Replaces the water colour handler registered by BlockColors.init (re-registering
 * a block overwrites its handler); the biome tint is kept when the option is off.
 */
public final class BetaWaterColor {

    private BetaWaterColor() {}

    public static void register() {
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler((state, world, pos, tintIndex) -> {
            if (BetaGraphicsConfig.world.betaWaterColor) return 0xFFFFFF;
            return world != null && pos != null ? BiomeColorHelper.getWaterColorAtPos(world, pos) : -1;
        }, Blocks.WATER, Blocks.FLOWING_WATER);
    }
}
