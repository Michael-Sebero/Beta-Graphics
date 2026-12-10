package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaSkyRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Unique;
import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockRenderLayer;

/**
 * Draws surface-world skies with Beta 1.7.3's renderSky (BetaSkyRenderer).
 * The End, dimensions with a Forge custom sky renderer, and non-surface
 * worlds keep their own sky.
 */
@Mixin(RenderGlobal.class)
public abstract class MixinRenderGlobal {

    @Shadow @Final private Minecraft mc;
    @Shadow @Final private TextureManager renderEngine;
    @Shadow private WorldClient world;
    @Shadow private int starGLCallList;
    @Shadow private int glSkyList;
    @Shadow private int glSkyList2;
    @Shadow private VertexBuffer starVBO;
    @Shadow private VertexBuffer skyVBO;
    @Shadow private VertexBuffer sky2VBO;
    @Shadow private boolean vboEnabled;

    @Inject(method = "renderSky(FI)V", at = @At("HEAD"), cancellable = true)
    private void beta$renderSky(float partialTicks, int pass, CallbackInfo ci) {
        WorldProvider provider = this.world.provider;
        if (provider.getSkyRenderer() != null
            || provider.getDimensionType() == DimensionType.THE_END
            || !provider.isSurfaceWorld()) {
            return;
        }
        // Embeddium Legacy's "Sky" option off: no sky at all.
        if (!com.michaelsebero.betagraphics.client.compat.EmbeddiumCompat.skyEnabled()) {
            ci.cancel();
            return;
        }
        // EntityRenderer.renderWorld: Beta drew the sky only on Far and Normal
        // (renderDistance < 2); on Short (4 chunks) the fog colour alone filled it.
        if (this.mc.gameSettings.renderDistanceChunks <= 4) {
            ci.cancel();
            return;
        }

        BetaSkyRenderer.render(this.mc, this.world, this.renderEngine, partialTicks, pass, this.vboEnabled,
            this.skyVBO, this.sky2VBO, this.starVBO, this.glSkyList, this.glSkyList2, this.starGLCallList);
        ci.cancel();
    }

    @Shadow
    public abstract int renderBlockLayer(BlockRenderLayer layer, double partialTicks, int pass, Entity entity);

    @Unique private boolean beta$inDepthPrepass;

    /**
     * EntityRenderer.renderWorld's water pass (sortAndRender(.., 1, ..)).
     *
     * Beta drew translucent blocks with depth writes on. With Fancy graphics it
     * drew them twice, first into the depth buffer only, so the colour pass kept
     * just the nearest translucent surface: no water seen through other water,
     * ice or glass panes of water. 1.12.2 draws them once with depth writes off
     * and blends every layer.
     */
    @Inject(method = "renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;DILnet/minecraft/entity/Entity;)I",
            at = @At("HEAD"))
    private void beta$translucentDepth(BlockRenderLayer layer, double partialTicks, int pass, Entity entity,
                                       CallbackInfoReturnable<Integer> cir) {
        if (layer != BlockRenderLayer.TRANSLUCENT || this.beta$inDepthPrepass
            || !BetaGraphicsConfig.world.betaWaterRendering) return;

        GlStateManager.depthMask(true);
        if (!this.mc.gameSettings.fancyGraphics) return;

        GlStateManager.colorMask(false, false, false, false);
        this.beta$inDepthPrepass = true;
        try {
            this.renderBlockLayer(layer, partialTicks, pass, entity);
        } finally {
            this.beta$inDepthPrepass = false;
            // EntityRenderer.renderWorld's colour mask for this pass.
            if (!EntityRenderer.anaglyphEnable) {
                GlStateManager.colorMask(true, true, true, false);
            } else if (pass == 0) {
                GlStateManager.colorMask(false, true, true, false);
            } else {
                GlStateManager.colorMask(true, false, false, false);
            }
            GlStateManager.depthMask(true);
        }
    }
}
