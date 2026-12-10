package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Beta's RenderManager.renderEntity lit every entity by its own brightness;
 * 1.12.2 draws burning entities full-bright. Only the fire overlay glows in Beta.
 */
@Mixin(RenderManager.class)
public abstract class MixinRenderManager {

    @Redirect(method = {"renderEntityStatic", "renderMultipass"},
              at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isBurning()Z"))
    private boolean beta$noBurningGlow(Entity entity) {
        return !BetaGraphicsConfig.lighting.betaEntityLighting && entity.isBurning();
    }
}
