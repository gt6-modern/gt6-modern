// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.util.SortedArraySet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTestInfo;

import org.gt6modern.core.machine.sensor.SensorReading;

/**
 * Real-boundary GameTest for {@link SensorRuntime}'s container sampling path.
 *
 * <p>The sensor origin sits at a far chunk-edge position that is held FULL by
 * an owner-chunk region ticket, while the adjacent (east) chunk is verifiably
 * absent ({@code getChunkNow == null}) and carries no UNKNOWN ticket. Each of
 * the five container-backed families is driven through the real
 * {@link SensorRuntime#tick} entry point for a full 45 server ticks; every
 * measurement must return a ZERO reading because the neighbor chunk stays
 * absent. The old convenience-capability production path would force-load the
 * adjacent chunk via {@code getBlockState} and therefore fail this test.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04SensorBoundaryGameTests {

    private static final TicketType<ChunkPos> B04_SENSOR_TICKET_TYPE =
            TicketType.create("b04_sensor_boundary", Comparator.comparingLong(ChunkPos::toLong));

    private static final String[] CONTAINER_CLASSES = {
        "MultiTileEntityItemometer",
        "MultiTileEntityStackometer",
        "MultiTileEntityFluidometer",
        "MultiTileEntityBucketometer",
        "MultiTileEntityKiloBucketometer"
    };

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_sensor_boundary", timeoutTicks = 600)
    public static void containerSensorAdjacentChunkAbsent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = new BlockPos(68015, 200, 68008);
        ChunkPos ownerPos = new ChunkPos(origin);
        ChunkPos eastPos = new ChunkPos(ownerPos.x + 1, ownerPos.z);

        if (level.getForcedChunks().contains(ownerPos.toLong())
                || level.getForcedChunks().contains(eastPos.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket for owner or east chunk");
        }

        final Owned owned = new Owned(ownerPos);

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                restore(level, owned);
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                restore(level, owned);
            }

            @Override
            public void testAddedForRerun(GameTestInfo info, GameTestInfo oldInfo, GameTestRunner runner) {
                restore(level, owned);
            }
        });

        try {
            level.getChunkSource().addRegionTicket(B04_SENSOR_TICKET_TYPE, ownerPos, 0, ownerPos);
            owned.ticketAdded = true;
            level.getChunk(ownerPos.x, ownerPos.z);

            if (level.getChunkSource().getChunkNow(ownerPos.x, ownerPos.z) == null) {
                throw new GameTestAssertException("Owner chunk not loaded after ticket");
            }
            assertEastMissing(level, eastPos);

            List<SensorRuntime> runtimes = new ArrayList<>();
            for (String legacy : CONTAINER_CLASSES) {
                SensorRuntime runtime = new SensorRuntime(legacy);
                if (!runtime.supportsMeasurement()) {
                    throw new GameTestAssertException("runtime unsupported for " + legacy);
                }
                runtime.tick(level, origin, Direction.EAST);
                SensorReading r0 = requireReading(runtime, legacy);
                if (r0.value() != 0L || r0.max() != 0L) {
                    throw new GameTestAssertException("initial reading not ZERO for " + legacy
                            + " value=" + r0.value() + " max=" + r0.max());
                }
                runtimes.add(runtime);
            }
            assertEastMissing(level, eastPos);

            final int[] tick = {0};
            helper.startSequence()
                .thenExecuteFor(45, () -> {
                    int idx = tick[0]++;
                    for (int i = 0; i < runtimes.size(); i++) {
                        SensorRuntime runtime = runtimes.get(i);
                        runtime.tick(level, origin, Direction.EAST);
                        SensorReading reading = requireReading(runtime, CONTAINER_CLASSES[i]);
                        if (reading.value() != 0L || reading.max() != 0L) {
                            throw new GameTestAssertException("non-ZERO reading at idx=" + idx
                                    + " kind=" + CONTAINER_CLASSES[i]
                                    + " value=" + reading.value() + " max=" + reading.max());
                        }
                    }
                    assertEastMissing(level, eastPos);
                })
                .thenSucceed();
        } catch (RuntimeException | Error e) {
            restore(level, owned);
            throw e;
        }
    }

    private static SensorReading requireReading(SensorRuntime runtime, String legacy) {
        Optional<SensorReading> reading = runtime.lastReading();
        if (reading.isEmpty()) {
            throw new GameTestAssertException("no reading surfaced for " + legacy);
        }
        return reading.get();
    }

    private static void assertEastMissing(ServerLevel level, ChunkPos east) {
        if (level.getChunkSource().getChunkNow(east.x, east.z) != null) {
            throw new GameTestAssertException("Expected east chunk to be missing but it was loaded");
        }
        try {
            ServerChunkCache cache = level.getChunkSource();
            Field dmField = ServerChunkCache.class.getDeclaredField("distanceManager");
            dmField.setAccessible(true);
            DistanceManager dm = (DistanceManager) dmField.get(cache);
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(dm);
            SortedArraySet<Ticket<?>> set = tickets.get(east.toLong());
            if (set != null) {
                for (Ticket<?> ticket : set) {
                    if (ticket.getType() == TicketType.UNKNOWN) {
                        throw new GameTestAssertException("Unexpected ticket for missing east chunk");
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void restore(ServerLevel level, Owned owned) {
        if (owned == null || owned.cleaned) {
            return;
        }
        owned.cleaned = true;
        if (owned.ticketAdded) {
            level.getChunkSource().removeRegionTicket(B04_SENSOR_TICKET_TYPE, owned.ownerChunk, 0, owned.ownerChunk);
        }
    }

    private static final class Owned {
        final ChunkPos ownerChunk;
        boolean ticketAdded;
        boolean cleaned;

        Owned(ChunkPos ownerChunk) {
            this.ownerChunk = ownerChunk;
        }
    }
}
