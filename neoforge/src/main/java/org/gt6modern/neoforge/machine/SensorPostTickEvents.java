// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * B04 server-post phase for the SENSOR-family post-tick meters
 * (TPS meter + transport-flow meters + pressure meters).
 *
 * <p>Port of the legacy persistent {@code GT_API_Proxy.SERVER_TICK_PO2T} queue
 * (legacy {@code MultiTileEntitySensorTE.onServerTickPost}): a host registers
 * once, stays registered across ticks and is removed when it is removed, its
 * chunk unloads or its level unloads. On every {@link ServerTickEvent.Post}
 * (priority {@link EventPriority#LOWEST}, i.e. after all server work) the hosts
 * of that server are validated/pruned against the live level. Transport-flow
 * and pressure hosts are committed every post tick; the TPS reading is
 * committed on the {@code getTickCount()%20} boundary — matching the legacy
 * {@code SERVER_TIME%20} signal/display commit.</p>
 *
 * <p>Hosts are tracked per server with identity semantics (the host is itself
 * its key), so a replaced block entity at the same position is pruned rather
 * than committed, and a fresh server never consumes an old server's hosts. No
 * NBT state is held; registration is runtime-only and rebuildable. There is no
 * traversal of all block entities or chunks and no generic scheduler.</p>
 */
@EventBusSubscriber(modid = "gt6modern")
public final class SensorPostTickEvents {

    private static final Map<MinecraftServer, Set<MachineBlockEntity>> HOSTS =
        new IdentityHashMap<>();

    private SensorPostTickEvents() {
    }

    /**
     * Registers a TPS host under its owning server. Idempotent. Derives the
     * server and level from the host and skips the registration unless the host
     * is a live TPS meter. Called from the host's own tick path, never by
     * global traversal.
     */
    static void register(MachineBlockEntity host) {
        if (host == null || !host.sensorIsPostTickMeasurement()) return;
        if (!(host.getLevel() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        if (server == null) return;
        if (!host.sensorPostStillValid(server)) return;
        HOSTS.computeIfAbsent(server, s -> identitySet()).add(host);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Set<MachineBlockEntity> hosts = HOSTS.get(server);
        if (hosts == null || hosts.isEmpty()) return;

        // Snapshot: committing fires neighbor updates, which can re-enter and
        // register/unregister hosts while this iteration is in flight.
        Iterator<MachineBlockEntity> it = snapshot(hosts).iterator();
        boolean changed = false;
        while (it.hasNext()) {
            MachineBlockEntity host = it.next();
            if (!host.sensorPostStillValid(server)) {
                hosts.remove(host);
                changed = true;
                continue;
            }
            if (host.sensorIsTransportFlowMeter()) {
                host.commitSensorTransportPost();
            } else if (host.sensorIsPressureMeter()) {
                host.commitSensorPressurePost();
            } else if (host.sensorIsProgressMeter()) {
                host.commitSensorProgressPost();
            } else if (server.getTickCount() % 20 == 0) {
                host.commitSensorTpsPost();
            }
        }
        if (changed || hosts.isEmpty()) {
            pruneServer(server, hosts);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ChunkPos chunk = event.getChunk().getPos();
        MinecraftServer server = level.getServer();
        Set<MachineBlockEntity> hosts = HOSTS.get(server);
        if (hosts == null) return;
        boolean changed = hosts.removeIf(host -> isInChunk(host, level, chunk));
        if (changed || hosts.isEmpty()) {
            pruneServer(server, hosts);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        LevelAccessor accessor = event.getLevel();
        if (!(accessor instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        Set<MachineBlockEntity> hosts = HOSTS.get(server);
        if (hosts == null) return;
        boolean changed = hosts.removeIf(host -> host.getLevel() == level);
        if (changed || hosts.isEmpty()) {
            pruneServer(server, hosts);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        HOSTS.remove(event.getServer());
    }

    private static boolean isInChunk(MachineBlockEntity host, ServerLevel level, ChunkPos chunk) {
        if (host.getLevel() != level) return false;
        BlockPos pos = host.getBlockPos();
        return chunk.x == pos.getX() >> 4 && chunk.z == pos.getZ() >> 4;
    }

    private static void pruneServer(MinecraftServer server, Set<MachineBlockEntity> hosts) {
        if (hosts.isEmpty()) {
            HOSTS.remove(server);
        }
    }

    private static Set<MachineBlockEntity> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static Set<MachineBlockEntity> snapshot(Set<MachineBlockEntity> hosts) {
        return copyIntoIdentitySet(hosts);
    }

    private static Set<MachineBlockEntity> copyIntoIdentitySet(Set<MachineBlockEntity> hosts) {
        Set<MachineBlockEntity> copy = identitySet();
        copy.addAll(hosts);
        return copy;
    }
}
