package com.michaelsebero.betagraphics.client;

import com.google.common.collect.ImmutableList;
import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Beta 1.7.3's fire (RenderBlocks.renderBlockFire) and redstone wire
 * (renderBlockRedstoneWire), rebuilt vertex for vertex.
 *
 * Wire: a lone piece is Beta's "+" cross; a straight run (or a single connection) is the
 * line tile; corners and junctions are the cross cropped to the connected arms; wire
 * climbing a block is the line tile on its face. Tiles are Beta's terrain.png 164/165,
 * tinted by 1.12.2's power colour, which matches Beta's formula.
 *
 * The tilted planes over a solid floor, the leaning planes against burnable
 * neighbours and under a burnable ceiling, with the texture layer and mirroring
 * chosen from the block's position like Beta. 1.12.2's fire multipart picks models
 * at random.
 */
public final class BetaBlockShapes {

    private BetaBlockShapes() {}

    /** The block the chunk renderer is drawing on this thread (fire depends on its neighbours). */
    private static final ThreadLocal<IBlockAccess> WORLD = new ThreadLocal<>();
    private static final ThreadLocal<BlockPos> POS = new ThreadLocal<>();

    public static void setContext(IBlockAccess world, BlockPos pos) {
        WORLD.set(world);
        POS.set(pos);
    }

    public static boolean isActive() {
        return BetaGraphicsConfig.world.betaBlockShapes;
    }

    // ── Fire ──────────────────────────────────────────────────────────────────

    public static final IBakedModel FIRE = new FireModel();

    private static List<BakedQuad> buildFire(IBlockAccess world, BlockPos pos) {
        TextureAtlasSprite layer0 = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_0");
        TextureAtlasSprite layer1 = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
        Quads q0 = new Quads(layer0, false);
        Quads q1 = new Quads(layer1, false);
        int wx = pos.getX(), wy = pos.getY(), wz = pos.getZ();
        double u0 = 0, u1 = 16;
        double f1 = 1.4;
        BlockPos below = pos.down();
        IBlockState belowState = world.getBlockState(below);

        if (!belowState.isNormalCube() && !catches(world, below, EnumFacing.UP)) {
            double f3 = 0.2, f2 = 0.0625;
            Quads q = (wx + wy + wz & 1) == 1 ? q1 : q0;
            if ((wx / 2 + wy / 2 + wz / 2 & 1) == 1) { double t = u1; u1 = u0; u0 = t; }

            if (catches(world, pos.west(), EnumFacing.EAST)) {
                q.quad(f3, f1 + f2, 1, u1, 0,   0, f2, 1, u1, 16,   0, f2, 0, u0, 16,   f3, f1 + f2, 0, u0, 0);
                q.quad(f3, f1 + f2, 0, u0, 0,   0, f2, 0, u0, 16,   0, f2, 1, u1, 16,   f3, f1 + f2, 1, u1, 0);
            }
            if (catches(world, pos.east(), EnumFacing.WEST)) {
                q.quad(1 - f3, f1 + f2, 0, u0, 0,   1, f2, 0, u0, 16,   1, f2, 1, u1, 16,   1 - f3, f1 + f2, 1, u1, 0);
                q.quad(1 - f3, f1 + f2, 1, u1, 0,   1, f2, 1, u1, 16,   1, f2, 0, u0, 16,   1 - f3, f1 + f2, 0, u0, 0);
            }
            if (catches(world, pos.north(), EnumFacing.SOUTH)) {
                q.quad(0, f1 + f2, f3, u1, 0,   0, f2, 0, u1, 16,   1, f2, 0, u0, 16,   1, f1 + f2, f3, u0, 0);
                q.quad(1, f1 + f2, f3, u0, 0,   1, f2, 0, u0, 16,   0, f2, 0, u1, 16,   0, f1 + f2, f3, u1, 0);
            }
            if (catches(world, pos.south(), EnumFacing.NORTH)) {
                q.quad(1, f1 + f2, 1 - f3, u0, 0,   1, f2, 1, u0, 16,   0, f2, 1, u1, 16,   0, f1 + f2, 1 - f3, u1, 0);
                q.quad(0, f1 + f2, 1 - f3, u1, 0,   0, f2, 1, u1, 16,   1, f2, 1, u0, 16,   1, f1 + f2, 1 - f3, u0, 0);
            }
            if (catches(world, pos.up(), EnumFacing.DOWN)) {
                double top = 1, low = 1 - 0.2; // ++y, f1 = -0.2
                if ((wx + (wy + 1) + wz & 1) == 0) {
                    q0.quad(0, low, 0, 16, 0,   1, top, 0, 16, 16,   1, top, 1, 0, 16,   0, low, 1, 0, 0);
                    q1.quad(1, low, 1, 16, 0,   0, top, 1, 16, 16,   0, top, 0, 0, 16,   1, low, 0, 0, 0);
                } else {
                    q0.quad(0, low, 1, 16, 0,   0, top, 0, 16, 16,   1, top, 0, 0, 16,   1, low, 1, 0, 0);
                    q1.quad(1, low, 0, 16, 0,   1, top, 1, 16, 16,   0, top, 1, 0, 16,   0, low, 0, 0, 0);
                }
            }
        } else {
            double a = 0.5 + 0.2, b = 0.5 - 0.2, c = 0.5 - 0.3, d = 0.5 + 0.3;
            q0.quad(c, f1, 1, u1, 0,   a, 0, 1, u1, 16,   a, 0, 0, u0, 16,   c, f1, 0, u0, 0);
            q0.quad(d, f1, 0, u1, 0,   b, 0, 0, u1, 16,   b, 0, 1, u0, 16,   d, f1, 1, u0, 0);
            q1.quad(1, f1, d, u1, 0,   1, 0, b, u1, 16,   0, 0, b, u0, 16,   0, f1, d, u0, 0);
            q1.quad(0, f1, c, u1, 0,   0, 0, a, u1, 16,   1, 0, a, u0, 16,   1, f1, c, u0, 0);
            double e = 0.5 - 0.5, g = 0.5 + 0.5, m = 0.5 - 0.4, n = 0.5 + 0.4;
            q1.quad(m, f1, 0, u0, 0,   e, 0, 0, u0, 16,   e, 0, 1, u1, 16,   m, f1, 1, u1, 0);
            q1.quad(n, f1, 1, u0, 0,   g, 0, 1, u0, 16,   g, 0, 0, u1, 16,   n, f1, 0, u1, 0);
            q0.quad(0, f1, n, u0, 0,   0, 0, g, u0, 16,   1, 0, g, u1, 16,   1, f1, n, u1, 0);
            q0.quad(1, f1, m, u0, 0,   1, 0, e, u0, 16,   0, 0, e, u1, 16,   0, f1, m, u1, 0);
        }
        List<BakedQuad> all = new ArrayList<>(q0.list());
        all.addAll(q1.list());
        return all;
    }

    private static boolean catches(IBlockAccess world, BlockPos pos, EnumFacing face) {
        return ((BlockFire) Blocks.FIRE).canCatchFire(world, pos, face);
    }

    // ── Redstone wire ─────────────────────────────────────────────────────────

    private static final java.util.Map<IBlockState, IBakedModel> WIRES = new java.util.concurrent.ConcurrentHashMap<>();

    /** Beta's renderBlockRedstoneWire for an actual wire state (connections come from its properties). */
    public static IBakedModel wire(IBlockState state) {
        return WIRES.computeIfAbsent(state, BetaBlockShapes::buildWire);
    }

    /** Called after a texture reload: sprites change identity. */
    public static void clearCaches() {
        WIRES.clear();
    }

    private static IBakedModel buildWire(IBlockState state) {
        net.minecraft.client.renderer.texture.TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        TextureAtlasSprite cross = map.getAtlasSprite("betagraphics:blocks/redstone_dust_cross");
        TextureAtlasSprite line = map.getAtlasSprite("betagraphics:blocks/redstone_dust_line");
        // Beta's connection flags: west, east, north (z-1), south; "up" also counts as connected.
        String w = attach(state, BlockRedstoneWire.WEST), e = attach(state, BlockRedstoneWire.EAST);
        String n = attach(state, BlockRedstoneWire.NORTH), so = attach(state, BlockRedstoneWire.SOUTH);
        boolean fw = !"none".equals(w), fe = !"none".equals(e), fn = !"none".equals(n), fs = !"none".equals(so);

        int shape = 0;
        if ((fw || fe) && !fn && !fs) shape = 1;
        if ((fn || fs) && !fe && !fw) shape = 2;

        double y = 0.015625;
        double x0 = 0, x1 = 1, z0 = 0, z1 = 1, u0 = 0, u1 = 16, v0 = 0, v1 = 16;
        Quads q = new Quads(shape == 0 ? cross : line, false, 0);
        if (shape == 0) {
            if (fw || fe || fn || fs) {
                if (!fw) { x0 += 0.3125; u0 += 5; }
                if (!fe) { x1 -= 0.3125; u1 -= 5; }
                if (!fn) { z0 += 0.3125; v0 += 5; }
                if (!fs) { z1 -= 0.3125; v1 -= 5; }
            }
            q.quad(x1, y, z1, u1, v1,   x1, y, z0, u1, v0,   x0, y, z0, u0, v0,   x0, y, z1, u0, v1);
        } else if (shape == 1) {
            q.quad(x1, y, z1, u1, v1,   x1, y, z0, u1, v0,   x0, y, z0, u0, v0,   x0, y, z1, u0, v1);
        } else {
            q.quad(x1, y, z1, u1, v1,   x1, y, z0, u0, v1,   x0, y, z0, u0, v0,   x0, y, z1, u1, v0);
        }

        // Wire climbing the side of a block: the line tile on the wall, 1/64 out from it.
        Quads wall = new Quads(line, false, 0);
        double d = 0.015625, top = 1.021875;
        if ("up".equals(w)) {
            wall.quad(d, top, 1, 16, 0,   d, 0, 1, 0, 0,   d, 0, 0, 0, 16,   d, top, 0, 16, 16);
        }
        if ("up".equals(e)) {
            wall.quad(1 - d, 0, 1, 0, 16,   1 - d, top, 1, 16, 16,   1 - d, top, 0, 16, 0,   1 - d, 0, 0, 0, 0);
        }
        if ("up".equals(n)) {
            wall.quad(1, 0, d, 0, 16,   1, top, d, 16, 16,   0, top, d, 16, 0,   0, 0, d, 0, 0);
        }
        if ("up".equals(so)) {
            wall.quad(1, top, 1 - d, 16, 0,   1, 0, 1 - d, 0, 0,   0, 0, 1 - d, 0, 16,   0, top, 1 - d, 16, 16);
        }
        List<BakedQuad> all = new ArrayList<>(q.list());
        all.addAll(wall.list());
        return new StaticModel(ImmutableList.copyOf(all), cross);
    }

    /** "none", "side" or "up" (BlockRedstoneWire.EnumAttachPosition is package-private). */
    private static String attach(IBlockState state, net.minecraft.block.properties.IProperty<?> property) {
        Object value = state.getProperties().get(property);
        return value instanceof net.minecraft.util.IStringSerializable
            ? ((net.minecraft.util.IStringSerializable) value).getName() : "none";
    }

    private static final class StaticModel extends Base {
        private final List<BakedQuad> quads;
        private final TextureAtlasSprite particle;

        StaticModel(List<BakedQuad> quads, TextureAtlasSprite particle) {
            this.quads = quads;
            this.particle = particle;
        }

        @Override
        public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
            return side == null ? this.quads : Collections.emptyList();
        }

        @Override public TextureAtlasSprite getParticleTexture() { return this.particle; }
    }

    // ── Shared ────────────────────────────────────────────────────────────────

    /** Collects quads given as Beta tessellator vertices (block-local position, texture pixels 0-16). */
    static final class Quads {
        private final TextureAtlasSprite sprite;
        private final boolean shade;
        private final int tint;
        private final List<BakedQuad> quads = new ArrayList<>();

        Quads(TextureAtlasSprite sprite, boolean shade) {
            this(sprite, shade, -1);
        }

        Quads(TextureAtlasSprite sprite, boolean shade, int tint) {
            this.sprite = sprite;
            this.shade = shade;
            this.tint = tint;
        }

        void quad(double... v) {
            float[][] p = new float[4][];
            for (int i = 0; i < 4; i++) {
                p[i] = new float[]{(float) v[i * 5], (float) v[i * 5 + 1], (float) v[i * 5 + 2]};
            }
            // Face normal from the winding (Beta's vertex order is counter-clockwise from the front).
            float ax = p[2][0] - p[0][0], ay = p[2][1] - p[0][1], az = p[2][2] - p[0][2];
            float bx = p[3][0] - p[1][0], by = p[3][1] - p[1][1], bz = p[3][2] - p[1][2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 0) { nx /= len; ny /= len; nz /= len; }
            int normal = ((int) (nx * 127) & 0xFF) | ((int) (ny * 127) & 0xFF) << 8 | ((int) (nz * 127) & 0xFF) << 16;
            int[] data = new int[28];
            for (int i = 0; i < 4; i++) {
                int o = i * 7;
                data[o] = Float.floatToRawIntBits(p[i][0]);
                data[o + 1] = Float.floatToRawIntBits(p[i][1]);
                data[o + 2] = Float.floatToRawIntBits(p[i][2]);
                data[o + 3] = -1;
                data[o + 4] = Float.floatToRawIntBits(this.sprite.getInterpolatedU(Math.min(v[i * 5 + 3], 15.99)));
                data[o + 5] = Float.floatToRawIntBits(this.sprite.getInterpolatedV(Math.min(v[i * 5 + 4], 15.99)));
                data[o + 6] = normal;
            }
            EnumFacing face = EnumFacing.getFacingFromVector(nx, ny, nz);
            this.quads.add(new BakedQuad(data, this.tint, face, this.sprite, this.shade, DefaultVertexFormats.ITEM));
        }

        List<BakedQuad> list() {
            return ImmutableList.copyOf(this.quads);
        }
    }

    private abstract static class Base implements IBakedModel {
        @Override public boolean isAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public ItemCameraTransforms getItemCameraTransforms() { return ItemCameraTransforms.DEFAULT; }
        @Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }
    }

    private static final class FireModel extends Base {
        @Override
        public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
            IBlockAccess world = WORLD.get();
            BlockPos pos = POS.get();
            if (side != null || world == null || pos == null) return Collections.emptyList();
            return buildFire(world, pos);
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_0");
        }
    }
}
