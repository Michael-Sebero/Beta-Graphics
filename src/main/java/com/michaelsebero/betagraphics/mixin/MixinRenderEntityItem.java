package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaItemHelper;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Beta 1.7.3 dropped items (RenderItem.doRenderItem).
 *
 *  - Hover: Beta centred the item on posY (yOffset = height / 2 = 0.125),
 *    so everything sits 0.125 above 1.12.2's feet-based posY, plus Beta's
 *    bob of sin(age / 10 + hoverStart) * 0.1 + 0.1.
 *  - Blocks with a 3D item model: a spinning cube scaled to 0.25 (0.5 for
 *    blocks that weren't normal cubes, see BetaItemHelper), with no
 *    GROUND display transform, so they sit 0.125 lower than modern ones.
 *  - Everything else: Beta's flat card, half size, turned to face the
 *    camera about the vertical axis only.
 *  - Copies: 1, 2, 3 or 4 for stacks of 1, 2+, 6+ and 21+ (1.12.2: up to 5,
 *    at 2+, 17+, 33+, 49+), scattered by +-0.2 blocks (blocks) or +-0.15
 *    (cards), from Beta's fixed seed of 187.
 *
 * Brightness comes from the lightmap set up for the entity, as in vanilla;
 * Beta multiplied the same getEntityBrightness value into the colour.
 * Glowing outlines, Forge's shouldBob/shouldSpreadItems and perspective-aware
 * models are honoured. Items whose model has no flat front face fall back to
 * vanilla rendering.
 */
@Mixin(RenderEntityItem.class)
public abstract class MixinRenderEntityItem extends Render<EntityItem> {

    @Shadow @Final private RenderItem itemRenderer;
    @Shadow @Final private Random random;

    @Shadow(remap = false) public abstract boolean shouldBob();
    @Shadow(remap = false) public abstract boolean shouldSpreadItems();

    private MixinRenderEntityItem(RenderManager renderManager) {
        super(renderManager);
    }

    @Inject(method = "doRender(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$doRender(EntityItem entity, double x, double y, double z, float entityYaw, float partialTicks,
                               CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaItemRendering) return;

        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;

        IBakedModel model = this.itemRenderer.getItemModelWithOverrides(stack, entity.world, (EntityLivingBase) null);
        boolean block = stack.getItem() instanceof ItemBlock && model.isGui3d();

        boolean blurTexture = this.bindEntityTexture(entity);
        if (blurTexture) {
            this.renderManager.renderEngine.getTexture(this.getEntityTexture(entity)).setBlurMipmap(false, false);
        }

        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        if (this.renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(this.getTeamColor(entity));
        }

        float age = entity.getAge() + partialTicks;
        float bob = this.shouldBob() ? MathHelper.sin(age / 10.0F + entity.hoverStart) * 0.1F + 0.1F : 0.0F;
        int copies = beta$copyCount(stack.getCount());
        this.random.setSeed(187L);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.125F + bob, (float) z);

        boolean drawn = true;
        if (block) {
            float spin = (age / 20.0F + entity.hoverStart) * (180.0F / (float) Math.PI);
            float scale = BetaItemHelper.getBetaBlockScale(stack);
            GlStateManager.rotate(spin, 0.0F, 1.0F, 0.0F);
            GlStateManager.scale(scale, scale, scale);
            IBakedModel untransformed = ForgeHooksClient.handleCameraTransforms(
                model, ItemCameraTransforms.TransformType.NONE, false);
            for (int i = 0; i < copies; i++) {
                GlStateManager.pushMatrix();
                if (i > 0) {
                    float jx = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
                    float jy = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
                    float jz = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
                    if (this.shouldSpreadItems()) GlStateManager.translate(jx, jy, jz);
                }
                this.itemRenderer.renderItem(stack, untransformed);
                GlStateManager.popMatrix();
            }
        } else {
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            for (int i = 0; i < copies && drawn; i++) {
                GlStateManager.pushMatrix();
                if (i > 0) {
                    float jx = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
                    float jy = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
                    float jz = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
                    if (this.shouldSpreadItems()) GlStateManager.translate(jx, jy, jz);
                }
                GlStateManager.rotate(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
                drawn = BetaItemHelper.renderFlatItem(stack, model);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.popMatrix();

        if (this.renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }

        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        this.bindEntityTexture(entity);
        if (blurTexture) {
            this.renderManager.renderEngine.getTexture(this.getEntityTexture(entity)).restoreLastBlurMipmap();
        }

        // A model without a flat front face (custom 3D item models): let vanilla draw it.
        if (!drawn) return;

        ci.cancel();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** Beta: 1 copy, then 2 above 1, 3 above 5, 4 above 20. */
    private static int beta$copyCount(int count) {
        if (count > 20) return 4;
        if (count > 5) return 3;
        if (count > 1) return 2;
        return 1;
    }
}
