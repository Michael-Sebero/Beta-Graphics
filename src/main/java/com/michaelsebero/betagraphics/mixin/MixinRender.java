package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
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
// Priority below the default so the Fancy-only check runs before Embeddium Legacy batches the shadow.
@Mixin(value = Render.class, priority = 900)
public abstract class MixinRender<T extends Entity> {

    @Shadow @Final protected RenderManager renderManager;
    @Shadow protected float shadowSize;

    /** Beta 1.7.3 measured shadow height from posY + getShadowSize(). */
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private void beta$renderShadow(Entity entity, double x, double y, double z, float shadowAlpha, float partialTicks,
                                   CallbackInfo ci) {
        // Render.doRenderShadowAndFire: Beta only drew shadows with Fancy graphics.
        if (BetaGraphicsConfig.entities.betaShadowsFancyOnly && this.renderManager.options != null
            && !this.renderManager.options.fancyGraphics) {
            ci.cancel();
            return;
        }
        // Embeddium Legacy batches shadows itself (with Beta's height, see MixinEntityShadowBatch).
        if (com.michaelsebero.betagraphics.client.compat.EmbeddiumCompat.batchesShadows()) return;
        BetaShadowHelper.renderShadow(this.renderManager, this.shadowSize, entity, x, y, z, shadowAlpha, partialTicks);
        ci.cancel();
    }
}
