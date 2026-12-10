package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.client.compat.EmbeddiumCompat;
import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Port of Beta 1.7.3's RenderGlobal.renderSky for surface worlds.
 *
 * The sky dome, sunrise fan, sun size and star field are built the same way
 * in both versions; 1.12.2 changed three things, which this restores:
 *
 *  - Sun path. Beta rotated the sun, moon and stars about the X axis only,
 *    so in modern coordinates they rose in the north (-Z) and set in the
 *    south. 1.12.2 adds a -90 degree Y rotation (and a matching 90 degree
 *    turn of the sunrise fan) to make them rise in the east.
 *  - Moon. Beta drew terrain/moon.png, a single full moon. Its pixels are
 *    identical to phase 0 of 1.12.2's moon_phases.png, so that tile is used.
 *  - Lower sky plane. Beta always drew the dark lower plane 16 blocks under
 *    the camera. 1.12.2 pins it to the horizon height (y = 63) and adds a
 *    black box beneath the camera when it is below that height.
 *
 * Star brightness itself is restored in MixinWorld.
 */
public final class BetaSkyRenderer {

    private static final ResourceLocation SUN_TEXTURE = new ResourceLocation("textures/environment/sun.png");
    private static final ResourceLocation MOON_PHASES_TEXTURE = new ResourceLocation("textures/environment/moon_phases.png");

    private BetaSkyRenderer() {}

    public static void render(Minecraft mc, WorldClient world, TextureManager textures,
                              float partialTicks, int pass, boolean vboEnabled,
                              VertexBuffer skyVBO, VertexBuffer sky2VBO, VertexBuffer starVBO,
                              int glSkyList, int glSkyList2, int starGLCallList) {
        boolean betaSunPath = BetaGraphicsConfig.sky.betaSunPath;

        GlStateManager.disableTexture2D();
        Vec3d skyColor = world.getSkyColor(mc.getRenderViewEntity(), partialTicks);
        float r = (float) skyColor.x;
        float g = (float) skyColor.y;
        float b = (float) skyColor.z;
        if (pass != 2) {
            float ar = (r * 30.0F + g * 59.0F + b * 11.0F) / 100.0F;
            float ag = (r * 30.0F + g * 70.0F) / 100.0F;
            float ab = (r * 30.0F + b * 70.0F) / 100.0F;
            r = ar;
            g = ag;
            b = ab;
        }

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        // Upper sky plane, fogged into the horizon.
        GlStateManager.depthMask(false);
        GlStateManager.enableFog();
        GlStateManager.color(r, g, b);
        drawPlane(vboEnabled, skyVBO, glSkyList);
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderHelper.disableStandardItemLighting();

        float celestialAngle = world.getCelestialAngle(partialTicks);

        // Sunrise / sunset glow.
        float[] glow = world.provider.calcSunriseSunsetColors(celestialAngle, partialTicks);
        if (glow != null) {
            GlStateManager.disableTexture2D();
            GlStateManager.shadeModel(7425);
            GlStateManager.pushMatrix();
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(MathHelper.sin(world.getCelestialAngleRadians(partialTicks)) < 0.0F ? 180.0F : 0.0F, 0.0F, 0.0F, 1.0F);
            if (!betaSunPath) {
                GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
            }

            float gr = glow[0];
            float gg = glow[1];
            float gb = glow[2];
            if (pass != 2) {
                float ar = (gr * 30.0F + gg * 59.0F + gb * 11.0F) / 100.0F;
                float ag = (gr * 30.0F + gg * 70.0F) / 100.0F;
                float ab = (gr * 30.0F + gb * 70.0F) / 100.0F;
                gr = ar;
                gg = ag;
                gb = ab;
            }

            buffer.begin(6, DefaultVertexFormats.POSITION_COLOR);
            buffer.pos(0.0D, 100.0D, 0.0D).color(gr, gg, gb, glow[3]).endVertex();
            for (int i = 0; i <= 16; i++) {
                float a = (float) i * ((float) Math.PI * 2.0F) / 16.0F;
                float sin = MathHelper.sin(a);
                float cos = MathHelper.cos(a);
                buffer.pos(sin * 120.0F, cos * 120.0F, -cos * 40.0F * glow[3])
                      .color(glow[0], glow[1], glow[2], 0.0F).endVertex();
            }
            tessellator.draw();
            GlStateManager.popMatrix();
            GlStateManager.shadeModel(7424);
        }

        // Sun, moon and stars, additively blended and faded out by rain.
        GlStateManager.enableTexture2D();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.pushMatrix();
        float visibility = 1.0F - world.getRainStrength(partialTicks);
        GlStateManager.color(1.0F, 1.0F, 1.0F, visibility);
        if (!betaSunPath) {
            GlStateManager.rotate(-90.0F, 0.0F, 1.0F, 0.0F);
        }
        GlStateManager.rotate(celestialAngle * 360.0F, 1.0F, 0.0F, 0.0F);

        float size = 30.0F;
        if (EmbeddiumCompat.sunEnabled()) {
        textures.bindTexture(SUN_TEXTURE);
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-size, 100.0D, -size).tex(0.0D, 0.0D).endVertex();
        buffer.pos( size, 100.0D, -size).tex(1.0D, 0.0D).endVertex();
        buffer.pos( size, 100.0D,  size).tex(1.0D, 1.0D).endVertex();
        buffer.pos(-size, 100.0D,  size).tex(0.0D, 1.0D).endVertex();
        tessellator.draw();
        }

        size = 20.0F;
        if (EmbeddiumCompat.moonEnabled()) {
        textures.bindTexture(MOON_PHASES_TEXTURE);
        int phase = BetaGraphicsConfig.sky.vanillaMoonPhases ? world.getMoonPhase() : 0;
        int column = phase % 4;
        int row = phase / 4 % 2;
        float u0 = (float) column / 4.0F;
        float v0 = (float) row / 2.0F;
        float u1 = (float) (column + 1) / 4.0F;
        float v1 = (float) (row + 1) / 2.0F;
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-size, -100.0D,  size).tex(u1, v1).endVertex();
        buffer.pos( size, -100.0D,  size).tex(u0, v1).endVertex();
        buffer.pos( size, -100.0D, -size).tex(u0, v0).endVertex();
        buffer.pos(-size, -100.0D, -size).tex(u1, v0).endVertex();
        tessellator.draw();
        }

        GlStateManager.disableTexture2D();
        float stars = world.getStarBrightness(partialTicks) * visibility;
        if (stars > 0.0F && EmbeddiumCompat.starsEnabled()) {
            GlStateManager.color(stars, stars, stars, stars);
            drawPlane(vboEnabled, starVBO, starGLCallList);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableFog();
        GlStateManager.popMatrix();

        // Lower sky plane, 16 blocks below the camera wherever the camera is.
        GlStateManager.disableTexture2D();
        if (world.provider.isSkyColored()) {
            GlStateManager.color(r * 0.2F + 0.04F, g * 0.2F + 0.04F, b * 0.6F + 0.1F);
        } else {
            GlStateManager.color(r, g, b);
        }
        drawPlane(vboEnabled, sky2VBO, glSkyList2);
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
    }

    /** Draws one of RenderGlobal's prebuilt position-only meshes. */
    private static void drawPlane(boolean vboEnabled, VertexBuffer vbo, int displayList) {
        if (vboEnabled && vbo != null) {
            vbo.bindBuffer();
            GlStateManager.glEnableClientState(32884);
            GlStateManager.glVertexPointer(3, 5126, 12, 0);
            vbo.drawArrays(7);
            vbo.unbindBuffer();
            GlStateManager.glDisableClientState(32884);
        } else if (displayList >= 0) {
            GlStateManager.callList(displayList);
        }
    }
}
