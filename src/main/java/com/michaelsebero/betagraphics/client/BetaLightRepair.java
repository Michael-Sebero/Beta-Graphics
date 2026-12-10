package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.BetaGraphicsMod;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Relights light sources that arrive dark.
 *
 * Torches in villages, lava lakes and other light sources placed while the world
 * generates often get no light at all: World.checkLight gives up when the
 * surrounding chunks aren't loaded yet, which during generation they usually
 * aren't. The client fixes this only through Chunk.enqueueRelightChecks, which
 * covers a few blocks per chunk per visit, so a chunk can stay dark for many
 * minutes. Beta lit these straight away, and with Beta's darker nights an unlit
 * lava lake or lamp post stands out.
 *
 * Cost is kept bounded, because terrain with many unlit sources (Beta-style lava
 * seas) would otherwise keep the main thread busy and starve chunk uploads:
 *  - each chunk the client receives is scanned once;
 *  - a source too close to an unloaded chunk is remembered by position and retried
 *    only when a chunk near it loads, never by rescanning;
 *  - all work runs within a small time budget per tick, nearest chunks first.
 * Client-side only: the save is left as it is.
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = BetaGraphicsMod.MOD_ID)
public final class BetaLightRepair {

    private BetaLightRepair() {}

    /** Main-thread time per tick for scanning and relighting. */
    private static final long BUDGET_NANOS = 2_000_000L;
    /** isAreaLoaded(pos, 17) reaches two chunks out. */
    private static final int NEIGHBOUR_RADIUS = 2;

    /** Chunks received but not yet scanned. */
    private static final Set<ChunkPos> TO_SCAN = new HashSet<>();
    /** Light sources waiting for nearby chunks, by chunk. */
    private static final Map<ChunkPos, List<BlockPos>> DEFERRED = new HashMap<>();
    /** Deferred sources whose surroundings may now be loaded. */
    private static final ArrayDeque<BlockPos> READY = new ArrayDeque<>();
    /** Light sources relit since the world loaded (for testing). */
    public static int relit;

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.getWorld().isRemote) return;
        ChunkPos pos = event.getChunk().getPos();
        TO_SCAN.add(pos);
        // A newly loaded chunk may complete the surroundings of sources deferred nearby.
        for (int dx = -NEIGHBOUR_RADIUS; dx <= NEIGHBOUR_RADIUS; dx++) {
            for (int dz = -NEIGHBOUR_RADIUS; dz <= NEIGHBOUR_RADIUS; dz++) {
                List<BlockPos> waiting = DEFERRED.remove(new ChunkPos(pos.x + dx, pos.z + dz));
                if (waiting != null) READY.addAll(waiting);
            }
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!event.getWorld().isRemote) return;
        ChunkPos pos = event.getChunk().getPos();
        TO_SCAN.remove(pos);
        DEFERRED.remove(pos);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) return;
        TO_SCAN.clear();
        DEFERRED.clear();
        READY.clear();
        relit = 0;
    }

    /** Queues every loaded chunk in view again (used when the option is switched on). */
    public static void requeueView() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) return;
        int cx = mc.getRenderViewEntity().chunkCoordX, cz = mc.getRenderViewEntity().chunkCoordZ;
        int r = mc.gameSettings.renderDistanceChunks + 1;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                TO_SCAN.add(new ChunkPos(x, z));
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !BetaGraphicsConfig.lighting.repairUnlitLightSources) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        if (world == null || mc.getRenderViewEntity() == null) return;
        long deadline = System.nanoTime() + BUDGET_NANOS;

        // Retry deferred sources whose neighbourhood just filled in.
        while (!READY.isEmpty() && System.nanoTime() < deadline) {
            relight(world, READY.poll());
        }

        // Scan new chunks, nearest to the player first.
        int px = mc.getRenderViewEntity().chunkCoordX, pz = mc.getRenderViewEntity().chunkCoordZ;
        while (!TO_SCAN.isEmpty() && System.nanoTime() < deadline) {
            ChunkPos nearest = null;
            int best = Integer.MAX_VALUE;
            for (ChunkPos p : TO_SCAN) {
                int d = (p.x - px) * (p.x - px) + (p.z - pz) * (p.z - pz);
                if (d < best) { best = d; nearest = p; }
            }
            TO_SCAN.remove(nearest);
            Chunk chunk = world.getChunkProvider().getLoadedChunk(nearest.x, nearest.z);
            if (chunk != null && !chunk.isEmpty()) scan(world, chunk);
        }
    }

    /** One pass over a chunk: relight what can be lit now, remember the rest. */
    private static void scan(WorldClient world, Chunk chunk) {
        int baseX = chunk.x << 4, baseZ = chunk.z << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == Chunk.NULL_BLOCK_STORAGE || section.isEmpty()) continue;
            int baseY = section.getYLocation();
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        IBlockState state = section.get(x, y, z);
                        if (state.getMaterial() == Material.AIR) continue;
                        pos.setPos(baseX + x, baseY + y, baseZ + z);
                        int light = state.getLightValue(world, pos);
                        if (light > 0 && section.getBlockLight(x, y, z) < light) {
                            relight(world, pos.toImmutable());
                        }
                    }
                }
            }
        }
    }

    private static void relight(WorldClient world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        int light = state.getLightValue(world, pos);
        // Lit meanwhile (a neighbour's relight often lights a whole lava pool), or gone.
        if (light <= 0 || world.getLightFor(EnumSkyBlock.BLOCK, pos) >= light) return;
        if (!world.isAreaLoaded(pos, 17, false)) {
            DEFERRED.computeIfAbsent(new ChunkPos(pos), k -> new ArrayList<>()).add(pos);
            return;
        }
        if (world.checkLightFor(EnumSkyBlock.BLOCK, pos)) relit++;
    }
}
