package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaLoadingScreen;
import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beta's single-player loading screen text and progress bar; see {@link BetaLoadingScreen}. */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft {

    @Shadow private IntegratedServer integratedServer;

    @Inject(method = "launchIntegratedServer", at = @At("HEAD"))
    private void beta$rememberNewWorld(String folderName, String worldName, WorldSettings settings, CallbackInfo ci) {
        BetaLoadingScreen.newWorld = settings != null;
    }

    @Redirect(method = "launchIntegratedServer", at = @At(value = "INVOKE",
              target = "Lnet/minecraft/client/LoadingScreenRenderer;displaySavingString(Ljava/lang/String;)V"))
    private void beta$title(LoadingScreenRenderer screen, String title) {
        screen.displaySavingString(BetaLoadingScreen.isActive() ? BetaLoadingScreen.title() : title);
    }

    @Redirect(method = "launchIntegratedServer", at = @At(value = "INVOKE",
              target = "Lnet/minecraft/client/LoadingScreenRenderer;displayLoadingString(Ljava/lang/String;)V"))
    private void beta$progress(LoadingScreenRenderer screen, String message) {
        if (!BetaLoadingScreen.isActive()) {
            screen.displayLoadingString(message);
            return;
        }
        if (message.equals(I18n.format("menu.generatingTerrain"))) {
            // displayLoadingString redraws the screen without the bar; doing that on every
            // 200 ms poll and then drawing the bar made it flicker. Change the text only,
            // and let setLoadingProgress draw the single frame, with the bar.
            AccessorLoadingScreenRenderer access = (AccessorLoadingScreenRenderer) screen;
            access.beta$setMessage(BetaLoadingScreen.buildingTerrain());
            int percent = this.integratedServer != null ? this.integratedServer.percentDone : 0;
            screen.setLoadingProgress(Math.max(0, Math.min(100, percent)));
        } else {
            // Beta showed only the title until terrain building began.
            screen.displayLoadingString("");
        }
    }

    /**
     * Quitting a single-player world: Beta's World.saveWorld showed "Saving level" over
     * "Saving chunks" while it saved; 1.12.2 shows Forge's "Shutting down internal server".
     */
    @Redirect(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
              at = @At(value = "INVOKE", ordinal = 0,
                       target = "Lnet/minecraft/client/LoadingScreenRenderer;displayLoadingString(Ljava/lang/String;)V"))
    private void beta$savingLevel(LoadingScreenRenderer screen, String message) {
        if (!BetaLoadingScreen.isActive()) {
            screen.displayLoadingString(message);
            return;
        }
        screen.displaySavingString(com.michaelsebero.betagraphics.client.BetaText.get("savingLevel", "Saving level"));
        screen.displayLoadingString(com.michaelsebero.betagraphics.client.BetaText.get("savingChunks", "Saving chunks"));
    }
}
