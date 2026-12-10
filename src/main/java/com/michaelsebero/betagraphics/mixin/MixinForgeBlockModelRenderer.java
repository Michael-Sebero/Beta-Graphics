package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaSmoothLighting;
import net.minecraftforge.client.model.pipeline.ForgeBlockModelRenderer;
import net.minecraftforge.common.ForgeModContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps smooth-lit blocks on Forge's light pipeline while Beta lighting is on.
 *
 * Beta's smooth lighting is applied in the pipeline's VertexLighterSmoothAo
 * (MixinVertexLighterSmoothAo). With forge.cfg's forgeLightPipelineEnabled=false
 * Forge would hand those blocks to vanilla's AmbientOcclusionFace instead, which
 * can't express Beta's per-corner brightness, so the switch is bypassed for the
 * smooth path only. Flat lighting is the same in both paths and is left alone.
 */
@Mixin(value = ForgeBlockModelRenderer.class, remap = false)
public abstract class MixinForgeBlockModelRenderer {

    @Redirect(method = "renderModelSmooth",
              at = @At(value = "FIELD", target = "Lnet/minecraftforge/common/ForgeModContainer;forgeLightPipelineEnabled:Z"))
    private boolean beta$usePipeline() {
        return ForgeModContainer.forgeLightPipelineEnabled || BetaSmoothLighting.isActive();
    }
}
