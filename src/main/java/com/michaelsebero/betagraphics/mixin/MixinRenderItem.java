package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.item.ItemStack;
import com.michaelsebero.betagraphics.client.BetaItemHelper;

/**
 * Beta 1.7.3's durability bar track. Between the black background and the coloured
 * bar, Beta drew a 12px line in a dim version of the bar colour:
 * red = (255 - green) / 4, green = 63 (RenderItem.renderItemOverlayIntoGUI).
 * 1.12.2 dropped that line, so the empty part of the bar is plain black.
 */
@Mixin(RenderItem.class)
public abstract class MixinRenderItem {

    @Shadow
    private void draw(BufferBuilder renderer, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        throw new AssertionError();
    }

    @Redirect(method = "renderItemOverlayIntoGUI", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/renderer/RenderItem;draw(Lnet/minecraft/client/renderer/BufferBuilder;IIIIIIII)V"))
    private void beta$durabilityTrack(RenderItem renderItem, BufferBuilder buffer, int x, int y, int width, int height,
                                      int red, int green, int blue, int alpha) {
        if (BetaGraphicsConfig.gui.betaDurabilityBar) {
            this.draw(buffer, x, y, 12, 1, red / 4, 63, 0, 255);
        }
        this.draw(buffer, x, y, width, height, red, green, blue, alpha);
    }

    /**
     * Beta's block icons (RenderItem.drawItemIntoGui) were turned 90 degrees from
     * 1.12.2's; see BetaItemHelper.betaGuiBlockTurn.
     */
    @Inject(method = "renderItemModelIntoGUI", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderItem;renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/IBakedModel;)V"))
    private void beta$blockIconAngle(ItemStack stack, int x, int y, IBakedModel model, CallbackInfo ci) {
        if (!BetaGraphicsConfig.gui.betaBlockIcons) return;
        float turn = BetaItemHelper.betaGuiBlockTurn(stack, model);
        if (turn != 0.0F) net.minecraft.client.renderer.GlStateManager.rotate(turn, 0.0F, 1.0F, 0.0F);
    }
}
