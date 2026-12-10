package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * - Labels the Brightness slider "Beta" while it has no effect (lighting.vanillaBrightnessSlider off).
 * - Clouds (RenderGlobal.renderClouds in Beta): fancy exactly when graphics are Fancy, and
 *   drawn at every render distance; 1.12.2 hides them below 4 chunks and lets the Clouds
 *   option pick the style. OFF is still honoured.
 */
@Mixin(GameSettings.class)
public abstract class MixinGameSettings {

    @Shadow public int clouds;
    @Shadow public boolean fancyGraphics;

    @Inject(method = "shouldRenderClouds", at = @At("HEAD"), cancellable = true)
    private void beta$clouds(CallbackInfoReturnable<Integer> cir) {
        if (BetaGraphicsConfig.sky.betaClouds) {
            cir.setReturnValue(this.clouds == 0 ? 0 : this.fancyGraphics ? 2 : 1);
        }
    }

    @Inject(method = "getKeyBinding", at = @At("HEAD"), cancellable = true)
    private void beta$brightnessLabel(GameSettings.Options option, CallbackInfoReturnable<String> cir) {
        if (option == GameSettings.Options.GAMMA && !BetaGraphicsConfig.lighting.vanillaBrightnessSlider) {
            cir.setReturnValue(I18n.format("options.gamma") + ": Beta");
        }
    }
}
