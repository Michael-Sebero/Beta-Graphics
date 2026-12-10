package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaLoadingScreen;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta's GuiDownloadTerrain ("Downloading terrain") in multiplayer. In single player
 * Beta followed "Building terrain" with "Simulating world for a bit" (no bar) and then
 * entered the world, so the wait for the first chunks shows that instead of 1.12.2's
 * "Loading terrain".
 */
@Mixin(GuiDownloadTerrain.class)
public abstract class MixinGuiDownloadTerrain extends GuiScreen {

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void beta$drawScreen(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (!BetaLoadingScreen.isActive()) return;
        ci.cancel();
        this.drawBackground(0);
        if (this.mc.isIntegratedServerRunning()) {
            // LoadingScreenRenderer's layout.
            this.drawCenteredString(this.fontRenderer, BetaLoadingScreen.title(), this.width / 2, this.height / 2 - 4 - 16, 0xFFFFFF);
            this.drawCenteredString(this.fontRenderer, BetaLoadingScreen.simulating(), this.width / 2, this.height / 2 - 4 + 8, 0xFFFFFF);
        } else {
            this.drawCenteredString(this.fontRenderer, BetaLoadingScreen.downloadingTerrain(), this.width / 2, this.height / 2 - 50, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
