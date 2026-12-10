package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.entity.layers.LayerWolfCollar;
import net.minecraft.entity.passive.EntityWolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beta's tamed wolves had no dyeable collar; only their own wolf_tame texture. */
@Mixin(LayerWolfCollar.class)
public abstract class MixinLayerWolfCollar {

    @Inject(method = "doRenderLayer(Lnet/minecraft/entity/passive/EntityWolf;FFFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$noCollar(EntityWolf wolf, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) {
        if (BetaGraphicsConfig.entities.betaMobModels) ci.cancel();
    }
}
