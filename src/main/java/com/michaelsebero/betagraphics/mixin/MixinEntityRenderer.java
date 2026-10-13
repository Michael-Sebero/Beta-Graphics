package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaFogHelper;
import com.michaelsebero.betagraphics.client.BetaLightmapHelper;
import com.michaelsebero.betagraphics.client.BetaWeatherRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Beta 1.7.3's EntityRenderer lighting, fog and weather.
 *
 *  updateLightmap   Beta's lightmap (see BetaLightmapHelper). Only rebuilt
 *                   when vanilla flags it (once per tick), not every frame.
 *  updateRenderer   The cave fog darkening (fogColor1) eases toward Beta's
 *                   target, weighted by Beta's render distance instead of
 *                   1.12.2's renderDistanceChunks / 32.
 *  updateFogColor   Beta's sky-to-fog blend weight; no sunrise tint and no
 *                   void fog, neither of which existed in Beta.
 *  setupFog         Beta's fog distances: linear from 25% of the far plane,
 *                   the sky pass ending at 80%, the Nether hazed from the
 *                   camera.
 *  renderRainSnow   Beta's crossed rain/snow sheets (BetaWeatherRenderer).
 *
 * Everything else in those methods is left as vanilla code: water and lava
 * fog (whose colours and densities already match Beta's without
 * respiration), blindness, night vision, boss fog and all Forge fog hooks.
 * Every hook is a narrow injection rather than an @Overwrite, and none is
 * required, so other mods and coremods that patch the same methods keep
 * working and a missing target can never stop the game from loading.
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {

    @Shadow @Final private Minecraft mc;
    @Shadow @Final private Random random;
    @Shadow @Final private DynamicTexture lightmapTexture;
    @Shadow @Final private int[] lightmapColors;
    @Shadow private boolean lightmapUpdateNeeded;
    @Shadow private int rendererUpdateCount;
    @Shadow private float farPlaneDistance;
    @Shadow private float fogColor1;

    @Shadow public abstract void disableLightmap();

    @Shadow
    private float getNightVisionBrightness(EntityLivingBase entity, float partialTicks) {
        throw new AssertionError();
    }

    /** fogColor1 as it was before vanilla's updateRenderer stepped it. */
    @Unique private float beta$fogColor1BeforeTick;

    // ── Lightmap ──────────────────────────────────────────────────────────────

    @Inject(method = "updateLightmap", at = @At("HEAD"), cancellable = true)
    private void beta$updateLightmap(float partialTicks, CallbackInfo ci) {
        World world = this.mc.world;
        // The End didn't exist in Beta; keep vanilla's special-cased lighting there.
        if (world == null || world.provider.getDimensionType() == DimensionType.THE_END) return;

        ci.cancel();
        if (!this.lightmapUpdateNeeded) return;

        this.mc.mcProfiler.startSection("lightTex");
        float nightVision = 0.0F;
        if (this.mc.player != null && this.mc.player.isPotionActive(MobEffects.NIGHT_VISION)) {
            nightVision = this.getNightVisionBrightness(this.mc.player, partialTicks);
        }
        BetaLightmapHelper.fillLightmap(world, this.lightmapColors, nightVision);
        this.lightmapTexture.updateDynamicTexture();
        this.lightmapUpdateNeeded = false;
        this.mc.mcProfiler.endSection();
    }

    // ── Cave fog darkening ────────────────────────────────────────────────────

    @Inject(method = "updateRenderer", at = @At("HEAD"))
    private void beta$rememberFogDarkening(CallbackInfo ci) {
        this.beta$fogColor1BeforeTick = this.fogColor1;
    }

    /** Beta: fogColor1 += (target - fogColor1) * 0.1F, with Beta's target. */
    @Inject(method = "updateRenderer", at = @At("RETURN"))
    private void beta$updateFogDarkening(CallbackInfo ci) {
        Entity viewer = this.mc.getRenderViewEntity();
        if (this.mc.world == null || viewer == null) return;

        float brightness = this.mc.world.getLightBrightness(new BlockPos(viewer.getPositionEyes(1.0F)));
        float target = BetaFogHelper.ambientTarget(brightness,
            BetaFogHelper.betaRenderDistance(this.mc.gameSettings.renderDistanceChunks));
        this.fogColor1 = this.beta$fogColor1BeforeTick + (target - this.beta$fogColor1BeforeTick) * 0.1F;
    }

    // ── Fog colour ────────────────────────────────────────────────────────────

    /**
     * Vanilla computes the sky blend weight as 1 - pow(0.25 + 0.75 * chunks / 32, 0.25);
     * returning (1 - beta) from the pow call makes it Beta's weight.
     */
    @Redirect(method = "updateFogColor", at = @At(value = "INVOKE", target = "Ljava/lang/Math;pow(DD)D", remap = false))
    private double beta$skyBlendWeight(double base, double exponent) {
        return 1.0D - BetaFogHelper.skyBlendFactor(
            BetaFogHelper.betaRenderDistance(this.mc.gameSettings.renderDistanceChunks));
    }

    /** Beta's fog colour never took on the sunrise glow when looking toward the sun. */
    @Redirect(method = "updateFogColor", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/WorldProvider;calcSunriseSunsetColors(FF)[F"))
    private float[] beta$noSunriseFog(WorldProvider provider, float celestialAngle, float partialTicks) {
        return null;
    }

    /**
     * Beta had no void fog (added in Beta 1.8), which in 1.12.2 darkens the fog
     * below y = 32. Vanilla multiplies the camera height by this factor and
     * only darkens while the product is below 1; blindness still zeroes it.
     */
    @Redirect(method = "updateFogColor", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/WorldProvider;getVoidFogYFactor()D"))
    private double beta$noVoidFog(WorldProvider provider) {
        return 1.0E9D;
    }

    // ── Fog distance ──────────────────────────────────────────────────────────

    /**
     * Runs in the normal (not water/lava/blindness/cloud) branch of setupFog,
     * after vanilla has set its distances and before Forge's RenderFogEvent,
     * so mods listening to that event still get the final say.
     */
    @Inject(method = "setupFog", at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraftforge/client/ForgeHooksClient;onFogRender(Lnet/minecraft/client/renderer/EntityRenderer;Lnet/minecraft/entity/Entity;Lnet/minecraft/block/state/IBlockState;FIF)V"))
    private void beta$fogDistance(int startCoords, float partialTicks, CallbackInfo ci) {
        // Keep the wither/dragon fight fog, which is gameplay rather than looks.
        if (this.mc.ingameGUI.getBossOverlay().shouldCreateFog()) return;

        float far = this.farPlaneDistance;
        Entity entity = this.mc.getRenderViewEntity();
        if (startCoords == -1) {
            GlStateManager.setFogStart(0.0F);
            GlStateManager.setFogEnd(far * BetaFogHelper.SKY_FOG_END_FACTOR);
        } else if (entity != null && this.mc.world.provider.doesXZShowFog((int) entity.posX, (int) entity.posZ)) {
            // Beta's Nether fog started at the camera and ran to the far plane.
            GlStateManager.setFogStart(0.0F);
            GlStateManager.setFogEnd(far);
        } else {
            GlStateManager.setFogStart(far * BetaFogHelper.FOG_START_FACTOR);
            GlStateManager.setFogEnd(far);
        }
    }

    // ── Weather ───────────────────────────────────────────────────────────────

    @Inject(method = "renderRainSnow", at = @At("HEAD"), cancellable = true)
    private void beta$renderRainSnow(float partialTicks, CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaWeather || this.mc.world.provider.getWeatherRenderer() != null) return;

        ci.cancel();
        // Beta baked brightness into the vertex colour; the lightmap would apply it twice.
        this.disableLightmap();
        BetaWeatherRenderer.render(this.mc, this.random, this.rendererUpdateCount, partialTicks);
    }

    // ── Clouds ────────────────────────────────────────────────────────────────

    /**
     * renderWorldPass draws clouds before terrain when the camera is below
     * y = 128 and after translucent blocks when above, hard-coding 1.12.2's
     * cloud height. Use the actual (Beta, 108) height so clouds blend
     * correctly when seen from just above them.
     */
    @ModifyConstant(method = "renderWorldPass", constant = @Constant(doubleValue = 128.0D))
    private double beta$cloudLayerHeight(double vanillaCloudHeight) {
        return this.mc.world != null ? this.mc.world.provider.getCloudHeight() : vanillaCloudHeight;
    }
}
