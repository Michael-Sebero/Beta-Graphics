package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.model.ModelPig;
import net.minecraft.client.model.ModelQuadruped;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's pig had no snout: its ModelPig was a bare ModelQuadruped(6).
 * 1.12.2 adds a 4x3x1 snout box at (-2, 0, -9) on the head, textured from a
 * region the Beta pig texture leaves plain pink. The box is removed before
 * the model is first rendered (and compiled into a display list), which
 * also covers the saddle layer's model.
 */
@Mixin(ModelPig.class)
public abstract class MixinModelPig extends ModelQuadruped {

    private MixinModelPig(int height, float scale) {
        super(height, scale);
    }

    @Inject(method = "<init>(F)V", at = @At("RETURN"))
    private void beta$removeSnout(float scale, CallbackInfo ci) {
        if (BetaGraphicsConfig.entities.betaPigModel) {
            this.head.cubeList.removeIf(box -> box.posZ1 == -9.0F);
        }
    }
}
