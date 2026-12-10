package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaAchievementPopup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.gui.toasts.RecipeToast;
import net.minecraft.client.gui.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta's GuiAchievement instead of 1.12.2's sliding toasts.
 *
 * Advancements are drawn as Beta's popup (see {@link BetaAchievementPopup}): no
 * slide-in sound, three seconds, dropping down from the top-right corner. Recipe
 * and tutorial toasts had no Beta counterpart and are dismissed straight away.
 */
@Mixin(targets = "net.minecraft.client.gui.toasts.GuiToast$ToastInstance")
public abstract class MixinToastInstance {

    @Shadow @Final private IToast toast;
    @Shadow private long animationTime;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void beta$render(int screenWidth, int index, CallbackInfoReturnable<Boolean> cir) {
        if (!BetaGraphicsConfig.gui.betaAchievements) return;
        if (this.toast instanceof RecipeToast || this.toast instanceof TutorialToast) {
            cir.setReturnValue(true);
        } else if (this.toast instanceof AdvancementToast) {
            long now = Minecraft.getSystemTime();
            if (this.animationTime == -1L) this.animationTime = now;
            cir.setReturnValue(BetaAchievementPopup.draw((AdvancementToast) this.toast, screenWidth, index,
                now - this.animationTime));
        }
    }
}
