package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.BlockFluidRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Beta's renderBlockFluids drew every water side with the flowing texture. 1.12.2
 * switches to water_overlay where the side touches glass or another solid face.
 * The rest of the fluid mesh (heights, flow-angle texture window, per-face
 * brightness, both-sided faces) already matches Beta.
 */
@Mixin(BlockFluidRenderer.class)
public abstract class MixinBlockFluidRenderer {

    @Shadow @Final private TextureAtlasSprite[] atlasSpritesWater;

    @Redirect(method = "renderFluid", at = @At(value = "FIELD", ordinal = 0,
              target = "Lnet/minecraft/client/renderer/BlockFluidRenderer;atlasSpriteWaterOverlay:Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite beta$noWaterOverlay(BlockFluidRenderer self) {
        return BetaGraphicsConfig.world.betaWaterRendering ? this.atlasSpritesWater[1] : beta$overlay();
    }

    @Shadow private TextureAtlasSprite atlasSpriteWaterOverlay;

    @org.spongepowered.asm.mixin.Unique
    private TextureAtlasSprite beta$overlay() {
        return this.atlasSpriteWaterOverlay;
    }
}
