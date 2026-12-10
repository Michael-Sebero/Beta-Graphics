package com.michaelsebero.betagraphics.client;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * Beta 1.7.3's GuiAchievement.updateAchievementWindow.
 *
 * A 160x32 panel cut from achievement/bg.png (96, 202) in the top-right corner,
 * "Achievement get!" in yellow over the name in white, and the icon at (8, 8). It
 * lives for 3 seconds; with t = time / 3s, the panel hangs above the screen by
 * 36 * (1 - 4 * min(2t, 2 - 2t))^4 pixels (clamped at 0), so it drops in over
 * the first 0.375 s and rises away over the last 0.375 s.
 */
public final class BetaAchievementPopup {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("betagraphics", "textures/gui/achievement_bg.png");
    private static final long DURATION_MS = 3000L;
    private static Field advancementField;

    private BetaAchievementPopup() {}

    /** @return true once the popup is finished and can be removed. */
    public static boolean draw(AdvancementToast toast, int screenWidth, int index, long elapsedMs) {
        double t = elapsedMs / (double) DURATION_MS;
        if (t > 1.0D) return true;
        Advancement advancement = advancement(toast);
        DisplayInfo display = advancement == null ? null : advancement.getDisplay();
        if (display == null) return true;

        double hide = t * 2.0D;
        if (hide > 1.0D) hide = 2.0D - hide;
        hide = 1.0D - hide * 4.0D;
        if (hide < 0.0D) hide = 0.0D;
        hide = hide * hide;
        hide = hide * hide;
        int x = screenWidth - 160;
        int y = index * 32 - (int) (hide * 36.0D);

        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 500.0F + index);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        GlStateManager.disableLighting();
        Gui.drawModalRectWithCustomSizedTexture(x, y, 96, 202, 160, 32, 256.0F, 256.0F);

        String title = I18n.hasKey("betagraphics.achievement.get")
            ? I18n.format("betagraphics.achievement.get") : "Achievement get!";
        mc.fontRenderer.drawString(title, x + 30, y + 7, -256);
        mc.fontRenderer.drawString(display.getTitle().getFormattedText(), x + 30, y + 18, -1);

        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableColorMaterial();
        GlStateManager.enableLighting();
        mc.getRenderItem().renderItemIntoGUI(display.getIcon(), x + 8, y + 8);
        GlStateManager.disableLighting();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
        return false;
    }

    private static Advancement advancement(AdvancementToast toast) {
        try {
            if (advancementField == null) {
                advancementField = ReflectionHelper.findField(AdvancementToast.class, "advancement", "field_193679_c");
            }
            return (Advancement) advancementField.get(toast);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
