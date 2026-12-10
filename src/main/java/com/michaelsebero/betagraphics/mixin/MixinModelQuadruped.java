package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaCowModel;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the Beta cow re-aim its horns once the head angles are set (ModelCow doesn't override this). */
@Mixin(ModelQuadruped.class)
public abstract class MixinModelQuadruped {

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void beta$cowHorns(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                               float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        if (this instanceof BetaCowModel) ((BetaCowModel) this).beta$updateHorns();
    }
}
