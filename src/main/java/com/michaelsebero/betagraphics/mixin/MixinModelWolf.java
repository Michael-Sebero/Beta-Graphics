package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.model.ModelWolf;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's ModelWolf was built one pixel off-centre: every part (head, mane,
 * body, legs, tail, ears, snout) sat at x - 1 compared with 1.12.2's re-centred
 * model, so the wolf is shifted the same way here.
 */
@Mixin(ModelWolf.class)
public abstract class MixinModelWolf {

    @Inject(method = "render", at = @At("HEAD"))
    private void beta$offsetStart(Entity entity, float a, float b, float c, float d, float e, float scale, CallbackInfo ci) {
        GlStateManager.pushMatrix();
        if (BetaGraphicsConfig.entities.betaMobModels) GlStateManager.translate(-scale, 0.0F, 0.0F);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void beta$offsetEnd(Entity entity, float a, float b, float c, float d, float e, float scale, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }
}
