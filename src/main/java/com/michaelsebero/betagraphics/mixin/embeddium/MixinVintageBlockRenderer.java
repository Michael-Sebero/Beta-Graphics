package com.michaelsebero.betagraphics.mixin.embeddium;

import com.michaelsebero.betagraphics.client.BetaBlockShapes;
import com.michaelsebero.betagraphics.client.BetaSmoothLighting;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import org.embeddedt.embeddium.api.util.NormI8;
import org.embeddedt.embeddium.impl.model.light.LightPipeline;
import org.embeddedt.embeddium.impl.model.light.data.QuadLightData;
import org.embeddedt.embeddium.impl.model.quad.BakedQuadView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.taumc.celeritas.impl.render.terrain.compile.light.VintageDiffuseProvider;
import org.taumc.celeritas.impl.render.terrain.compile.pipeline.VintageBlockRenderer;
import org.taumc.celeritas.impl.world.cloned.CeleritasBlockAccess;

import java.util.Arrays;

/**
 * Beta 1.7.3 lighting in Embeddium Legacy's chunk mesher, which renders block models
 * itself instead of going through Forge's light pipeline (where MixinVertexLighterSmoothAo
 * applies Beta lighting without Embeddium Legacy).
 *
 * Each quad's light comes from getVertexLight. For smooth-lit models it is replaced with
 * Beta's corner averages (BetaSmoothLighting) times Embeddium's own face shading, with a
 * full-bright lightmap coordinate, exactly as in the Forge path. Light-emitting cubes are
 * smooth-lit too, as in Beta, and lit torches drawn at full brightness.
 */
@Mixin(value = VintageBlockRenderer.class, remap = false)
public abstract class MixinVintageBlockRenderer {

    @Unique private static final int FULL_BRIGHT = 15 << 20 | 15 << 4;

    @Shadow private IBlockState currentState;
    @Shadow private CeleritasBlockAccess currentBlockAccess;

    @Unique private boolean beta$smooth;
    @Unique private boolean beta$torch;
    @Unique private final float[][] beta$corners = new float[6][4];
    @Unique private final boolean[] beta$cornersValid = new boolean[6];
    @Unique private final BetaSmoothLighting.Neighborhood beta$neighborhood = new BetaSmoothLighting.Neighborhood();

    @Inject(method = "renderModel", at = @At("HEAD"))
    private void beta$beginBlock(IBakedModel model, IBlockState state, BlockPos pos, CeleritasBlockAccess access,
                                 BlockRenderLayer layer, CallbackInfoReturnable<Boolean> cir) {
        this.beta$smooth = BetaSmoothLighting.isActive() && Minecraft.isAmbientOcclusionEnabled()
            && (model.isAmbientOcclusion(state) || BetaSmoothLighting.isSplitLit(state));
        this.beta$torch = !this.beta$smooth && state.getBlock() instanceof BlockTorch
            && BetaBlockShapes.isActive() && state.getLightValue(access, pos) > 0;
        Arrays.fill(this.beta$cornersValid, false);
        if (this.beta$smooth) this.beta$neighborhood.reset(access, pos, state.getLightValue(access, pos));
    }

    @Inject(method = "getVertexLight", at = @At("RETURN"))
    private void beta$light(LightPipeline lighter, BlockPos pos, EnumFacing cullFace, BakedQuadView quad,
                            CallbackInfoReturnable<QuadLightData> cir) {
        QuadLightData light = cir.getReturnValue();
        if (this.beta$torch) {
            Arrays.fill(light.lm, FULL_BRIGHT);
            return;
        }
        if (!this.beta$smooth || this.currentBlockAccess == null) return;

        Object sprite = quad.celeritas$getSprite();
        if (sprite instanceof net.minecraft.client.renderer.texture.TextureAtlasSprite
            && BetaSmoothLighting.isFlatPart(this.currentState, (net.minecraft.client.renderer.texture.TextureAtlasSprite) sprite)) {
            float flat = BetaSmoothLighting.flatPartBrightness(this.currentBlockAccess, pos, this.currentState);
            Arrays.fill(light.br, flat); // unshaded, as Beta drew the torches and handle
            Arrays.fill(light.lm, FULL_BRIGHT);
            return;
        }

        int normal = quad.getComputedFaceNormal();
        float nx = NormI8.unpackX(normal), ny = NormI8.unpackY(normal), nz = NormI8.unpackZ(normal);
        EnumFacing face = EnumFacing.getFacingFromVector(nx, ny, nz);
        float[] corners = this.beta$corners[face.ordinal()];
        if (!this.beta$cornersValid[face.ordinal()]) {
            BetaSmoothLighting.faceCorners(this.beta$neighborhood, face, corners);
            this.beta$cornersValid[face.ordinal()] = true;
        }

        int u = BetaSmoothLighting.axisU(face), v = BetaSmoothLighting.axisV(face);
        float uMin = Float.POSITIVE_INFINITY, uMax = Float.NEGATIVE_INFINITY;
        float vMin = Float.POSITIVE_INFINITY, vMax = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            float pu = beta$coord(quad, i, u), pv = beta$coord(quad, i, v);
            uMin = Math.min(uMin, pu); uMax = Math.max(uMax, pu);
            vMin = Math.min(vMin, pv); vMax = Math.max(vMax, pv);
        }
        float shade = VintageDiffuseProvider.INSTANCE.getDiffuse(nx, ny, nz, quad.hasShade());
        for (int i = 0; i < 4; i++) {
            float tu = BetaSmoothLighting.fraction(beta$coord(quad, i, u), uMin, uMax);
            float tv = BetaSmoothLighting.fraction(beta$coord(quad, i, v), vMin, vMax);
            light.br[i] = BetaSmoothLighting.bilinear(corners, tu, tv) * shade;
            light.lm[i] = FULL_BRIGHT;
        }
    }

    @Unique
    private static float beta$coord(BakedQuadView quad, int vertex, int axis) {
        return axis == 0 ? quad.getX(vertex) : axis == 1 ? quad.getY(vertex) : quad.getZ(vertex);
    }
}
