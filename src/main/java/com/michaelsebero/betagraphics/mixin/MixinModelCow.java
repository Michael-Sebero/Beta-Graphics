package com.michaelsebero.betagraphics.mixin;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.client.BetaCowModel;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelCow;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta 1.7.3's ModelCow horns and udder.
 *
 * Beta drew them as separate parts: horns of 1x3x1 at x -4 and 3 around the pivot
 * (0, 3, -7), turned with the head's angles, and a 4x6x2 udder at (0, 14, 6) turned
 * 90 degrees. 1.12.2 moved the horns one pixel outwards, down and forward, as part
 * of the head, and flattened the udder into the body (4x6x1).
 *
 * Here they are children of the head and body, so baby cows still scale them. A
 * child turns about its parent's pivot rather than its own, so the horns' pivot is
 * re-aimed each frame (R^-1 * offset) to land exactly where Beta's turned.
 */
@Mixin(ModelCow.class)
public abstract class MixinModelCow extends ModelQuadruped implements BetaCowModel {

    /** Beta's horn pivot (0, 3, -7) relative to the head pivot (0, 4, -8). */
    @Unique private static final float HORN_DY = -1.0F, HORN_DZ = 1.0F;

    @Unique private ModelRenderer beta$horn1;
    @Unique private ModelRenderer beta$horn2;

    private MixinModelCow(int height, float scale) {
        super(height, scale);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void beta$betaParts(CallbackInfo ci) {
        if (!BetaGraphicsConfig.entities.betaMobModels) return;
        ModelBase self = (ModelBase) (Object) this;
        // 1.12.2's horns (head boxes 1-2) and udder (body box 1).
        if (this.head.cubeList.size() >= 3) this.head.cubeList.subList(1, 3).clear();
        if (this.body.cubeList.size() >= 2) this.body.cubeList.subList(1, 2).clear();

        this.beta$horn1 = new ModelRenderer(self, 22, 0);
        this.beta$horn1.addBox(-4.0F, -5.0F, -4.0F, 1, 3, 1, 0.0F);
        this.beta$horn1.setRotationPoint(0.0F, HORN_DY, HORN_DZ);
        this.head.addChild(this.beta$horn1);
        this.beta$horn2 = new ModelRenderer(self, 22, 0);
        this.beta$horn2.addBox(3.0F, -5.0F, -4.0F, 1, 3, 1, 0.0F);
        this.beta$horn2.setRotationPoint(0.0F, HORN_DY, HORN_DZ);
        this.head.addChild(this.beta$horn2);

        // Udder pivot (0, 14, 6) seen from the body pivot (0, 5, 2), undone by the body's
        // fixed 90 degree turn: R^-1 (0, 9, 4) = (0, 4, -9).
        ModelRenderer udder = new ModelRenderer(self, 52, 0);
        udder.addBox(-2.0F, -3.0F, 0.0F, 4, 6, 2, 0.0F);
        udder.setRotationPoint(0.0F, 4.0F, -9.0F);
        this.body.addChild(udder);
    }

    @Override
    public void beta$updateHorns() {
        if (this.beta$horn1 == null) return;
        // ModelRenderer turns by Z, then Y, then X: R = Rz Ry Rx. Pivot = Rx^-1 Ry^-1 Rz^-1 c.
        float x = 0.0F, y = HORN_DY, z = HORN_DZ;
        float g = -this.head.rotateAngleZ, b = -this.head.rotateAngleY, a = -this.head.rotateAngleX;
        float cg = MathHelper.cos(g), sg = MathHelper.sin(g);
        float x1 = x * cg - y * sg, y1 = x * sg + y * cg, z1 = z;
        float cb = MathHelper.cos(b), sb = MathHelper.sin(b);
        float x2 = x1 * cb + z1 * sb, y2 = y1, z2 = -x1 * sb + z1 * cb;
        float ca = MathHelper.cos(a), sa = MathHelper.sin(a);
        float x3 = x2, y3 = y2 * ca - z2 * sa, z3 = y2 * sa + z2 * ca;
        this.beta$horn1.setRotationPoint(x3, y3, z3);
        this.beta$horn2.setRotationPoint(x3, y3, z3);
    }
}
