package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaShadowHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beta 1.7.3 entity shadows; see {@link BetaShadowHelper}. */
@Mixin(Render.class)
public abstract class MixinRender<T extends Entity> {

    @Shadow @Final protected RenderManager renderManager;
    @Shadow protected float shadowSize;

    /** Beta 1.7.3 measured shadow height from posY + getShadowSize(). */
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private void beta$renderShadow(Entity entity, double x, double y, double z, float shadowAlpha, float partialTicks,
                                   CallbackInfo ci) {
        BetaShadowHelper.renderShadow(this.renderManager, this.shadowSize, entity, x, y, z, shadowAlpha, partialTicks);
        ci.cancel();
    }
}
