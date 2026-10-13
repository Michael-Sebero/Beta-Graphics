package com.michaelsebero.betagraphics.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Entity blob shadows, Beta 1.7.3 style.
 *
 * 1.12.2's Render.renderShadow is already a straight port of Beta's (same
 * block scan, same "light above 3" cut-off, same alpha formula), with one
 * difference: Beta measured the entity's height above each block from
 *   posY + getShadowSize()
 * while 1.12.2 uses the feet. Beta's posY wasn't always the feet either
 * (items and vehicles were centred on it), so translated into 1.12.2's
 * feet-based posY the offset is:
 *   - mobs:                         height / 2  (Entity.getShadowSize default)
 *   - dropped items:                height      (yOffset h/2 + getShadowSize h/2)
 *   - boats, minecarts, TNT, sand:  height / 2  (yOffset h/2, getShadowSize 0)
 *   - players, everything else:     0
 * so mob shadows are fainter than modern ones (a zombie's by 0.225 alpha)
 * and fade faster as they jump.
 *
 * Beta read light with world.skylightSubtracted applied, so outdoor shadows
 * vanish at night; BetaGraphicsEventHandler keeps that value current on the
 * client world, which getLightFromNeighbors / getLightBrightness use.
 */
public final class BetaShadowHelper {

    private static final ResourceLocation SHADOW_TEXTURE = new ResourceLocation("textures/misc/shadow.png");

    private BetaShadowHelper() {}

    public static float getBetaShadowOffset(Entity entity) {
        if (entity instanceof EntityPlayer) return 0.0F;
        if (entity instanceof EntityLivingBase) return entity.height / 2.0F;
        if (entity instanceof EntityItem) return entity.height;
        if (entity instanceof EntityBoat || entity instanceof EntityMinecart
            || entity instanceof EntityTNTPrimed || entity instanceof EntityFallingBlock) {
            return entity.height / 2.0F;
        }
        return 0.0F;
    }

    /** Replacement body for Render.renderShadow. */
    public static void renderShadow(RenderManager renderManager, float shadowSize, Entity entity,
                                    double x, double y, double z, float shadowAlpha, float partialTicks) {
        World world = renderManager.world;
        if (world == null) return;

        float size = shadowSize;
        if (entity instanceof EntityLiving) {
            EntityLiving living = (EntityLiving) entity;
            size *= living.getRenderSizeModifier();
            if (living.isChild()) size *= 0.5F;
        }

        double ex = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double feetY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
        double ez = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
        float offset = getBetaShadowOffset(entity);
        double ey = feetY + offset;

        // Render-space minus world-space, to place quads relative to the camera.
        double xOffset = x - ex;
        double yOffset = y - feetY;
        double zOffset = z - ez;

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        renderManager.renderEngine.bindTexture(SHADOW_TEXTURE);
        GlStateManager.depthMask(false);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);

        BlockPos from = new BlockPos(MathHelper.floor(ex - size), MathHelper.floor(ey - size), MathHelper.floor(ez - size));
        BlockPos to = new BlockPos(MathHelper.floor(ex + size), MathHelper.floor(ey), MathHelper.floor(ez + size));
        for (BlockPos pos : BlockPos.getAllInBoxMutable(from, to)) {
            IBlockState below = world.getBlockState(pos.down());
            if (below.getRenderType() != EnumBlockRenderType.INVISIBLE && world.getLightFromNeighbors(pos) > 3) {
                renderShadowOnBlock(buffer, world, below, pos, x, y + offset, z, shadowAlpha, size,
                    xOffset, yOffset, zOffset);
            }
        }

        tessellator.draw();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
    }

    /** Render.renderShadowSingle / Beta's renderShadowOnBlock. */
    private static void renderShadowOnBlock(BufferBuilder buffer, World world, IBlockState state, BlockPos pos,
                                            double x, double shadowY, double z, float shadowAlpha, float size,
                                            double xOffset, double yOffset, double zOffset) {
        if (!state.isFullCube()) return;

        double heightAboveBlock = shadowY - (pos.getY() + yOffset);
        double alpha = (shadowAlpha - heightAboveBlock / 2.0D) * 0.5D * world.getLightBrightness(pos);
        if (alpha < 0.0D) return;
        if (alpha > 1.0D) alpha = 1.0D;

        AxisAlignedBB box = state.getBoundingBox(world, pos);
        double x0 = pos.getX() + box.minX + xOffset;
        double x1 = pos.getX() + box.maxX + xOffset;
        double qy = pos.getY() + box.minY + yOffset + 0.015625D;
        double z0 = pos.getZ() + box.minZ + zOffset;
        double z1 = pos.getZ() + box.maxZ + zOffset;
        float u0 = (float) ((x - x0) / 2.0D / size + 0.5D);
        float u1 = (float) ((x - x1) / 2.0D / size + 0.5D);
        float v0 = (float) ((z - z0) / 2.0D / size + 0.5D);
        float v1 = (float) ((z - z1) / 2.0D / size + 0.5D);
        float a = (float) alpha;
        buffer.pos(x0, qy, z0).tex(u0, v0).color(1.0F, 1.0F, 1.0F, a).endVertex();
        buffer.pos(x0, qy, z1).tex(u0, v1).color(1.0F, 1.0F, 1.0F, a).endVertex();
        buffer.pos(x1, qy, z1).tex(u1, v1).color(1.0F, 1.0F, 1.0F, a).endVertex();
        buffer.pos(x1, qy, z0).tex(u1, v0).color(1.0F, 1.0F, 1.0F, a).endVertex();
    }
}
