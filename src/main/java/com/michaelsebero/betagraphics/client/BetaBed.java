package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.BetaGraphicsMod;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Beta 1.7.3's bed (RenderBlocks.renderBlockBed, BlockBed, ModelBed).
 *
 * A block-rendered half bed: the planks bottom at 3/16, the top at 9/16 and four
 * sides showing the lower 9/16 of the bed side/end tiles (the legs are painted on).
 * The face where the two halves meet is left out. Textures are Beta's terrain.png
 * tiles 134, 135 and 149-152; every bed colour draws as Beta's red bed.
 *
 * Lit flat, as Beta's render type 14 was: sides by the neighbouring block, bottom
 * and top by the bed's own cell (Beta lit the top from the block above; a bed lets
 * light through, so the two cells nearly always match).
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = BetaGraphicsMod.MOD_ID)
public final class BetaBed {

    private BetaBed() {}

    private static final String[] TEXTURES = {
        "bed_feet_top", "bed_head_top", "bed_feet_end", "bed_feet_side", "bed_head_side", "bed_head_end"};
    private static final ResourceLocation ITEM_TEXTURE = new ResourceLocation("betagraphics", "items/bed");
    private static final ResourceLocation ITEM_MODEL = new ResourceLocation("betagraphics", "item/bed");

    /** ModelBed.bedDirection[direction][side]: 2 = head end, 3 = foot end, 4/5 = long sides. */
    private static final int[][] BED_DIRECTION = {
        {1, 0, 3, 2, 5, 4}, {1, 0, 5, 4, 2, 3}, {1, 0, 2, 3, 4, 5}, {1, 0, 4, 5, 3, 2}};
    /** ModelBed.field_22280_a / field_22279_b: the side facing the other half. */
    private static final int[] INNER_SIDE = {3, 4, 2, 5};
    private static final int[] OPPOSITE = {2, 3, 0, 1};
    /** renderBlockBed's flipTexture side per direction. */
    private static final int[] FLIPPED_SIDE = {5, 3, 4, 2};

    private static final float TOP = 0.5625F;
    private static final float BOTTOM = 0.1875F;

    /** [direction * 2 + (head ? 1 : 0)] -> quads by side ordinal, index 6 = unculled. */
    private static volatile List<BakedQuad>[][] quads;
    public static final IBakedModel MODEL = new Model();

    public static boolean isActive() {
        return BetaGraphicsConfig.world.betaBed && quads != null;
    }

    // ── Resources ─────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onTextureStitchPre(TextureStitchEvent.Pre event) {
        if (!"textures".equals(event.getMap().getBasePath())) return;
        for (String name : TEXTURES) {
            event.getMap().registerSprite(new ResourceLocation("betagraphics", "blocks/" + name));
        }
        event.getMap().registerSprite(ITEM_TEXTURE);
        event.getMap().registerSprite(new ResourceLocation("betagraphics", "blocks/redstone_dust_cross"));
        event.getMap().registerSprite(new ResourceLocation("betagraphics", "blocks/redstone_dust_line"));
    }

    @SubscribeEvent
    public static void onTextureStitchPost(TextureStitchEvent.Post event) {
        if (!"textures".equals(event.getMap().getBasePath())) return;
        quads = build(event.getMap());
        BetaBlockShapes.clearCaches();
    }

    /** Beta's flat bed icon in place of the 3D item, for every colour. */
    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent event) {
        if (!BetaGraphicsConfig.world.betaBed) return;
        try {
            IModel model = ModelLoaderRegistry.getModel(ITEM_MODEL);
            IBakedModel baked = model.bake(model.getDefaultState(), DefaultVertexFormats.ITEM,
                ModelLoader.defaultTextureGetter());
            event.getModelRegistry().putObject(new ModelResourceLocation("minecraft:bed", "inventory"), baked);
        } catch (Exception e) {
            BetaGraphicsMod.LOGGER.warn("Couldn't load the Beta bed item model", e);
        }
    }

    // ── Geometry ──────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static List<BakedQuad>[][] build(TextureMap map) {
        TextureAtlasSprite planks = map.getAtlasSprite("minecraft:blocks/planks_oak");
        TextureAtlasSprite[] tiles = new TextureAtlasSprite[TEXTURES.length];
        for (int i = 0; i < TEXTURES.length; i++) tiles[i] = map.getAtlasSprite("betagraphics:blocks/" + TEXTURES[i]);

        List<BakedQuad>[][] out = new List[8][];
        for (int dir = 0; dir < 4; dir++) {
            for (int head = 0; head < 2; head++) {
                List<BakedQuad>[] bySide = new List[7];
                for (int i = 0; i < 7; i++) bySide[i] = new ArrayList<>();
                int inner = head == 1 ? INNER_SIDE[OPPOSITE[dir]] : INNER_SIDE[dir];
                for (EnumFacing face : EnumFacing.values()) {
                    int side = face.ordinal();
                    if (side == inner) continue;
                    TextureAtlasSprite sprite = side == 0 ? planks : tiles[tile(dir, head == 1, side)];
                    BakedQuad quad = quad(face, dir, side == FLIPPED_SIDE[dir], sprite);
                    // Beta always drew the top and bottom; the sides only next to non-opaque blocks.
                    bySide[side <= 1 ? 6 : side].add(quad);
                }
                for (int i = 0; i < 7; i++) bySide[i] = Collections.unmodifiableList(bySide[i]);
                out[dir * 2 + head] = bySide;
            }
        }
        return out;
    }

    /** BlockBed.getBlockTextureFromSideAndMetadata, as an index into TEXTURES. */
    private static int tile(int dir, boolean head, int side) {
        int j = BED_DIRECTION[dir][side];
        if (head) return j == 2 ? 5 : (j == 4 || j == 5) ? 4 : 1;
        return j == 3 ? 2 : (j == 4 || j == 5) ? 3 : 0;
    }

    /** Vertices in Beta's order for each face, with its texture mapping. */
    private static BakedQuad quad(EnumFacing face, int dir, boolean flip, TextureAtlasSprite sprite) {
        float[][] v;
        switch (face) {
            case DOWN:  v = new float[][]{{0, BOTTOM, 1}, {0, BOTTOM, 0}, {1, BOTTOM, 0}, {1, BOTTOM, 1}}; break;
            case UP:    v = new float[][]{{1, TOP, 1}, {1, TOP, 0}, {0, TOP, 0}, {0, TOP, 1}}; break;
            case NORTH: v = new float[][]{{0, TOP, 0}, {1, TOP, 0}, {1, 0, 0}, {0, 0, 0}}; break;
            case SOUTH: v = new float[][]{{0, TOP, 1}, {0, 0, 1}, {1, 0, 1}, {1, TOP, 1}}; break;
            case WEST:  v = new float[][]{{0, TOP, 1}, {0, TOP, 0}, {0, 0, 0}, {0, 0, 1}}; break;
            default:    v = new float[][]{{1, 0, 1}, {1, 0, 0}, {1, TOP, 0}, {1, TOP, 1}}; break;
        }
        int normal = (face.getXOffset() * 127 & 0xFF)
            | (face.getYOffset() * 127 & 0xFF) << 8
            | (face.getZOffset() * 127 & 0xFF) << 16;
        int[] data = new int[28];
        for (int i = 0; i < 4; i++) {
            float x = v[i][0], y = v[i][1], z = v[i][2];
            float u, w;
            switch (face) {
                case DOWN: u = x; w = z; break;
                case UP:
                    switch (dir) {
                        case 0:  u = z;     w = x;     break;
                        case 2:  u = 1 - z; w = 1 - x; break;
                        case 3:  u = x;     w = 1 - z; break;
                        default: u = 1 - x; w = z;     break;
                    }
                    break;
                case NORTH: u = 1 - x; w = 1 - y; break;
                case SOUTH: u = x;     w = 1 - y; break;
                case WEST:  u = z;     w = 1 - y; break;
                default:    u = 1 - z; w = 1 - y; break;
            }
            if (flip && face.getAxis() != EnumFacing.Axis.Y) u = 1 - u;
            int o = i * 7;
            data[o] = Float.floatToRawIntBits(x);
            data[o + 1] = Float.floatToRawIntBits(y);
            data[o + 2] = Float.floatToRawIntBits(z);
            data[o + 3] = -1;
            data[o + 4] = Float.floatToRawIntBits(sprite.getInterpolatedU(u * 16.0F));
            data[o + 5] = Float.floatToRawIntBits(sprite.getInterpolatedV(w * 16.0F));
            data[o + 6] = normal;
        }
        return new BakedQuad(data, -1, face, sprite, true, DefaultVertexFormats.ITEM);
    }

    private static final class Model implements IBakedModel {
        @Override
        public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
            List<BakedQuad>[][] all = quads;
            if (all == null || state == null || !(state.getBlock() instanceof BlockBed)) return Collections.emptyList();
            int dir = state.getValue(BlockHorizontal.FACING).getHorizontalIndex();
            int head = state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD ? 1 : 0;
            return all[dir * 2 + head][side == null ? 6 : side.ordinal()];
        }

        @Override public boolean isAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/planks_oak");
        }

        @Override public ItemCameraTransforms getItemCameraTransforms() { return ItemCameraTransforms.DEFAULT; }
        @Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }
    }
}
