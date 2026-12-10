package com.michaelsebero.betagraphics;

import com.michaelsebero.betagraphics.client.BetaLightmapHelper;
import com.michaelsebero.betagraphics.client.BetaSmoothLighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBow;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Client-side event handler.
 *
 *  - Patches the client world's lightBrightnessTable on load.
 *  - Recomputes the client world's skylightSubtracted every tick. Beta did
 *    this in World.tick(); 1.12.2 only does it in WorldServer.tick(), so on
 *    the client the value stays at whatever it was when the world loaded.
 *    It feeds World.getLightBrightness / getLightFromNeighbors, which drive
 *    the cave fog darkening, entity shadows and snow brightness.
 *  - Applies the one-time smooth lighting default (Beta defaulted it on).
 *  - Re-renders the area around light-emitting blocks that are placed or
 *    broken in singleplayer, a few ticks later, to catch lighting that
 *    hadn't reached neighbouring chunk sections yet.
 */
public class BetaGraphicsEventHandler {

    /** Ticks to wait before re-rendering around a changed light source. */
    private static final int LIGHT_REBUILD_DELAY_TICKS = 5;

    private boolean aoDefaultChecked = false;

    private static final class PendingRebuild {
        final BlockPos pos;
        final int radius;
        int ticksRemaining = LIGHT_REBUILD_DELAY_TICKS;

        PendingRebuild(BlockPos pos, int radius) {
            this.pos = pos;
            this.radius = radius;
        }
    }

    /** Filled from the integrated server thread, drained on the client thread. */
    private final ConcurrentLinkedQueue<PendingRebuild> pendingRebuilds = new ConcurrentLinkedQueue<>();

    // ── World load ────────────────────────────────────────────────────────────

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        // Only the client's copy: the integrated server's table also drives mob
        // behaviour (undead burning, spider aggression), which isn't ours to change.
        if (!world.isRemote) return;

        BetaLightmapHelper.patchLightBrightnessTable(world);
        pendingRebuilds.clear();
    }

    // ── Client tick ───────────────────────────────────────────────────────────

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings == null) return;

        if (!aoDefaultChecked) {
            aoDefaultChecked = true;
            if (!BetaGraphicsConfig.defaults.moonDefaultApplied) {
                // The default changed to modern moon phases; move existing configs over once.
                BetaGraphicsConfig.sky.vanillaMoonPhases = true;
                BetaGraphicsConfig.defaults.moonDefaultApplied = true;
                BetaGraphicsConfig.save();
            }
            // First run: set Minecraft's, Embeddium Legacy's and Extra's settings for the Beta look, once.
            com.michaelsebero.betagraphics.client.BetaFirstRun.applyIfNeeded(mc);
        }

        WorldClient world = mc.world;
        if (world == null) {
            pendingRebuilds.clear();
            return;
        }

        int skylightSubtracted = world.calculateSkylightSubtracted(1.0F);
        if (world.getSkylightSubtracted() != skylightSubtracted) {
            world.setSkylightSubtracted(skylightSubtracted);
            // Beta's smooth lighting is baked into the chunk mesh, so, like Beta's
            // World.tick -> updateAllRenderers, every step of dusk and dawn re-renders
            // the view (nearest chunks first, which gives Beta's visible wave).
            if (mc.gameSettings.ambientOcclusion != 0 && BetaSmoothLighting.isActive()) {
                rerenderView(mc, world);
            }
        }

        for (Iterator<PendingRebuild> it = pendingRebuilds.iterator(); it.hasNext(); ) {
            PendingRebuild rebuild = it.next();
            if (--rebuild.ticksRemaining > 0) continue;
            it.remove();
            BlockPos p = rebuild.pos;
            int r = rebuild.radius;
            world.markBlockRangeForRenderUpdate(
                p.getX() - r, p.getY() - r, p.getZ() - r,
                p.getX() + r, p.getY() + r, p.getZ() + r);
        }
    }

    private static void rerenderView(Minecraft mc, WorldClient world) {
        if (mc.getRenderViewEntity() == null) return;
        BlockPos c = mc.getRenderViewEntity().getPosition();
        int r = (mc.gameSettings.renderDistanceChunks + 1) * 16;
        // The world's real height, so extended-height worlds re-render all the way up.
        world.markBlockRangeForRenderUpdate(c.getX() - r, 0, c.getZ() - r, c.getX() + r, world.getHeight() - 1, c.getZ() + r);
    }

    // ── Light sources placed / broken (integrated server thread) ─────────────

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.PlaceEvent event) {
        queueRebuild(event.getPos(), event.getPlacedBlock().getLightValue());
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        queueRebuild(event.getPos(), event.getState().getLightValue());
    }

    /** Only queues; the render update itself must happen on the client thread. */
    private void queueRebuild(BlockPos pos, int lightValue) {
        if (lightValue > 0) {
            pendingRebuilds.add(new PendingRebuild(pos.toImmutable(), lightValue + 1));
        }
    }

    // ── Field of view ─────────────────────────────────────────────────────────

    /**
     * Beta's getFOVModifier had no movement term (no sprinting, flying or speed
     * effects existed). The underwater and death FOV are applied elsewhere and are
     * the same in both versions. A drawn bow keeps its zoom: bows stay modern.
     */
    @SubscribeEvent
    public void onFovUpdate(FOVUpdateEvent event) {
        if (!BetaGraphicsConfig.entities.betaFov) return;
        EntityPlayer player = event.getEntity();
        if (player.isHandActive() && player.getActiveItemStack().getItem() instanceof ItemBow) return;
        event.setNewfov(1.0F);
    }

    // ── Tooltips ──────────────────────────────────────────────────────────────

    /**
     * Beta's GuiContainer drew the item name over a single translucent black box
     * (0xC0000000) with no border; 1.12.2's panel is near-opaque purple-black with a
     * purple gradient border.
     */
    @SubscribeEvent
    public void onTooltipColor(RenderTooltipEvent.Color event) {
        if (!BetaGraphicsConfig.gui.betaTooltips) return;
        event.setBackground(0xC0000000);
        event.setBorderStart(0);
        event.setBorderEnd(0);
    }

    // ── Config GUI ────────────────────────────────────────────────────────────

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (BetaGraphicsMod.MOD_ID.equals(event.getModID())) {
            boolean smoothBefore = BetaGraphicsConfig.lighting.betaAmbientOcclusion;
            boolean bedBefore = BetaGraphicsConfig.world.betaBed;
            boolean repairBefore = BetaGraphicsConfig.lighting.repairUnlitLightSources;
            ConfigManager.sync(BetaGraphicsMod.MOD_ID, Config.Type.INSTANCE);
            Minecraft mc = Minecraft.getMinecraft();
            if ((smoothBefore != BetaGraphicsConfig.lighting.betaAmbientOcclusion
                || bedBefore != BetaGraphicsConfig.world.betaBed) && mc.world != null) {
                mc.renderGlobal.loadRenderers(); // chunk meshes changed (baked lighting, bed model)
            }
            if (!repairBefore && BetaGraphicsConfig.lighting.repairUnlitLightSources) {
                com.michaelsebero.betagraphics.client.BetaLightRepair.requeueView();
            }
        }
    }
}
