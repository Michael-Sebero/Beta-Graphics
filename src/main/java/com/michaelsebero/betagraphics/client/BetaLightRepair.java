package com.michaelsebero.betagraphics.client;

import com.michaelsebero.betagraphics.BetaGraphicsConfig;
import com.michaelsebero.betagraphics.BetaGraphicsMod;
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
import java.util.HashMap;
import java.util.Map;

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
 * Each chunk the client receives is scanned once for blocks that give off more
 * light than is stored at their position; those get a block-light update, as
 * if they had just been placed. Sources too close to an unloaded chunk are
 * retried until it loads. Client-side only: the save is left as it is.
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = BetaGraphicsMod.MOD_ID)
public final class BetaLightRepair {

    private BetaLightRepair() {}

    private static final int CHUNKS_PER_TICK = 6;
    private static final int MAX_ATTEMPTS = 200;

    private static final ArrayDeque<ChunkPos> QUEUE = new ArrayDeque<>();
    private static final Map<ChunkPos, Integer> ATTEMPTS = new HashMap<>();
    /** Light sources relit since the world loaded (for testing). */
    public static int relit;

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.getWorld().isRemote) return;
        ChunkPos pos = event.getChunk().getPos();
        if (ATTEMPTS.putIfAbsent(pos, 0) == null) QUEUE.add(pos);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) return;
        QUEUE.clear();
        ATTEMPTS.clear();
        relit = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !BetaGraphicsConfig.lighting.repairUnlitLightSources) return;
        WorldClient world = Minecraft.getMinecraft().world;
        if (world == null) return;

        for (int n = 0; n < CHUNKS_PER_TICK && !QUEUE.isEmpty(); n++) {
            ChunkPos pos = QUEUE.poll();
            Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.x, pos.z);
            if (chunk == null || chunk.isEmpty()) {
                ATTEMPTS.remove(pos);
                continue;
            }
            int attempts = ATTEMPTS.getOrDefault(pos, 0);
            if (repair(world, chunk) && attempts < MAX_ATTEMPTS) {
                ATTEMPTS.put(pos, attempts + 1);
                QUEUE.add(pos); // some sources sit next to a chunk that hasn't arrived yet
            } else {
                ATTEMPTS.remove(pos);
            }
        }
    }

    /** Queues every chunk in view again (used when the option is switched on). */
    public static void requeueView() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) return;
        int cx = mc.getRenderViewEntity().chunkCoordX, cz = mc.getRenderViewEntity().chunkCoordZ;
        int r = mc.gameSettings.renderDistanceChunks + 1;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                ChunkPos pos = new ChunkPos(x, z);
                if (ATTEMPTS.putIfAbsent(pos, 0) == null) QUEUE.add(pos);
            }
        }
    }

    /** @return true if some light source couldn't be lit yet because a neighbouring chunk is missing. */
    private static boolean repair(WorldClient world, Chunk chunk) {
        boolean deferred = false;
        int baseX = chunk.x << 4, baseZ = chunk.z << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == Chunk.NULL_BLOCK_STORAGE || section.isEmpty()) continue;
            int baseY = section.getYLocation();
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        IBlockState state = section.get(x, y, z);
                        if (state.getMaterial() == net.minecraft.block.material.Material.AIR) continue;
                        pos.setPos(baseX + x, baseY + y, baseZ + z);
                        int light = state.getLightValue(world, pos);
                        if (light <= 0 || section.getBlockLight(x, y, z) >= light) continue;
                        if (!world.isAreaLoaded(pos, 17, false)) {
                            deferred = true;
                            continue;
                        }
                        BlockPos source = pos.toImmutable();
                        if (world.checkLightFor(EnumSkyBlock.BLOCK, source)) relit++;
                    }
                }
            }
        }
        return deferred;
    }
}
