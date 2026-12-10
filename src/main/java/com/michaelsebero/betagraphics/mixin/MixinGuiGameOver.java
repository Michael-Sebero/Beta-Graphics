package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaText;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's GuiGameOver text: "Game over!" with no cause-of-death line (1.12.2: "You
 * died!" over the death message), and the score as Beta printed it, "Score: &e<n>" in
 * white: Beta wrote the colour code with '&' instead of the section sign, so it showed as
 * text. The buttons keep 1.12.2's layout (by choice); hardcore wording is left as 1.12.2's.
 */
@Mixin(GuiGameOver.class)
public abstract class MixinGuiGameOver extends GuiScreen {

    @Shadow private ITextComponent causeOfDeath;

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
              target = "Lnet/minecraft/client/resources/I18n;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String beta$text(String key, Object[] args) {
        if (BetaGraphicsConfig.gui.betaMenus && "deathScreen.title".equals(key)) return BetaText.get("gameOver", "Game over!");
        return I18n.format(key, args);
    }

    /** Beta showed no death message: hide it while drawing (the field stays for clicks/hover). */
    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void beta$hideCause(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (BetaGraphicsConfig.gui.betaMenus && this.causeOfDeath != null) {
            this.beta$cause = this.causeOfDeath;
            this.causeOfDeath = null;
        }
    }

    @Inject(method = "drawScreen", at = @At("RETURN"))
    private void beta$restoreCause(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (this.beta$cause != null) {
            this.causeOfDeath = this.beta$cause;
            this.beta$cause = null;
        }
    }

    @org.spongepowered.asm.mixin.Unique private ITextComponent beta$cause;

    /** The score line (third drawCenteredString in drawScreen): Beta's literal "&e". */
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "drawScreen", index = 1, at = @At(value = "INVOKE", ordinal = 2,
        target = "Lnet/minecraft/client/gui/GuiGameOver;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V"))
    private String beta$score(String text) {
        if (!BetaGraphicsConfig.gui.betaMenus) return text;
        return text.replace(net.minecraft.util.text.TextFormatting.YELLOW.toString(), "&e");
    }
}
