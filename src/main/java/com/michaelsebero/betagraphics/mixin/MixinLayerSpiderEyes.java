package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderSpider;
import net.minecraft.client.renderer.entity.layers.LayerSpiderEyes;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's RenderSpider.setSpiderEyeBrightness: the eyes are an ordinary
 * alpha-blended pass at alpha (1 - brightness) * 0.5, so they're invisible in
 * full daylight and grow to half strength in the dark. 1.12.2 always adds them
 * full-bright on top.
 */
@Mixin(LayerSpiderEyes.class)
public abstract class MixinLayerSpiderEyes {

    @Shadow @Final private static ResourceLocation SPIDER_EYES;
    @Shadow @Final private RenderSpider<?> spiderRenderer;

    @Inject(method = "doRenderLayer(Lnet/minecraft/entity/monster/EntitySpider;FFFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void beta$spiderEyes(EntitySpider spider, float limbSwing, float limbSwingAmount, float partialTicks,
                                 float ageInTicks, float netHeadYaw, float headPitch, float scale, CallbackInfo ci) {
        if (!BetaGraphicsConfig.lighting.betaEntityLighting) return;
        ci.cancel();

        float alpha = (1.0F - spider.getBrightness()) * 0.5F;
        if (alpha <= 0.0F) return;

        this.spiderRenderer.bindTexture(SPIDER_EYES);
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        // Beta set the colour to plain white here, so the eyes ignore the spider's own brightness.
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        this.spiderRenderer.getMainModel().render(spider, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);

        int light = spider.getBrightnessForRender();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
    }
}
