package com.michaelsebero.betagraphics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.Random;

/**
 * Port of Beta 1.7.3's EntityRenderer.renderRainSnow.
 *
 * Differences from 1.12.2 that this restores:
 *  - Each column is two fixed, world-aligned sheets crossing at its centre
 *    (one along X, one along Z) instead of a single camera-facing quad.
 *  - Rain is lit by open-sky brightness only (Beta sampled y = 128, always
 *    above its 128-high world), times 0.85 plus 0.15; snow by the light at
 *    the column. Brightness goes into the vertex colour, so the caller turns
 *    the lightmap off.
 *  - Snow is drawn in its own pass before rain, with Beta's slow fall and
 *    random sideways drift, and alpha 0.3/0.5 versus rain's 0.5/0.5.
 *
 * Which columns rain or snow follows 1.12.2 (biome precipitation and the
 * 0.15 temperature cut-off at the column's height), so the sheets agree with
 * where the server actually forms snow layers.
 */
public final class BetaWeatherRenderer {

    private static final ResourceLocation RAIN_TEXTURE = new ResourceLocation("textures/environment/rain.png");
    private static final ResourceLocation SNOW_TEXTURE = new ResourceLocation("textures/environment/snow.png");

    private BetaWeatherRenderer() {}

    public static void render(Minecraft mc, Random random, int rendererUpdateCount, float partialTicks) {
        World world = mc.world;
        float strength = world.getRainStrength(partialTicks);
        if (strength <= 0.0F) return;

        Entity viewer = mc.getRenderViewEntity();
        if (viewer == null) return;

        int px = MathHelper.floor(viewer.posX);
        int py = MathHelper.floor(viewer.posY);
        int pz = MathHelper.floor(viewer.posZ);
        double cx = viewer.lastTickPosX + (viewer.posX - viewer.lastTickPosX) * partialTicks;
        double cy = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * partialTicks;
        double cz = viewer.lastTickPosZ + (viewer.posZ - viewer.lastTickPosZ) * partialTicks;
        int camY = MathHelper.floor(cy);
        // Embeddium Legacy's Weather quality (Default follows Graphics), as vanilla's renderRainSnow uses it.
        int radius = com.michaelsebero.betagraphics.client.compat.EmbeddiumCompat.fancyWeather() ? 10 : 5;
        float rainBrightness = BetaLightmapHelper.getOpenSkyBrightness(world) * 0.85F + 0.15F;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        GlStateManager.disableCull();
        GlStateManager.glNormal3f(0.0F, 1.0F, 0.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.alphaFunc(516, 0.01F);

        for (int pass = 0; pass < 2; pass++) {
            boolean snowPass = pass == 0;
            boolean drawing = false;
            mc.getTextureManager().bindTexture(snowPass ? SNOW_TEXTURE : RAIN_TEXTURE);

            for (int x = px - radius; x <= px + radius; x++) {
                for (int z = pz - radius; z <= pz + radius; z++) {
                    pos.setPos(x, 0, z);
                    Biome biome = world.getBiome(pos);
                    if (!biome.canRain() && !biome.getEnableSnow()) continue;

                    int top = world.getPrecipitationHeight(pos).getY();
                    int bottom = Math.max(py - radius, top);
                    int columnTop = Math.max(py + radius, top);
                    if (bottom == columnTop) continue;

                    pos.setPos(x, bottom, z);
                    boolean snow = biome.getTemperature(pos) < 0.15F;
                    if (snow != snowPass) continue;

                    int hash = x * x * 3121 + x * 45238971 + z * z * 418711 + z * 13761;
                    random.setSeed(hash);
                    double dx = x + 0.5D - viewer.posX;
                    double dz = z + 0.5D - viewer.posZ;
                    float distance = MathHelper.sqrt(dx * dx + dz * dz) / radius;

                    float uOffset;
                    float vOffset;
                    float brightness;
                    float alpha;
                    if (snow) {
                        float time = rendererUpdateCount + partialTicks;
                        float fall = ((rendererUpdateCount & 511) + partialTicks) / 512.0F;
                        uOffset = random.nextFloat() + time * 0.01F * (float) random.nextGaussian();
                        vOffset = fall + random.nextFloat() + time * (float) random.nextGaussian() * 0.001F;
                        pos.setPos(x, Math.max(top, camY), z);
                        brightness = world.getLightBrightness(pos);
                        alpha = ((1.0F - distance * distance) * 0.3F + 0.5F) * strength;
                    } else {
                        uOffset = 0.0F;
                        vOffset = ((rendererUpdateCount + hash & 31) + partialTicks) / 32.0F
                            * (3.0F + random.nextFloat());
                        brightness = rainBrightness;
                        alpha = ((1.0F - distance * distance) * 0.5F + 0.5F) * strength;
                    }

                    if (!drawing) {
                        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
                        buffer.setTranslation(-cx, -cy, -cz);
                        drawing = true;
                    }

                    // Beta maps v upward (v = y / 4), so the scrolling offset makes
                    // the streaks fall.
                    double vBottom = bottom / 4.0F + vOffset;
                    double vTop = columnTop / 4.0F + vOffset;
                    double u0 = uOffset;
                    double u1 = 1.0F + uOffset;

                    vertex(buffer, x,        bottom,    z + 0.5D, u0, vBottom, brightness, alpha);
                    vertex(buffer, x + 1,    bottom,    z + 0.5D, u1, vBottom, brightness, alpha);
                    vertex(buffer, x + 1,    columnTop, z + 0.5D, u1, vTop,    brightness, alpha);
                    vertex(buffer, x,        columnTop, z + 0.5D, u0, vTop,    brightness, alpha);
                    vertex(buffer, x + 0.5D, bottom,    z,        u0, vBottom, brightness, alpha);
                    vertex(buffer, x + 0.5D, bottom,    z + 1,    u1, vBottom, brightness, alpha);
                    vertex(buffer, x + 0.5D, columnTop, z + 1,    u1, vTop,    brightness, alpha);
                    vertex(buffer, x + 0.5D, columnTop, z,        u0, vTop,    brightness, alpha);
                }
            }

            if (drawing) {
                tessellator.draw();
                buffer.setTranslation(0.0D, 0.0D, 0.0D);
            }
        }

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.alphaFunc(516, 0.1F);
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
                               double u, double v, float brightness, float alpha) {
        buffer.pos(x, y, z).tex(u, v).color(brightness, brightness, brightness, alpha).endVertex();
    }
}
