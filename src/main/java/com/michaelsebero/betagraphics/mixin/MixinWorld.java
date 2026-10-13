package com.michaelsebero.betagraphics.mixin;

import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's star brightness.
 *
 * Beta's World.getStarBrightness used 1 - (cos(angle * 2PI) * 2 + 0.75);
 * 1.12.2 uses + 0.25, so modern stars appear well before dark. Peak
 * brightness (0.5 at midnight) is the same in both.
 *
 * getStarBrightnessBody is the default that WorldProvider.getStarBrightness
 * delegates to, so dimensions that supply their own star brightness keep it.
 *
 * Sky colour needs no override: 1.12.2's getSkyColorBody is Beta's
 * func_4079_a line for line (the same getSkyColorByTemp HSB formula, plain
 * brightness multiply, rain/thunder grey blend and lightning flash), apart
 * from Forge blending neighbouring biomes.
 */
@Mixin(World.class)
public abstract class MixinWorld {

    @Inject(method = "getStarBrightnessBody", at = @At("HEAD"), cancellable = true, remap = false)
    private void beta$starBrightness(float partialTicks, CallbackInfoReturnable<Float> cir) {
        float angle = ((World) (Object) this).getCelestialAngle(partialTicks);
        float f = 1.0F - (MathHelper.cos(angle * ((float) Math.PI * 2.0F)) * 2.0F + 0.75F);
        f = MathHelper.clamp(f, 0.0F, 1.0F);
        cir.setReturnValue(f * f * 0.5F);
    }
}
