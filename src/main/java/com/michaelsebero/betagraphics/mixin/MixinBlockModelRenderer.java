package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaSmoothLighting;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Light-emitting blocks get smooth lighting, as in Beta.
 *
 * Beta's renderStandardBlock used smooth lighting for every standard cube,
 * glowstone, lit furnaces and jack o'lanterns included (each brightness sample
 * was raised to at least the block's own light level). 1.12.2 lights any block
 * with a light value flat. While Beta lighting is on, the emission check is
 * skipped; BetaSmoothLighting then applies the emission per sample like Beta.
 * Models that opt out of smooth lighting (torches, plants...) still do, as
 * Beta's non-standard render types did.
 */
@Mixin(BlockModelRenderer.class)
public abstract class MixinBlockModelRenderer {

    @Redirect(method = "renderModel(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/client/renderer/block/model/IBakedModel;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/client/renderer/BufferBuilder;ZJ)Z",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/block/state/IBlockState;getLightValue(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)I",
                       remap = false))
    private int beta$smoothLightEmitters(IBlockState state, IBlockAccess world, BlockPos pos) {
        return BetaSmoothLighting.isActive() ? 0 : state.getLightValue(world, pos);
    }

    /** Repeaters and levers: Beta smooth-lit their base (see BetaSmoothLighting.isSplitLit). */
    @Redirect(method = "renderModel(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/client/renderer/block/model/IBakedModel;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/client/renderer/BufferBuilder;ZJ)Z",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/client/renderer/block/model/IBakedModel;isAmbientOcclusion(Lnet/minecraft/block/state/IBlockState;)Z",
                       remap = false))
    private boolean beta$splitLitSmooth(net.minecraft.client.renderer.block.model.IBakedModel model, IBlockState state) {
        return model.isAmbientOcclusion(state) || (BetaSmoothLighting.isActive() && BetaSmoothLighting.isSplitLit(state));
    }
}
