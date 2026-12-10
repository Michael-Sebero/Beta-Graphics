package com.michaelsebero.betagraphics.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.color.ItemColors;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.pipeline.LightUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Beta 1.7.3 dropped/thrown item geometry (RenderItem.doRenderItem,
 * RenderSnowball.doRender).
 *
 * Beta drew a non-block item as one single-sided 1x1 quad spanning
 * x -0.5..0.5, y -0.25..0.75, normal straight up, so the item lighting lit it
 * at full strength from every angle. 1.12.2's generated item models are a
 * front face, a back face and per-pixel edges; drawing only the front
 * (SOUTH) faces, every layer with its tint, gives Beta's paper-thin card
 * while keeping multi-layer and tinted items (potions, spawn eggs, leather
 * armour) correct, and enchanted items keep the modern glint. GL lighting is switched off for it, which is what Beta's
 * clamped up-facing normal amounted to; the lightmap still applies the
 * block light, as Beta's getEntityBrightness colour did.
 */
public final class BetaItemHelper {

    private static final ResourceLocation GLINT_TEXTURE = new ResourceLocation("textures/misc/enchanted_item_glint.png");
    private static final int GLINT_COLOR = -8372020;

    private BetaItemHelper() {}

    /**
     * Draws the flat card for {@code model}. Returns false, drawing nothing,
     * if the model has no front faces (built-in or fully 3D item models), so
     * the caller can fall back to vanilla rendering.
     */
    public static boolean renderFlatItem(ItemStack stack, IBakedModel model) {
        if (model.isBuiltInRenderer()) return false;

        List<BakedQuad> front = new ArrayList<>();
        addFrontQuads(front, model.getQuads(null, null, 0L));
        for (EnumFacing side : EnumFacing.VALUES) {
            addFrontQuads(front, model.getQuads(null, side, 0L));
        }
        if (front.isEmpty()) return false;

        ItemColors itemColors = Minecraft.getMinecraft().getItemColors();

        GlStateManager.pushMatrix();
        // Generated item faces fill x/y 0..1 with the front face at z = 8.5/16.
        GlStateManager.translate(-0.5F, -0.25F, -0.53125F);
        GlStateManager.disableLighting();

        drawQuads(stack, front, itemColors, 0);
        if (stack.hasEffect()) {
            renderGlint(front);
        }

        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        return true;
    }

    /** Draws the quads with their item tint, or with {@code forcedColor} when non-zero. */
    private static void drawQuads(ItemStack stack, List<BakedQuad> quads, ItemColors itemColors, int forcedColor) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.ITEM);
        for (BakedQuad quad : quads) {
            int color = forcedColor;
            if (color == 0) {
                color = -1;
                if (quad.hasTintIndex()) {
                    color = itemColors.colorMultiplier(stack, quad.getTintIndex());
                    if (EntityRenderer.anaglyphEnable) {
                        color = TextureUtil.anaglyphColor(color);
                    }
                    color |= 0xFF000000;
                }
            }
            LightUtil.renderQuadColor(buffer, quad, color);
        }
        tessellator.draw();
    }

    /**
     * Enchantment glint over the flat card. Beta had no enchantments; the modern
     * glint is kept (RenderItem.renderEffect: two scrolling layers in the texture matrix).
     */
    private static void renderGlint(List<BakedQuad> quads) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.depthMask(false);
        GlStateManager.depthFunc(514);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_COLOR, GlStateManager.DestFactor.ONE);
        mc.getTextureManager().bindTexture(GLINT_TEXTURE);
        GlStateManager.matrixMode(5890);
        GlStateManager.pushMatrix();
        GlStateManager.scale(8.0F, 8.0F, 8.0F);
        GlStateManager.translate((float) (Minecraft.getSystemTime() % 3000L) / 3000.0F / 8.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-50.0F, 0.0F, 0.0F, 1.0F);
        drawQuads(ItemStack.EMPTY, quads, null, GLINT_COLOR);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.scale(8.0F, 8.0F, 8.0F);
        GlStateManager.translate(-(float) (Minecraft.getSystemTime() % 4873L) / 4873.0F / 8.0F, 0.0F, 0.0F);
        GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
        drawQuads(ItemStack.EMPTY, quads, null, GLINT_COLOR);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthFunc(515);
        GlStateManager.depthMask(true);
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
    }

    private static void addFrontQuads(List<BakedQuad> out, List<BakedQuad> quads) {
        if (quads == null) return;
        for (BakedQuad quad : quads) {
            if (quad.getFace() == EnumFacing.SOUTH) out.add(quad);
        }
    }

    /**
     * Beta's dropped-block scale: 0.25 for normal cubes, 0.5 for blocks that
     * didn't render as a normal block (stairs, fences, cactus...), except
     * slabs and pistons, which Beta special-cased back to 0.25. Beta's chest
     * was a plain textured cube, so chests stay at 0.25 too.
     */
    @SuppressWarnings("deprecation")
    public static float getBetaBlockScale(ItemStack stack) {
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        if (block instanceof BlockSlab || block instanceof BlockPistonBase
            || block instanceof BlockChest || block instanceof BlockEnderChest) {
            return 0.25F;
        }
        IBlockState state;
        try {
            state = block.getStateFromMeta(stack.getMetadata());
        } catch (RuntimeException e) {
            state = block.getDefaultState();
        }
        return state.isFullCube() ? 0.25F : 0.5F;
    }

    /**
     * Extra turn about Y for a block icon so its faces sit where Beta put them.
     *
     * Beta's drawItemIntoGui viewed the cube from Y = -45 degrees with Z mirrored,
     * showing the south face on the left and the east face on the right; 1.12.2's
     * standard "gui" view (30, 225, 0) shows east on the left and north on the right.
     * Turning by +90 reproduces Beta's view. Blocks with a front (furnace, dispenser,
     * pumpkin...) have it on north in 1.12.2's item models but had it on south in
     * Beta's inventory rendering, so they turn by -90 instead, which also puts the
     * front on the left. Only standard block models are touched: built-in renderers
     * (chests), items and models with their own GUI angle (stairs...) keep theirs.
     */
    public static float betaGuiBlockTurn(net.minecraft.item.ItemStack stack, net.minecraft.client.renderer.block.model.IBakedModel model) {
        if (!(stack.getItem() instanceof net.minecraft.item.ItemBlock) || !model.isGui3d() || model.isBuiltInRenderer()) {
            return 0.0F;
        }
        net.minecraft.client.renderer.block.model.ItemTransformVec3f gui = model.getItemCameraTransforms().gui;
        if (gui.rotation.x != 30.0F || gui.rotation.y != 225.0F || gui.rotation.z != 0.0F) return 0.0F;
        net.minecraft.block.Block block = ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock();
        for (net.minecraft.block.properties.IProperty<?> property : block.getBlockState().getProperties()) {
            if (property instanceof net.minecraft.block.properties.PropertyDirection && "facing".equals(property.getName())) {
                return -90.0F;
            }
        }
        return 90.0F;
    }
}
