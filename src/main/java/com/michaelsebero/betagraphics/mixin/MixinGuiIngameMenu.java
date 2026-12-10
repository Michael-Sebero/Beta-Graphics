package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaText;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Beta 1.7.3's GuiIngameMenu title, "Game menu". The buttons keep 1.12.2's layout (by choice).
 */
@Mixin(GuiIngameMenu.class)
public abstract class MixinGuiIngameMenu extends GuiScreen {

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
              target = "Lnet/minecraft/client/resources/I18n;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String beta$title(String key, Object[] args) {
        if (BetaGraphicsConfig.gui.betaMenus && "menu.game".equals(key)) return BetaText.get("gameMenu", "Game menu");
        return I18n.format(key, args);
    }
}
