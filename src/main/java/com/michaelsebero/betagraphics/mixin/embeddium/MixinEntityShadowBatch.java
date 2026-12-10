package com.michaelsebero.betagraphics.mixin.embeddium;

import com.michaelsebero.betagraphics.client.BetaShadowHelper;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.taumc.celeritas.impl.render.entity.EntityShadowBatch;

/**
 * Beta shadow heights in Embeddium Legacy's batched shadow renderer.
 *
 * Embeddium Legacy draws every entity shadow in one batch with vanilla's block scan and
 * alpha formula, which match Beta's. The only Beta difference is the height the shadow is
 * measured from (BetaShadowHelper.getBetaShadowOffset): both the entity's height used for
 * the block range and the shadow's own y are raised by it, as Beta's renderShadow did,
 * leaving the render-to-world offset unchanged.
 */
@Mixin(value = EntityShadowBatch.class, remap = false)
public abstract class MixinEntityShadowBatch {

    @Unique private double beta$offset;

    @Inject(method = "record", at = @At("HEAD"))
    private void beta$offsetFor(World world, Entity entity, double x, double y, double z, float shadowAlpha,
                                float partialTicks, float shadowSize, CallbackInfoReturnable<Boolean> cir) {
        this.beta$offset = entity == null ? 0.0D : BetaShadowHelper.getBetaShadowOffset(entity);
    }

    /** The render-space y passed in (shadow height above each block). */
    @ModifyVariable(method = "record", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private double beta$shadowY(double y) {
        return y + this.beta$offset;
    }

    /** The entity's world y (top of the block range). */
    @ModifyVariable(method = "record", at = @At(value = "STORE", ordinal = 0), name = "entityY")
    private double beta$entityY(double entityY) {
        return entityY + this.beta$offset;
    }
}
