package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.BetaGraphicsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Random;
import java.util.function.Function;

/**
 * Beta 1.7.3's generated block textures, as atlas sprites that redraw themselves on
 * every animation tick (20 per second, as Beta's RenderEngine.updateDynamicTextures).
 *
 *  - Fire (TextureFlamesFX, two instances for fire tiles 31 and 47): a 16x20 heat
 *    field diffused upward each tick from a random row below the visible 16x16.
 *    Replaces 1.12.2's hand-drawn fire_layer_0 / fire_layer_1 animations.
 *  - Portal (TexturePortalFX): 32 swirl frames computed once from Random(100) and
 *    played in a loop. Replaces 1.12.2's portal animation.
 *
 * Water and lava are left alone: the bundled pack already ships its own.
 * Registered at TextureStitchEvent.Pre, before models claim the sprite names, so
 * toggling the options takes effect on the next resource reload (F3+T).
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = BetaGraphicsMod.MOD_ID)
public final class BetaTextureFX {

    private BetaTextureFX() {}

    @SubscribeEvent
    public static void onTextureStitchPre(TextureStitchEvent.Pre event) {
        if (!"textures".equals(event.getMap().getBasePath())) return;
        if (BetaGraphicsConfig.world.betaFire) {
            event.getMap().setTextureEntry(new Fire("minecraft:blocks/fire_layer_0"));
            event.getMap().setTextureEntry(new Fire("minecraft:blocks/fire_layer_1"));
        }
        if (BetaGraphicsConfig.world.betaPortal) {
            event.getMap().setTextureEntry(new Portal("minecraft:blocks/portal"));
        }
    }

    /** A 16x16 sprite whose pixels come from {@link #nextFrame}, not a file. */
    private abstract static class Generated extends TextureAtlasSprite {
        protected final int[] pixels = new int[256];

        Generated(String name) {
            super(name);
        }

        /** Advance one tick and write ARGB pixels into {@link #pixels}. */
        protected abstract void nextFrame();

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location,
                            Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
            this.setIconWidth(16);
            this.setIconHeight(16);
            this.nextFrame();
            this.framesTextureData.clear();
            this.framesTextureData.add(levels(Minecraft.getMinecraft().gameSettings.mipmapLevels, this.pixels.clone()));
            return false; // false = loaded successfully
        }

        /** Frame data needs one slot per mip level; Minecraft fills the empty ones in. */
        private static int[][] levels(int mipLevels, int[] base) {
            int[][] data = new int[mipLevels + 1][];
            data[0] = base;
            return data;
        }

        @Override
        public boolean hasAnimationMetadata() {
            return true; // keeps the sprite in the atlas's per-tick animation list
        }

        @Override
        public void updateAnimation() {
            this.nextFrame();
            int mipLevels = this.framesTextureData.isEmpty() ? 0 : this.framesTextureData.get(0).length - 1;
            int[][] data = TextureUtil.generateMipmapData(mipLevels, 16, levels(mipLevels, this.pixels));
            TextureUtil.uploadTextureMipmap(data, 16, 16, this.getOriginX(), this.getOriginY(), false, false);
        }
    }

    /** TextureFlamesFX. */
    private static final class Fire extends Generated {
        private float[] heat = new float[320];
        private float[] next = new float[320];

        Fire(String name) {
            super(name);
            // Let the flames build up before the first frame is shown.
            for (int i = 0; i < 40; i++) this.step();
        }

        private void step() {
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 20; y++) {
                    int weight = 18;
                    float sum = this.heat[x + (y + 1) % 20 * 16] * weight;
                    for (int nx = x - 1; nx <= x + 1; nx++) {
                        for (int ny = y; ny <= y + 1; ny++) {
                            if (nx >= 0 && ny >= 0 && nx < 16 && ny < 20) {
                                sum += this.heat[nx + ny * 16];
                            }
                            weight++;
                        }
                    }
                    this.next[x + y * 16] = sum / (weight * 1.06F);
                    if (y >= 19) {
                        this.next[x + y * 16] = (float) (Math.random() * Math.random() * Math.random() * 4.0D
                            + Math.random() * 0.1D + 0.2D);
                    }
                }
            }
            float[] swap = this.next;
            this.next = this.heat;
            this.heat = swap;
        }

        @Override
        protected void nextFrame() {
            this.step();
            for (int i = 0; i < 256; i++) {
                float f = MathHelper.clamp(this.heat[i] * 1.8F, 0.0F, 1.0F);
                int r = (int) (f * 155.0F + 100.0F);
                int g = (int) (f * f * 255.0F);
                float f10 = f * f * f * f * f * f * f * f * f * f;
                int b = (int) (f10 * 255.0F);
                int a = f < 0.5F ? 0 : 255;
                this.pixels[i] = a << 24 | r << 16 | g << 8 | b;
            }
        }
    }

    /** TexturePortalFX. */
    private static final class Portal extends Generated {
        private final int[][] frames = new int[32][256];
        private int tick;

        Portal(String name) {
            super(name);
            Random random = new Random(100L);
            for (int frame = 0; frame < 32; frame++) {
                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        float f = 0.0F;
                        for (int layer = 0; layer < 2; layer++) {
                            float dx = (x - layer * 8) / 16.0F * 2.0F;
                            float dy = (y - layer * 8) / 16.0F * 2.0F;
                            if (dx < -1.0F) dx += 2.0F;
                            if (dx >= 1.0F) dx -= 2.0F;
                            if (dy < -1.0F) dy += 2.0F;
                            if (dy >= 1.0F) dy -= 2.0F;
                            float d2 = dx * dx + dy * dy;
                            float angle = (float) Math.atan2(dy, dx)
                                + (frame / 32.0F * (float) Math.PI * 2.0F - d2 * 10.0F + layer * 2) * (layer * 2 - 1);
                            angle = (MathHelper.sin(angle) + 1.0F) / 2.0F;
                            f += angle / (d2 + 1.0F) * 0.5F;
                        }
                        f += random.nextFloat() * 0.1F;
                        int b = (int) (f * 100.0F + 155.0F);
                        int r = (int) (f * f * 200.0F + 55.0F);
                        int g = (int) (f * f * f * f * 255.0F);
                        int a = (int) (f * 100.0F + 155.0F);
                        // Beta stored these as bytes, so values above 255 wrap, exactly as & 255 does.
                        this.frames[frame][y * 16 + x] = (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
                    }
                }
            }
        }

        @Override
        protected void nextFrame() {
            this.tick++;
            System.arraycopy(this.frames[this.tick & 31], 0, this.pixels, 0, 256);
        }
    }
}
