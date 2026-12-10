package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaBlockShapes;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells Beta's fire model which block it is drawing (Beta's fire depended on position and neighbours). */
@Mixin(BlockRendererDispatcher.class)
public abstract class MixinBlockRendererDispatcher {

    @Inject(method = "renderBlock", at = @At("HEAD"))
    private void beta$context(IBlockState state, BlockPos pos, IBlockAccess world, BufferBuilder buffer,
                              CallbackInfoReturnable<Boolean> cir) {
        BetaBlockShapes.setContext(world, pos);
    }
}
