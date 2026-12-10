package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Beta had no attack cooldown, so no attack indicator under the crosshair or beside the hotbar. */
@Mixin(GuiIngame.class)
public abstract class MixinGuiIngame {

    @Redirect(method = {"renderAttackIndicator", "renderHotbar"},
              at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;attackIndicator:I"))
    private int beta$noAttackIndicator(GameSettings settings) {
        return BetaGraphicsConfig.gui.betaHideAttackIndicator ? 0 : settings.attackIndicator;
    }
}
