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

        BetaSkyRenderer.render(this.mc, this.world, this.renderEngine, partialTicks, pass, this.vboEnabled,
            this.skyVBO, this.sky2VBO, this.starVBO, this.glSkyList, this.glSkyList2, this.starGLCallList);
        ci.cancel();
    }
}
