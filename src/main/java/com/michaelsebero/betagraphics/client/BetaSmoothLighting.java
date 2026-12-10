package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.DimensionType;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Beta 1.7.3's smooth lighting (RenderBlocks.renderStandardBlockWithAmbientOcclusion),
 * computed exactly.
 *
 * Beta had no lightmap. For each face it took the layer of blocks in front of the
 * face and sampled, in that layer, the block straight ahead (C), the four edge
 * neighbours and the four diagonal corners. Every sample is a brightness,
 *   lightBrightnessTable[max(sky - skylightSubtracted, block, emission of the block being drawn)],
 * so an opaque neighbour (which stores no light) gives table[0]. A face corner is
 * the plain average of C, its two edges and its diagonal, and the four values are
 * baked into the vertex colours. If both edges at a corner are solid
 * (Material.getCanBlockGrass, 1.12.2's Material.blocksLight) the diagonal can't be
 * seen and the first edge is used in its place.
 *
 * 1.12.2 instead interpolates light levels into lightmap coordinates and multiplies
 * by a separate occlusion factor. The two only agree in full light.
 *
 * Because the result is baked, the chunk has to be rebuilt whenever
 * skylightSubtracted changes, as Beta did (see BetaGraphicsEventHandler).
 */
public final class BetaSmoothLighting {

    private BetaSmoothLighting() {}

    /** Lightmap coordinate (0..1 float form used by the Forge pipeline) for level 15. */
    public static final float FULL_BRIGHT = 15.0F * 0x20 / 0xFFFF;

    /**
     * In-face axes for each face, in Beta's order. Index = EnumFacing ordinal
     * (DOWN, UP, NORTH, SOUTH, WEST, EAST). The first axis's edge stands in for a
     * hidden corner: X for the Y and Z faces, Z for the X faces.
     */
    private static final EnumFacing[] U_NEG = {
        EnumFacing.WEST, EnumFacing.WEST, EnumFacing.WEST, EnumFacing.WEST, EnumFacing.NORTH, EnumFacing.NORTH};
    private static final EnumFacing[] V_NEG = {
        EnumFacing.NORTH, EnumFacing.NORTH, EnumFacing.DOWN, EnumFacing.DOWN, EnumFacing.DOWN, EnumFacing.DOWN};

    /** Whether vertex colours should carry Beta's baked brightness right now. */
    public static boolean isActive() {
        if (!BetaGraphicsConfig.lighting.betaAmbientOcclusion) return false;
        WorldClient world = Minecraft.getMinecraft().world;
        // The End keeps vanilla's lightmap (see MixinEntityRenderer), so it keeps vanilla AO too.
        return world != null && world.provider.getDimensionType() != DimensionType.THE_END;
    }

    /**
     * Beta's four corner brightnesses for one face of the block at {@code pos}.
     * Written to {@code out} as [u-v-, u+v-, u-v+, u+v+] in the face's axes
     * (see {@link #axisU}/{@link #axisV}).
     */
    public static void faceCorners(IBlockAccess world, BlockPos pos, int emission, EnumFacing face, float[] out) {
        WorldClient client = Minecraft.getMinecraft().world;
        if (client == null) {
            out[0] = out[1] = out[2] = out[3] = 1.0F;
            return;
        }
        float[] table = client.provider.getLightBrightnessTable();
        int sub = client.getSkylightSubtracted();

        EnumFacing uNeg = U_NEG[face.ordinal()];
        EnumFacing vNeg = V_NEG[face.ordinal()];
        EnumFacing uPos = uNeg.getOpposite();
        EnumFacing vPos = vNeg.getOpposite();

        BlockPos layer = pos.offset(face);
        BlockPos un = layer.offset(uNeg);
        BlockPos up = layer.offset(uPos);
        BlockPos vn = layer.offset(vNeg);
        BlockPos vp = layer.offset(vPos);

        float c = brightness(world, layer, emission, table, sub);
        float bUn = brightness(world, un, emission, table, sub);
        float bUp = brightness(world, up, emission, table, sub);
        float bVn = brightness(world, vn, emission, table, sub);
        float bVp = brightness(world, vp, emission, table, sub);
        boolean sUn = solid(world, un);
        boolean sUp = solid(world, up);
        boolean sVn = solid(world, vn);
        boolean sVp = solid(world, vp);

        float cNN = sUn && sVn ? bUn : brightness(world, un.offset(vNeg), emission, table, sub);
        float cPN = sUp && sVn ? bUp : brightness(world, up.offset(vNeg), emission, table, sub);
        float cNP = sUn && sVp ? bUn : brightness(world, un.offset(vPos), emission, table, sub);
        float cPP = sUp && sVp ? bUp : brightness(world, up.offset(vPos), emission, table, sub);

        out[0] = (c + bUn + bVn + cNN) / 4.0F;
        out[1] = (c + bUp + bVn + cPN) / 4.0F;
        out[2] = (c + bUn + bVp + cNP) / 4.0F;
        out[3] = (c + bUp + bVp + cPP) / 4.0F;
    }

    /**
     * Blocks Beta lit in two ways: renderBlockRepeater and renderBlockLever drew their base
     * with renderStandardBlock (smooth-lit) and the torches / handle with flat quads. 1.12.2's
     * models for both turn smooth lighting off altogether, so they are sent down the smooth
     * path and split per quad by texture.
     */
    public static boolean isSplitLit(net.minecraft.block.state.IBlockState state) {
        net.minecraft.block.Block block = state.getBlock();
        return block instanceof net.minecraft.block.BlockRedstoneRepeater || block instanceof net.minecraft.block.BlockLever;
    }

    /** The flat-lit part of a split-lit block: the repeater's torches, the lever's handle. */
    public static boolean isFlatPart(net.minecraft.block.state.IBlockState state, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
        if (sprite == null) return false;
        String name = sprite.getIconName();
        net.minecraft.block.Block block = state.getBlock();
        if (block instanceof net.minecraft.block.BlockRedstoneRepeater) return name.contains("redstone_torch");
        if (block instanceof net.minecraft.block.BlockLever) return name.endsWith("lever");
        return false;
    }

    /**
     * Beta's flat brightness for those parts: the block's own brightness (raised to its light
     * level), and for a lit repeater's torches halfway to full, (f + 1) / 2. Unshaded.
     */
    public static float flatPartBrightness(IBlockAccess world, BlockPos pos, net.minecraft.block.state.IBlockState state) {
        WorldClient client = Minecraft.getMinecraft().world;
        if (client == null) return 1.0F;
        int emission = state.getLightValue(world, pos);
        float f = brightness(world, pos, emission, client.provider.getLightBrightnessTable(), client.getSkylightSubtracted());
        if (emission > 0 && state.getBlock() instanceof net.minecraft.block.BlockRedstoneRepeater) f = (f + 1.0F) * 0.5F;
        return f;
    }

    /** Where a vertex lies along one axis of its quad, 0 = minimum edge, 1 = maximum (block cell if flat). */
    public static float fraction(float p, float lo, float hi) {
        if (hi - lo < 1.0E-4F) return Math.min(Math.max(p, 0.0F), 1.0F);
        return Math.min(Math.max((p - lo) / (hi - lo), 0.0F), 1.0F);
    }

    /** Blends the four corners [u-v-, u+v-, u-v+, u+v+]: Beta's values exactly at a quad's corners. */
    public static float bilinear(float[] corners, float tu, float tv) {
        return (corners[0] * (1 - tu) + corners[1] * tu) * (1 - tv)
             + (corners[2] * (1 - tu) + corners[3] * tu) * tv;
    }

    /** 0 = x, 1 = y, 2 = z: the in-face axis whose edge Beta preferred. */
    public static int axisU(EnumFacing face) {
        return U_NEG[face.ordinal()].getAxis().ordinal();
    }

    public static int axisV(EnumFacing face) {
        return V_NEG[face.ordinal()].getAxis().ordinal();
    }

    /**
     * Sides Beta's ChunkCache.getLightValueExt read for slabs, stairs and farmland:
     * up and the four horizontals, never down. (1.12.2 also reads down.)
     */
    private static final EnumFacing[] BETA_NEIGHBOURS = {
        EnumFacing.UP, EnumFacing.EAST, EnumFacing.WEST, EnumFacing.SOUTH, EnumFacing.NORTH};

    /** Block.getBlockBrightness -> ChunkCache.getBrightness(x, y, z, lightValue[drawn block]). */
    private static float brightness(IBlockAccess world, BlockPos pos, int emission, float[] table, int sub) {
        return table[Math.max(lightValue(world, pos, sub), emission)];
    }

    /** ChunkCache.getLightValueExt(x, y, z, true). */
    private static int lightValue(IBlockAccess world, BlockPos pos, int sub) {
        if (pos.getY() < 0) return 0;
        if (world.getBlockState(pos).useNeighborBrightness()) {
            int light = 0;
            for (EnumFacing side : BETA_NEIGHBOURS) {
                light = Math.max(light, storedLight(world, pos.offset(side), sub));
            }
            return light;
        }
        return storedLight(world, pos, sub);
    }

    /** Chunk.getBlockLightValue: max(sky - skylightSubtracted, block); nothing below the world. */
    private static int storedLight(IBlockAccess world, BlockPos pos, int sub) {
        if (pos.getY() < 0) return 0;
        int sky;
        int block;
        if (world instanceof ChunkCache) {
            sky = ((ChunkCache) world).getLightFor(EnumSkyBlock.SKY, pos);
            block = ((ChunkCache) world).getLightFor(EnumSkyBlock.BLOCK, pos);
        } else if (world instanceof World) {
            sky = ((World) world).getLightFor(EnumSkyBlock.SKY, pos);
            block = ((World) world).getLightFor(EnumSkyBlock.BLOCK, pos);
        } else {
            int packed = world.getCombinedLight(pos, 0);
            sky = packed >> 20 & 15;
            block = packed >> 4 & 15;
        }
        return Math.max(Math.max(sky - sub, 0), block);
    }

    /** !Block.canBlockGrass[id]: the material is a solid one (not air, plants, circuits, fire, portal). */
    private static boolean solid(IBlockAccess world, BlockPos pos) {
        return world.getBlockState(pos).getMaterial().blocksLight();
    }
}
