package com.michaelsebero.betagraphics.mixin;

import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's cloud height.
 *
 * Beta's WorldProvider.getCloudHeight() returns 108.0F (1.12.2: 128.0F).
 * Both the fast and fancy cloud renderers, and Forge's CloudRenderer, read
 * the height from here, and the fancy cloud layer is 4 blocks thick in both
 * versions, so Beta clouds span y 108.33 to 112.33. Providers that override
 * getCloudHeight (modded dimensions) are unaffected.
 */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider {

    @Inject(method = "getCloudHeight", at = @At("HEAD"), cancellable = true)
    private void beta$cloudHeight(CallbackInfoReturnable<Float> cir) {
        // A cloud height set in Embeddium Legacy's Extra options takes precedence.
        if (com.michaelsebero.betagraphics.client.compat.EmbeddiumCompat.cloudHeightOverride() >= 0) return;
        cir.setReturnValue(108.0F);
    }
}
