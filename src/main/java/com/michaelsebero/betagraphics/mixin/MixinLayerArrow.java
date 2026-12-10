package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.entity.layers.LayerArrow;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beta never drew arrows stuck in players or mobs. */
@Mixin(LayerArrow.class)
public abstract class MixinLayerArrow {

    @Inject(method = "doRenderLayer", at = @At("HEAD"), cancellable = true)
    private void beta$noStuckArrows(EntityLivingBase entity, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) {
        if (BetaGraphicsConfig.entities.betaMobModels) ci.cancel();
    }
}
