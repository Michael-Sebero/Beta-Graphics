package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaItemHelper;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3 thrown items (RenderSnowball): snowballs, eggs, ender pearls,
 * potions and other RenderSnowball subclasses.
 *
 * Beta drew a single flat 0.5-block card centred on the entity and turned to
 * face the camera (yaw and pitch). 1.12.2 draws the item's GROUND model, a
 * quarter-block 3D sprite. getStackToRender is used so splash and lingering
 * potions keep their colour.
 */
@Mixin(RenderSnowball.class)
public abstract class MixinRenderSnowball<T extends Entity> extends Render<T> {

    @Shadow @Final private RenderItem itemRenderer;

    @Shadow public abstract ItemStack getStackToRender(T entity);

    private MixinRenderSnowball(RenderManager renderManager) {
        super(renderManager);
    }

    @Inject(method = "doRender", at = @At("HEAD"), cancellable = true)
    private void beta$doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks,
                               CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaItemRendering) return;

        ItemStack stack = this.getStackToRender(entity);
        if (stack.isEmpty()) return;
        IBakedModel model = this.itemRenderer.getItemModelWithOverrides(stack, entity.world, (EntityLivingBase) null);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(0.5F, 0.5F, 0.5F);
        GlStateManager.rotate(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        // Front-facing third person view looks back at the player, so pitch flips.
        float pitchSign = this.renderManager.options.thirdPersonView == 2 ? -1.0F : 1.0F;
        GlStateManager.rotate(-pitchSign * this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        if (this.renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(this.getTeamColor(entity));
        }

        boolean drawn = BetaItemHelper.renderFlatItem(stack, model);

        if (this.renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }

        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();

        if (!drawn) return;

        ci.cancel();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }
}
