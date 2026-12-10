package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaBed;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumBlockRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Beta beds are drawn with the chunk (BetaBed), not by the tile entity renderer. */
@Mixin(BlockBed.class)
public abstract class MixinBlockBed {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void beta$renderAsModel(IBlockState state, CallbackInfoReturnable<EnumBlockRenderType> cir) {
        if (BetaBed.isActive()) cir.setReturnValue(EnumBlockRenderType.MODEL);
    }

}
