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
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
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
 * armour) correct. GL lighting is switched off for it, which is what Beta's
 * clamped up-facing normal amounted to; the lightmap still applies the
 * block light, as Beta's getEntityBrightness colour did.
 */
public final class BetaItemHelper {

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

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.ITEM);
        for (BakedQuad quad : front) {
            int color = -1;
            if (quad.hasTintIndex()) {
                color = itemColors.colorMultiplier(stack, quad.getTintIndex());
                if (EntityRenderer.anaglyphEnable) {
                    color = TextureUtil.anaglyphColor(color);
                }
                color |= 0xFF000000;
            }
            LightUtil.renderQuadColor(buffer, quad, color);
        }
        tessellator.draw();

        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        return true;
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
}
