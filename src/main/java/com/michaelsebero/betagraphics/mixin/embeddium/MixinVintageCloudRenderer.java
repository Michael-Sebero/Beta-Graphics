package com.michaelsebero.betagraphics.mixin.embeddium;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.taumc.celeritas.impl.render.clouds.VintageCloudRenderer;

/**
 * With Beta clouds on, Minecraft's own cloud renderer is used rather than Embeddium Legacy's
 * "Faster clouds", which fade out over their own range like modern versions do. Beta's clouds
 * were the vanilla geometry, fogged like the terrain.
 */
@Mixin(value = VintageCloudRenderer.class, remap = false)
public abstract class MixinVintageCloudRenderer {

    @Inject(method = "isEnabled", at = @At("HEAD"), cancellable = true)
    private static void beta$vanillaClouds(CallbackInfoReturnable<Boolean> cir) {
        if (BetaGraphicsConfig.sky.betaClouds) cir.setReturnValue(false);
    }
}
