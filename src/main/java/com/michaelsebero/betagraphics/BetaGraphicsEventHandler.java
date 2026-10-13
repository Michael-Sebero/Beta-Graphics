package com.michaelsebero.betagraphics;

import com.michaelsebero.betagraphics.client.BetaLightmapHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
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

    private static final int BETA_AO = 1;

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
            if (!BetaGraphicsConfig.defaults.aoDefaultApplied) {
                mc.gameSettings.ambientOcclusion = BETA_AO;
                mc.gameSettings.saveOptions();
                BetaGraphicsConfig.defaults.aoDefaultApplied = true;
                BetaGraphicsConfig.save();
            }
        }

        WorldClient world = mc.world;
        if (world == null) {
            pendingRebuilds.clear();
            return;
        }

        int skylightSubtracted = world.calculateSkylightSubtracted(1.0F);
        if (world.getSkylightSubtracted() != skylightSubtracted) {
            world.setSkylightSubtracted(skylightSubtracted);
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

    // ── Config GUI ────────────────────────────────────────────────────────────

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (BetaGraphicsMod.MOD_ID.equals(event.getModID())) {
            ConfigManager.sync(BetaGraphicsMod.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
