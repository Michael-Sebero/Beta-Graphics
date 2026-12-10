package com.michaelsebero.betagraphics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;

/**
 * Beta 1.7.3's held items (ItemRenderer.renderItem, renderItemInFirstPerson,
 * RenderBiped/RenderPlayer.renderEquippedItems).
 *
 * Both versions share the first-person swing, equip offset and arm placement; Beta
 * then kept the item turned 45 degrees and drew it with fixed transforms, where 1.12.2
 * turns back and applies each model's display transform. In third person Beta used
 * three fixed poses from the arm pivot: blocks, "full 3D" items (tools, sticks) and
 * flat items.
 *
 * Beta drew a flat item as a 1x1 icon in z = -1/16..0, seen from behind (texture
 * mirrored). A generated item model spans x/y 0..1, z 7.5/16..8.5/16 seen from the
 * front, so it is turned 180 degrees about Y and shifted to match. Blocks were drawn
 * as a unit cube centred on the origin, which is what RenderItem.renderItem does.
 */
public final class BetaHeldItemRenderer {

    private BetaHeldItemRenderer() {}

    /** Called after 1.12.2's first-person transforms; replaces the model's display transform. */
    public static void renderFirstPerson(EntityLivingBase entity, ItemStack stack) {
        GlStateManager.pushMatrix();
        // 1.12.2's transformFirstPerson ends with rotate(-45, Y); Beta kept the 45.
        GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(0.4F, 0.4F, 0.4F);
        if (stack.getItem().shouldRotateAroundWhenRendering()) {
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        }
        renderItem(entity, stack);
        GlStateManager.popMatrix();
    }

    /** Called from LayerHeldItem's position for the right hand. */
    public static void renderThirdPerson(EntityLivingBase entity, ItemStack stack) {
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).fishEntity != null
            && stack.getItem() == Items.FISHING_ROD) {
            // Beta drew a cast fishing rod as a stick; the line runs from its tip.
            stack = new ItemStack(Items.STICK);
        }

        GlStateManager.pushMatrix();
        // Undo LayerHeldItem's rotate(-90, X), rotate(180, Y), translate(1/16, 0.125, -0.625)
        // to get back to the arm pivot (ModelBiped.postRenderArm), where Beta started.
        GlStateManager.translate(-0.0625F, -0.125F, 0.625F);
        GlStateManager.rotate(-180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);

        GlStateManager.translate(-0.0625F, 0.4375F, 0.0625F);
        Item item = stack.getItem();
        if (isBetaBlock(stack)) {
            float scale = 0.375F;
            GlStateManager.translate(0.0F, 0.1875F, -0.3125F);
            GlStateManager.rotate(20.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.scale(scale, -scale, scale);
        } else if (item.isFull3D()) {
            float scale = 0.625F;
            if (item.shouldRotateAroundWhenRendering()) {
                GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.translate(0.0F, -0.125F, 0.0F);
            }
            GlStateManager.translate(0.0F, 0.1875F, 0.0F);
            GlStateManager.scale(scale, -scale, scale);
            GlStateManager.rotate(-100.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
        } else {
            float scale = 0.375F;
            GlStateManager.translate(0.25F, 0.1875F, -0.1875F);
            GlStateManager.scale(scale, scale, scale);
            GlStateManager.rotate(60.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(20.0F, 0.0F, 0.0F, 1.0F);
        }
        renderItem(entity, stack);
        GlStateManager.popMatrix();
    }

    /** Beta ItemRenderer.renderItem: a centred cube for blocks, the tilted icon for everything else. */
    private static void renderItem(EntityLivingBase entity, ItemStack stack) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem renderItem = mc.getRenderItem();
        IBakedModel model = ForgeHooksClient.handleCameraTransforms(
            renderItem.getItemModelWithOverrides(stack, entity.world, entity),
            ItemCameraTransforms.TransformType.NONE, false);

        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.pushMatrix();

        if (!isBetaBlock(stack)) {
            GlStateManager.translate(0.0F, -0.3F, 0.0F);
            GlStateManager.scale(1.5F, 1.5F, 1.5F);
            GlStateManager.rotate(50.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(335.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.translate(-0.9375F, -0.0625F, 0.0F);
            // Generated model -> Beta's icon space (see class comment); renderItem
            // itself translates by -0.5 on every axis, hence the +0.5.
            GlStateManager.translate(1.0F, 0.0F, 0.46875F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.5F, 0.5F, 0.5F);
        }
        renderItem.renderItem(stack, model);

        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
    }

    /** Beta's renderItemIn3d check, approximated as a block item with a 3D model. */
    private static boolean isBetaBlock(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemBlock)) return false;
        IBakedModel model = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(stack);
        return model != null && model.isGui3d();
    }
}
