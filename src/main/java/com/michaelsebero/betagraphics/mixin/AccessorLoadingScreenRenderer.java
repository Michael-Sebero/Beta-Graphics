package com.michaelsebero.betagraphics.mixin;

import net.minecraft.client.LoadingScreenRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sets the loading screen's message without the redraw displayLoadingString does. */
@Mixin(LoadingScreenRenderer.class)
public interface AccessorLoadingScreenRenderer {
    @Accessor("message")
    String beta$getMessage();

    @Accessor("message")
    void beta$setMessage(String message);
}
