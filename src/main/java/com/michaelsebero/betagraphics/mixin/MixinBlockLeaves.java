package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaLeavesHelper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3 leaves; see {@link BetaLeavesHelper}. Applies to every
 * BlockLeaves subclass, including acacia/dark oak.
 */
@Mixin(BlockLeaves.class)
public abstract class MixinBlockLeaves extends Block {

    private MixinBlockLeaves(Material material) {
        super(material);
    }

    /** Fast: SOLID. Fancy: CUTOUT, as Beta had no mipmapping. */
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void beta$leafRenderLayer(CallbackInfoReturnable<BlockRenderLayer> cir) {
        cir.setReturnValue(BetaLeavesHelper.getLeafRenderLayer());
    }

    /** Beta's BlockLeaves.isOpaqueCube() returned !graphicsLevel. */
    @Inject(method = "isOpaqueCube", at = @At("HEAD"), cancellable = true)
    private void beta$leafOpacity(IBlockState state, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(BetaLeavesHelper.isLeafOpaque());
    }

    /**
     * Leaves never darken neighbouring smooth-lighting corners. Beta gave
     * leaves a light opacity of 1, so the light stored inside them was nearly
     * as bright as their surroundings. Vanilla 1.12.2 treats them as a normal
     * cube and darkens corners by 0.2, and fast graphics would otherwise make
     * MixinBlock darken them like stone.
     */
    @Override
    @SuppressWarnings("deprecation")
    public float getAmbientOcclusionLightValue(IBlockState state) {
        return 1.0F;
    }
}
