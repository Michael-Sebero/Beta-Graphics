package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's durability bar colour (RenderItem.renderItemOverlayIntoGUI):
 * green = round(255 * (1 - damage)), red = 255 - green, no blue. At half damage
 * that is a dark olive (128, 127, 0) where 1.12.2's HSV sweep gives bright yellow.
 * Items that override getRGBDurabilityForDisplay keep their own colour.
 */
@Mixin(Item.class)
public abstract class MixinItem {

    @Shadow(remap = false)
    public abstract double getDurabilityForDisplay(ItemStack stack);

    @Inject(method = "getRGBDurabilityForDisplay", at = @At("HEAD"), cancellable = true, remap = false)
    private void beta$durabilityColor(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!BetaGraphicsConfig.gui.betaDurabilityBar) return;
        int green = (int) Math.round(255.0D * (1.0D - this.getDurabilityForDisplay(stack)));
        green = Math.max(0, Math.min(255, green));
        cir.setReturnValue((255 - green) << 16 | green << 8);
    }
}
