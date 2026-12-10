package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.EnumDyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's EntitySheep.fleeceColorTable for the wool layer. 1.12.2 derives the tint from
 * the dye colours at 75% and greys white wool to 0.9; Beta's white fleece was pure white and
 * every colour had its own hand-picked value. Same order as EnumDyeColor's metadata.
 */
@Mixin(EntitySheep.class)
public abstract class MixinEntitySheep {

    @Unique
    private static final float[][] BETA_FLEECE = {
        {1.0F, 1.0F, 1.0F}, {0.95F, 0.7F, 0.2F}, {0.9F, 0.5F, 0.85F}, {0.6F, 0.7F, 0.95F},
        {0.9F, 0.9F, 0.2F}, {0.5F, 0.8F, 0.1F}, {0.95F, 0.7F, 0.8F}, {0.3F, 0.3F, 0.3F},
        {0.6F, 0.6F, 0.6F}, {0.3F, 0.6F, 0.7F}, {0.7F, 0.4F, 0.9F}, {0.2F, 0.4F, 0.8F},
        {0.5F, 0.4F, 0.3F}, {0.4F, 0.5F, 0.2F}, {0.8F, 0.3F, 0.3F}, {0.1F, 0.1F, 0.1F}};

    @Inject(method = "getDyeRgb", at = @At("HEAD"), cancellable = true)
    private static void beta$fleece(EnumDyeColor color, CallbackInfoReturnable<float[]> cir) {
        if (BetaGraphicsConfig.entities.betaMobModels && color != null) {
            float[] c = BETA_FLEECE[color.getMetadata() & 15];
            cir.setReturnValue(new float[]{c[0], c[1], c[2]});
        }
    }
}
