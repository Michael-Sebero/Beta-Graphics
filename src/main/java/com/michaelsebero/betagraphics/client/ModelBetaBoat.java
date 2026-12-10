package com.michaelsebero.betagraphics.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * Beta 1.7.3's ModelBoat: a flat bottom and four planks, 24 x 20 pixels, textured from
 * Beta's 64x32 item/boat.png. Ported box for box; 1.12.2's boat is the larger 1.9 hull
 * with paddles.
 */
public class ModelBetaBoat extends ModelBase {

    private final ModelRenderer[] sides = new ModelRenderer[5];

    public ModelBetaBoat() {
        this.sides[0] = new ModelRenderer(this, 0, 8);
        for (int i = 1; i < 5; i++) {
            this.sides[i] = new ModelRenderer(this, 0, 0);
        }
        int length = 24;
        int depth = 6;
        int width = 20;
        int lift = 4;
        this.sides[0].addBox(-length / 2, -width / 2 + 2, -3.0F, length, width - 4, 4, 0.0F);
        this.sides[0].setRotationPoint(0.0F, lift, 0.0F);
        for (int i = 1; i < 5; i++) {
            this.sides[i].addBox(-length / 2 + 2, -depth - 1, -1.0F, length - 4, depth, 2, 0.0F);
        }
        this.sides[1].setRotationPoint(-length / 2 + 1, lift, 0.0F);
        this.sides[2].setRotationPoint(length / 2 - 1, lift, 0.0F);
        this.sides[3].setRotationPoint(0.0F, lift, -width / 2 + 1);
        this.sides[4].setRotationPoint(0.0F, lift, width / 2 - 1);
        this.sides[0].rotateAngleX = (float) Math.PI / 2.0F;
        this.sides[1].rotateAngleY = (float) Math.PI * 3.0F / 2.0F;
        this.sides[2].rotateAngleY = (float) Math.PI / 2.0F;
        this.sides[3].rotateAngleY = (float) Math.PI;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        for (ModelRenderer side : this.sides) {
            side.render(scale);
        }
    }
}
