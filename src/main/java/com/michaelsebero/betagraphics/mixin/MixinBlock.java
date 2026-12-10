package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaLightmapHelper;
import net.minecraft.block.Block;
import com.michaelsebero.betagraphics.client.BetaBlockShapes;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's smooth-lighting corner darkening.
 *
 * Both versions shade a vertex with the average of four samples: the block
 * in front of the face, the two edge neighbours and the corner. Beta
 * averaged their brightness, and an opaque block holds no light, so it
 * contributed lightBrightnessTable[0] (0.05). 1.12.2 multiplies the
 * lightmap brightness by the average of getAmbientOcclusionLightValue, which
 * is 0.2 for any normal cube. In full light an inner corner therefore comes
 * out 0.2875 in Beta against 0.4 in 1.12.2.
 *
 * Returning Beta's occluder brightness for opaque cubes reproduces Beta's
 * corners exactly in full light (and closely in shade). Normal cubes that
 * aren't opaque, such as glass, let light through in Beta and so never
 * darkened corners; they return 1.0. Subclasses that override this method
 * keep their own value.
 */
@Mixin(Block.class)
public abstract class MixinBlock {

    @Inject(method = "getAmbientOcclusionLightValue", at = @At("RETURN"), cancellable = true)
    private void beta$ambientOcclusionLightValue(IBlockState state, CallbackInfoReturnable<Float> cir) {
        if (!BetaGraphicsConfig.lighting.betaAmbientOcclusion) return;
        if (state.isBlockNormalCube()) {
            cir.setReturnValue(state.isOpaqueCube() ? BetaLightmapHelper.getOccluderBrightness() : 1.0F);
        }
    }

    /**
     * Beta's renderBlockReed: only tall grass was nudged, by a hash of x, y and z
     * (1.12.2 hashes with y = 0, so a column of grass all shares one offset), and
     * flowers stood exactly in the middle of their block.
     */
    @Inject(method = "getOffset", at = @At("HEAD"), cancellable = true)
    private void beta$plantOffset(IBlockState state, IBlockAccess world, BlockPos pos, CallbackInfoReturnable<Vec3d> cir) {
        if (!BetaBlockShapes.isActive()) return;
        Object self = this;
        if (self instanceof BlockFlower) {
            cir.setReturnValue(Vec3d.ZERO);
        } else if (self instanceof BlockTallGrass) {
            long j = MathHelper.getCoordinateRandom(pos.getX(), pos.getY(), pos.getZ());
            cir.setReturnValue(new Vec3d(
                ((double) ((float) (j >> 16 & 15L) / 15.0F) - 0.5D) * 0.5D,
                ((double) ((float) (j >> 20 & 15L) / 15.0F) - 1.0D) * 0.2D,
                ((double) ((float) (j >> 24 & 15L) / 15.0F) - 0.5D) * 0.5D));
        }
    }

    /**
     * Beta's renderBlockTorch drew any torch that gives off light at brightness 1.0,
     * however dark its surroundings; 1.12.2 lights it like any block, at its own
     * light level (14 for a torch, 7 for a lit redstone torch).
     */
    @Inject(method = "getPackedLightmapCoords", at = @At("HEAD"), cancellable = true)
    private void beta$torchFullBright(IBlockState state, IBlockAccess source, BlockPos pos,
                                      CallbackInfoReturnable<Integer> cir) {
        if (state.getBlock() instanceof BlockTorch && BetaBlockShapes.isActive() && state.getLightValue() > 0) {
            cir.setReturnValue(15 << 20 | 15 << 4);
        }
    }
}
