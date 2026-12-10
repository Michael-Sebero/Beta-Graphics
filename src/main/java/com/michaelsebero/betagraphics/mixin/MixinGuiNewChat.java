package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.gui.GuiNewChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Beta 1.7.3's chat line background (GuiIngame): from the text's left edge to 320 pixels
 * right of it. 1.12.2 pads it by 2 pixels on the left and 4 on the right. Position, line
 * height, fade and line counts are otherwise the same in both.
 */
@Mixin(GuiNewChat.class)
public abstract class MixinGuiNewChat {

    @ModifyArg(method = "drawChat", index = 0, at = @At(value = "INVOKE", ordinal = 0,
               target = "Lnet/minecraft/client/gui/GuiNewChat;drawRect(IIIII)V"))
    private int beta$left(int left) {
        return BetaGraphicsConfig.gui.betaChat ? left + 2 : left;
    }

    @ModifyArg(method = "drawChat", index = 2, at = @At(value = "INVOKE", ordinal = 0,
               target = "Lnet/minecraft/client/gui/GuiNewChat;drawRect(IIIII)V"))
    private int beta$right(int right) {
        return BetaGraphicsConfig.gui.betaChat ? right - 4 : right;
    }
}
