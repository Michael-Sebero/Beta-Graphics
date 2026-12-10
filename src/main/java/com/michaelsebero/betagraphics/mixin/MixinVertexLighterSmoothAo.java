package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaSmoothLighting;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.pipeline.VertexLighterFlat;
import net.minecraftforge.client.model.pipeline.VertexLighterSmoothAo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3 smooth lighting in Forge's block lighting pipeline (the default
 * renderer for every block model when smooth lighting is on).
 *
 * Beta baked brightness into vertex colours and had no lightmap, so the quad is
 * given a full-bright lightmap coordinate (our lightmap maps it to exactly 1.0)
 * and its colour is multiplied by Beta's corner brightness from
 * {@link BetaSmoothLighting}. Beta stretched the four corner values over the
 * face being drawn, also for smaller boxes (slabs, fences, stairs), so each
 * vertex is placed within its quad's own extent and the corners are blended
 * bilinearly; the quad's corners get exactly Beta's values.
 *
 * Forge's diffuse face shading (0.5 / 1.0 / 0.8 / 0.6) is applied afterwards by
 * VertexLighterFlat, matching Beta's per-face colour factors.
 */
@Mixin(value = VertexLighterSmoothAo.class, remap = false)
public abstract class MixinVertexLighterSmoothAo extends VertexLighterFlat {

    @Unique private boolean beta$active;
    /** Corner brightnesses per face, computed on first use for the current block. */
    @Unique private final float[][] beta$corners = new float[6][4];
    @Unique private final boolean[] beta$cornersValid = new boolean[6];
    @Unique private final BetaSmoothLighting.Neighborhood beta$neighborhood = new BetaSmoothLighting.Neighborhood();
    /** Extent of the current quad (shifted block-local coordinates). */
    @Unique private final float[] beta$min = new float[3];
    @Unique private final float[] beta$max = new float[3];
    /** This quad is a flat-lit part of a repeater or lever (see BetaSmoothLighting.isSplitLit). */
    @Unique private boolean beta$flatPart;
    @Unique private net.minecraft.client.renderer.texture.TextureAtlasSprite beta$sprite;

    /** Forge sends each quad's texture before its vertices. */
    @Override
    public void setTexture(net.minecraft.client.renderer.texture.TextureAtlasSprite texture) {
        this.beta$sprite = texture;
        super.setTexture(texture);
    }

    private MixinVertexLighterSmoothAo(BlockColors colors) {
        super(colors);
    }

    /** Called once per block before its quads. */
    @Inject(method = "updateBlockInfo", at = @At("HEAD"), cancellable = true)
    private void beta$updateBlockInfo(CallbackInfo ci) {
        this.beta$active = BetaSmoothLighting.isActive();
        if (!this.beta$active) return;
        java.util.Arrays.fill(this.beta$cornersValid, false);
        this.beta$neighborhood.reset(this.blockInfo.getWorld(), this.blockInfo.getBlockPos(),
            this.blockInfo.getState().getLightValue(this.blockInfo.getWorld(), this.blockInfo.getBlockPos()));
        // Forge's 3x3x3 light/AO matrix isn't used; only the random model offset is.
        this.blockInfo.updateShift();
        ci.cancel();
    }

    /** Records the quad's extent, then lets VertexLighterFlat light it as usual. */
    @Override
    protected void processQuad() {
        this.beta$flatPart = this.beta$active
            && BetaSmoothLighting.isFlatPart(this.blockInfo.getState(), this.beta$sprite);
        if (this.beta$flatPart) this.setApplyDiffuseLighting(false); // Beta drew these parts unshaded
        if (this.beta$active) {
            float[][] position = this.quadData[this.posIndex];
            float sx = this.blockInfo.getShx(), sy = this.blockInfo.getShy(), sz = this.blockInfo.getShz();
            for (int axis = 0; axis < 3; axis++) {
                float shift = axis == 0 ? sx : axis == 1 ? sy : sz;
                float lo = Float.POSITIVE_INFINITY, hi = Float.NEGATIVE_INFINITY;
                for (int v = 0; v < 4; v++) {
                    float p = position[v][axis] + shift;
                    if (p < lo) lo = p;
                    if (p > hi) hi = p;
                }
                this.beta$min[axis] = lo;
                this.beta$max[axis] = hi;
            }
        }
        super.processQuad();
    }

    @Inject(method = "updateLightmap", at = @At("HEAD"), cancellable = true)
    private void beta$updateLightmap(float[] normal, float[] lightmap, float x, float y, float z, CallbackInfo ci) {
        if (!this.beta$active) return;
        lightmap[0] = BetaSmoothLighting.FULL_BRIGHT;
        lightmap[1] = BetaSmoothLighting.FULL_BRIGHT;
        ci.cancel();
    }

    @Inject(method = "updateColor", at = @At("HEAD"), cancellable = true)
    private void beta$updateColor(float[] normal, float[] color, float x, float y, float z,
                                  float tint, int multiplier, CallbackInfo ci) {
        if (!this.beta$active) return;

        // VertexLighterFlat.updateColor: the block colour (grass, foliage, ...).
        if (tint != -1) {
            color[0] *= (float) (multiplier >> 0x10 & 0xFF) / 0xFF;
            color[1] *= (float) (multiplier >> 0x8 & 0xFF) / 0xFF;
            color[2] *= (float) (multiplier & 0xFF) / 0xFF;
        }

        if (this.beta$flatPart) {
            float flat = BetaSmoothLighting.flatPartBrightness(this.blockInfo.getWorld(), this.blockInfo.getBlockPos(),
                this.blockInfo.getState());
            color[0] *= flat;
            color[1] *= flat;
            color[2] *= flat;
            ci.cancel();
            return;
        }

        EnumFacing face = EnumFacing.getFacingFromVector(normal[0], normal[1], normal[2]);
        int f = face.ordinal();
        float[] corners = this.beta$corners[f];
        if (!this.beta$cornersValid[f]) {
            BetaSmoothLighting.faceCorners(this.beta$neighborhood, face, corners);
            this.beta$cornersValid[f] = true;
        }

        // Undo VertexLighterFlat's "- 0.5 + normal * 0.5" to get the vertex position back.
        float[] pos = {
            x + 0.5F - normal[0] * 0.5F,
            y + 0.5F - normal[1] * 0.5F,
            z + 0.5F - normal[2] * 0.5F};
        float tu = this.beta$fraction(pos, BetaSmoothLighting.axisU(face));
        float tv = this.beta$fraction(pos, BetaSmoothLighting.axisV(face));
        float b = (corners[0] * (1 - tu) + corners[1] * tu) * (1 - tv)
                + (corners[2] * (1 - tu) + corners[3] * tu) * tv;

        color[0] *= b;
        color[1] *= b;
        color[2] *= b;
        ci.cancel();
    }

    /** Where the vertex lies along one axis of its quad, 0 = minimum edge, 1 = maximum. */
    @Unique
    private float beta$fraction(float[] pos, int axis) {
        float lo = this.beta$min[axis], hi = this.beta$max[axis];
        if (hi - lo < 1.0E-4F) {
            // Quad has no extent along this axis (tilted model): fall back to the block cell.
            return Math.min(Math.max(pos[axis], 0.0F), 1.0F);
        }
        return Math.min(Math.max((pos[axis] - lo) / (hi - lo), 0.0F), 1.0F);
    }
}
