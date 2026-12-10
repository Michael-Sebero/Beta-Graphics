package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 1.7.3's Entity.getEntityBrightness: light is read at
 *   floor(boundingBox.minY + boundingBox height * 0.66)
 * where 1.12.2 reads at eye height. A player standing on a slab, or a mob under
 * an overhang, is therefore lit from a different block. Client worlds only:
 * the server's getBrightness drives mob behaviour.
 *
 * Feeds entity rendering (getBrightnessForRender -> lightmap) and the vignette
 * and spider-eye glow (getBrightness), as Beta's single method did.
 */
@Mixin(Entity.class)
public abstract class MixinEntity {

    @Shadow public World world;
    @Shadow public double posX;
    @Shadow public double posZ;

    @Shadow public abstract AxisAlignedBB getEntityBoundingBox();

    @Inject(method = "getBrightnessForRender", at = @At("HEAD"), cancellable = true)
    private void beta$brightnessForRender(CallbackInfoReturnable<Integer> cir) {
        BlockPos pos = this.beta$lightPos();
        if (pos != null) {
            cir.setReturnValue(this.world.isBlockLoaded(pos) ? this.world.getCombinedLight(pos, 0) : 0);
        }
    }

    @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    private void beta$brightness(CallbackInfoReturnable<Float> cir) {
        BlockPos pos = this.beta$lightPos();
        if (pos != null) {
            cir.setReturnValue(this.world.isBlockLoaded(pos) ? this.world.getLightBrightness(pos) : 0.0F);
        }
    }

    /** Beta's sample position, or null to keep 1.12.2's. */
    @Unique
    private BlockPos beta$lightPos() {
        if (this.world == null || !this.world.isRemote || !BetaGraphicsConfig.lighting.betaEntityLighting) return null;
        AxisAlignedBB box = this.getEntityBoundingBox();
        return new BlockPos(MathHelper.floor(this.posX),
            MathHelper.floor(box.minY + (box.maxY - box.minY) * 0.66D),
            MathHelper.floor(this.posZ));
    }
}
