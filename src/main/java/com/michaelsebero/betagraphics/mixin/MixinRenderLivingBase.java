package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Beta 1.7.3's hurt/death flash strength. Beta redrew the model in red over itself at
 * 40% (RenderLiving: glColor4f(brightness, 0, 0, 0.4F)); 1.12.2 blends 30% red in the
 * texture combiner (RenderLivingBase.setBrightness). Both are then lit by the light at
 * the mob, so only the strength differs.
 */
@Mixin(RenderLivingBase.class)
public abstract class MixinRenderLivingBase {

    @ModifyConstant(method = "setBrightness", constant = @Constant(floatValue = 0.3F))
    private float beta$hurtFlashStrength(float vanilla) {
        return BetaGraphicsConfig.entities.betaHurtFlash ? 0.4F : vanilla;
    }
}
