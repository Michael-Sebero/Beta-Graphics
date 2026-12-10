package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.client.BetaBlockShapes;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Beta's crack stage while mining (PlayerControllerSP.setPartialTime ->
 * RenderGlobal.drawBlockBreaking): floor(damage * 10) as soon as the block has
 * taken any damage, so the first crack shows straight away and the last one
 * (stage 9) appears at 90%. 1.12.2 sends floor(damage * 10) - 1: no crack for
 * the first tenth and stage 9 never shows. The overlay itself (unlit, untinted,
 * DST_COLOR/SRC_COLOR blend at alpha 0.5, polygon offset -3) is the same in both.
 */
@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerMP {

    @Shadow private float curBlockDamageMP;

    @ModifyArg(method = "onPlayerDamageBlock",
               at = @At(value = "INVOKE",
                        target = "Lnet/minecraft/client/multiplayer/WorldClient;sendBlockBreakProgress(ILnet/minecraft/util/math/BlockPos;I)V"),
               index = 2)
    private int beta$crackStage(int stage) {
        if (!BetaBlockShapes.isActive()) return stage;
        return this.curBlockDamageMP > 0.0F ? Math.min((int) (this.curBlockDamageMP * 10.0F), 9) : -1;
    }
}
