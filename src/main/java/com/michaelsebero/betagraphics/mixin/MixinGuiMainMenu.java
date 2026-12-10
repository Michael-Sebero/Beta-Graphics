package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.client.gui.GuiButton;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's title screen background.
 *
 * Beta's GuiMainMenu.drawScreen began with drawDefaultBackground(), which with no
 * world loaded tiles the darkened dirt texture. 1.12.2 draws the rotating panorama
 * and lays two gradients over it, then adds the "Java Edition" badge under the logo,
 * none of which Beta had. Logo, splash text and Forge's branding lines are left as
 * they are.
 *
 * Buttons: Beta had Singleplayer, Multiplayer, a full-width "Mods and Texture Packs"
 * row, then Options and Quit. 1.12.2 splits the third row between Realms and Forge's
 * Mods and adds a language button beside Options. Realms is removed and Mods gets the
 * whole row; the language button stays (1.12.2's layout is otherwise kept, by choice).
 */
@Mixin(GuiMainMenu.class)
public abstract class MixinGuiMainMenu extends GuiScreen {

    @Shadow
    private void renderSkybox(int mouseX, int mouseY, float partialTicks) {
        throw new AssertionError();
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiMainMenu;renderSkybox(IIF)V"))
    private void beta$dirtBackground(GuiMainMenu menu, int mouseX, int mouseY, float partialTicks) {
        if (BetaGraphicsConfig.gui.betaTitleScreen) {
            this.drawBackground(0);
        } else {
            this.renderSkybox(mouseX, mouseY, partialTicks);
        }
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiMainMenu;drawGradientRect(IIIIII)V"))
    private void beta$noPanoramaGradient(GuiMainMenu menu, int left, int top, int right, int bottom,
                                         int startColor, int endColor) {
        if (!BetaGraphicsConfig.gui.betaTitleScreen) {
            this.drawGradientRect(left, top, right, bottom, startColor, endColor);
        }
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiMainMenu;drawModalRectWithCustomSizedTexture(IIFFIIFF)V"))
    private void beta$noEditionBadge(int x, int y, float u, float v, int width, int height,
                                     float textureWidth, float textureHeight) {
        if (!BetaGraphicsConfig.gui.betaTitleScreen) {
            Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, textureWidth, textureHeight);
        }
    }

    @Inject(method = "initGui", at = @At("RETURN"))
    private void beta$betaButtons(CallbackInfo ci) {
        if (!BetaGraphicsConfig.gui.betaTitleScreen) return;
        this.buttonList.removeIf(b -> b.id == 14); // Realms (the language button stays, by choice)
        for (GuiButton button : this.buttonList) {
            if (button.id == 6) { // Forge's Mods button
                button.x = this.width / 2 - 100;
                button.width = 200;
            }
        }
    }
}
