package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.ModelBetaBoat;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderBoat;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3 boats (RenderBoat.func_157_a + ModelBoat). Rotation and hit rocking are
 * the same in both versions and reuse vanilla's setupRotation. Beta centred the model
 * on posY (EntityBoat yOffset = height / 2 = 0.3), so it sits 0.3 above 1.12.2's
 * feet-based posY instead of vanilla's 0.375. Beta had no water mask, so the 1.9
 * hull's multipass is skipped too.
 */
@Mixin(RenderBoat.class)
public abstract class MixinRenderBoat extends Render<EntityBoat> {

    @Unique private static final ResourceLocation BETA$BOAT_TEXTURE =
        new ResourceLocation("betagraphics", "textures/entity/boat.png");
    @Unique private final ModelBetaBoat beta$model = new ModelBetaBoat();

    @Shadow public abstract void setupRotation(EntityBoat boat, float entityYaw, float partialTicks);

    private MixinRenderBoat(RenderManager renderManager) {
        super(renderManager);
    }

    @Inject(method = "doRender(Lnet/minecraft/entity/item/EntityBoat;DDDFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$doRender(EntityBoat boat, double x, double y, double z, float entityYaw, float partialTicks,
                               CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaBoat) return;
        ci.cancel();

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.3F, (float) z);
        this.setupRotation(boat, entityYaw, partialTicks);
        this.bindTexture(BETA$BOAT_TEXTURE);
        if (this.renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(this.getTeamColor(boat));
        }
        this.beta$model.render(boat, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
        if (this.renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.popMatrix();
        super.doRender(boat, x, y, z, entityYaw, partialTicks);
    }

    @Inject(method = "renderMultipass(Lnet/minecraft/entity/item/EntityBoat;DDDFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$noWaterMask(EntityBoat boat, double x, double y, double z, float entityYaw, float partialTicks,
                                  CallbackInfo ci) {
        if (BetaGraphicsConfig.entities.betaBoat) ci.cancel();
    }
}
