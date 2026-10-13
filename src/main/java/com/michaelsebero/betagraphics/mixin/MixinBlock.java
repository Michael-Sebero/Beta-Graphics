package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaLightmapHelper;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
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
}
