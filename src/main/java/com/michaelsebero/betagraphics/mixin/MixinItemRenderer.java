package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaHeldItemRenderer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemShield;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3 held items; see {@link BetaHeldItemRenderer}.
 *
 * Only right-hand items in the two poses Beta had (first and third person) are
 * replaced. Bows keep their modern look by request, and shields, items in use
 * (eating, drinking, blocking), the off hand and left-handed main hands stay vanilla
 * since Beta had none of them.
 */
@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer {

    @Inject(method = "renderItemSide", at = @At("HEAD"), cancellable = true)
    private void beta$renderItemSide(EntityLivingBase entity, ItemStack stack, ItemCameraTransforms.TransformType transform,
                                     boolean leftHanded, CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaHeldItems || stack.isEmpty() || leftHanded) return;
        if (stack.getItem() instanceof ItemBow || stack.getItem() instanceof ItemShield) return;

        if (transform == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND) {
            if (entity.isHandActive() && entity.getActiveItemStack() == stack) return;
            BetaHeldItemRenderer.renderFirstPerson(entity, stack);
            ci.cancel();
        } else if (transform == ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND) {
            BetaHeldItemRenderer.renderThirdPerson(entity, stack);
            ci.cancel();
        }
    }

    /**
     * Beta's held item only dipped when the selected item changed. 1.12.2 also lowers
     * it after every swing while the attack cooldown recharges.
     */
    @Redirect(method = "updateEquippedItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/entity/EntityPlayerSP;getCooledAttackStrength(F)F"))
    private float beta$noCooldownDip(EntityPlayerSP player, float adjustTicks) {
        return BetaGraphicsConfig.entities.betaHeldItems ? 1.0F : player.getCooledAttackStrength(adjustTicks);
    }

    /** Beta had no held-item sway: 1.12.2 lets the hand lag behind camera turns (rotateArm). */
    @Inject(method = "rotateArm", at = @At("HEAD"), cancellable = true)
    private void beta$noArmSway(float partialTicks, CallbackInfo ci) {
        if (BetaGraphicsConfig.entities.betaHeldItems) ci.cancel();
    }

    /**
     * Beta 1.7.3's two-handed map (ItemRenderer.renderItemInFirstPerson): the same map size,
     * height and pitch tilt as 1.12.2, but Beta's swing (which also moved the map sideways),
     * Beta's arm poses (the right arm drawn twice, mirrored by rotation) and Beta's tilt of the
     * map itself while swinging.
     */
    @Inject(method = "renderMapFirstPerson(FFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$map(float pitch, float equipProgress, float swing, CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaHeldItems) return;
        ci.cancel();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        float sinSwing = net.minecraft.util.math.MathHelper.sin(swing * (float) Math.PI);
        float sinSqrt = net.minecraft.util.math.MathHelper.sin(net.minecraft.util.math.MathHelper.sqrt(swing) * (float) Math.PI);
        GlStateManager.translate(-sinSqrt * 0.4F,
            net.minecraft.util.math.MathHelper.sin(net.minecraft.util.math.MathHelper.sqrt(swing) * (float) Math.PI * 2.0F) * 0.2F,
            -sinSwing * 0.2F);
        float angle = 1.0F - pitch / 45.0F + 0.1F;
        angle = net.minecraft.util.math.MathHelper.clamp(angle, 0.0F, 1.0F);
        angle = -net.minecraft.util.math.MathHelper.cos(angle * (float) Math.PI) * 0.5F + 0.5F;
        GlStateManager.translate(0.0F, -equipProgress * 1.2F - angle * 0.5F + 0.04F, -0.72F);
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(angle * -85.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.enableRescaleNormal();

        if (!mc.player.isInvisible()) {
            mc.getTextureManager().bindTexture(mc.player.getLocationSkin());
            net.minecraft.client.renderer.entity.RenderPlayer renderPlayer =
                (net.minecraft.client.renderer.entity.RenderPlayer) mc.getRenderManager()
                    .<net.minecraft.client.entity.AbstractClientPlayer>getEntityRenderObject(mc.player);
            GlStateManager.disableCull();
            for (int j = 0; j < 2; j++) {
                int k = j * 2 - 1;
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.0F, -0.6F, 1.1F * k);
                GlStateManager.rotate(-45 * k, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.rotate(59.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.rotate(-65 * k, 0.0F, 1.0F, 0.0F);
                renderPlayer.renderRightArm(mc.player);
                GlStateManager.popMatrix();
            }
            GlStateManager.enableCull();
        }

        float tilt = net.minecraft.util.math.MathHelper.sin(swing * swing * (float) Math.PI);
        GlStateManager.rotate(-tilt * 20.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-sinSqrt * 20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(-sinSqrt * 80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.38F, 0.38F, 0.38F);
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(-1.0F, -1.0F, 0.0F);
        GlStateManager.scale(0.015625F, 0.015625F, 0.015625F);

        GlStateManager.disableLighting();
        mc.getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation("textures/map/map_background.png"));
        net.minecraft.client.renderer.Tessellator tessellator = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-7.0D, 135.0D, 0.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(135.0D, 135.0D, 0.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(135.0D, -7.0D, 0.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(-7.0D, -7.0D, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
        ItemStack stack = mc.player.getHeldItemMainhand();
        if (stack.getItem() instanceof net.minecraft.item.ItemMap) {
            net.minecraft.world.storage.MapData data = ((net.minecraft.item.ItemMap) stack.getItem()).getMapData(stack, mc.world);
            if (data != null) mc.entityRenderer.getMapItemRenderer().renderMap(data, false);
        }
        GlStateManager.enableLighting();
    }
}
