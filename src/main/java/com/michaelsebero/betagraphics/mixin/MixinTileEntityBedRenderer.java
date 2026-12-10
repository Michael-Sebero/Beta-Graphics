package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaBed;
import net.minecraft.client.renderer.tileentity.TileEntityBedRenderer;
import net.minecraft.tileentity.TileEntityBed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Placed beds are chunk-rendered Beta beds (BetaBed); skip the 1.12 bed model for them. */
@Mixin(TileEntityBedRenderer.class)
public abstract class MixinTileEntityBedRenderer {

    @Inject(method = "render(Lnet/minecraft/tileentity/TileEntityBed;DDDFIF)V", at = @At("HEAD"), cancellable = true)
    private void beta$skip(TileEntityBed te, double x, double y, double z, float partialTicks, int destroyStage,
                           float alpha, CallbackInfo ci) {
        if (te.hasWorld() && BetaBed.isActive()) ci.cancel();
    }
}
