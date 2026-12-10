package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaBed;
import com.michaelsebero.betagraphics.client.BetaBlockShapes;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.block.model.IBakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Swaps in Beta's shapes where 1.12.2's block models differ:
 *  - beds (built-in in 1.12.2) -> Beta's block bed (BetaBed);
 *  - fire -> Beta's renderBlockFire (BetaBlockShapes);
 *  - redstone wire -> Beta's renderBlockRedstoneWire (BetaBlockShapes).
 * Stairs keep 1.12.2's models (upside-down and corner shapes), by choice.
 */
@Mixin(BlockModelShapes.class)
public abstract class MixinBlockModelShapes {

    @Inject(method = "getModelForState", at = @At("HEAD"), cancellable = true)
    private void beta$models(IBlockState state, CallbackInfoReturnable<IBakedModel> cir) {
        if (state.getBlock() instanceof BlockBed) {
            if (BetaBed.isActive()) cir.setReturnValue(BetaBed.MODEL);
        } else if (!BetaBlockShapes.isActive()) {
            return;
        } else if (state.getBlock() instanceof BlockFire) {
            cir.setReturnValue(BetaBlockShapes.FIRE);
        } else if (state.getBlock() instanceof BlockRedstoneWire) {
            cir.setReturnValue(BetaBlockShapes.wire(state));
        }
    }
}
