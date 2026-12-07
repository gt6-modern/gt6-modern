// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyConductionResult;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S5: the per-tick budget is restored by the host's own tick path.
 *
 * <p>Complementary to core's {@code BoundedPerTickTransferConservationTest}, which proves a single
 * tick never exceeds the budget while actively calling {@code beginTick()} itself. This test instead
 * drives the real production host tick ({@link CatalogTransportBlockEntity#serverTick}) and proves
 * the budget is <em>restored between</em> ticks, so two consecutive ticks each get the full
 * allowance. Short-circuiting the reset inside the host tick leaves the counter accumulated and the
 * second tick's allowance collapses to zero, which fails here.
 *
 * <p>The node under test carries no attachments, which is also what makes the tick callable without
 * a level: {@code serverTick} only reaches the level through the attachment refresh callback, and
 * the attachment change path is itself guarded with {@code level == null}
 * ({@code CatalogTransportBlockEntity.attachmentChanged}). The tick's level-dependent
 * connection-refresh side is therefore outside this test's reach.
 */
class CatalogTransportTickBudgetResetTest {
    @Test
    void consecutiveItemPipeTicksEachGetTheFullBudget() {
        CatalogTransportBlockEntity entity = node(TransportKind.ITEM_PIPE);
        BlockState state = entity.getBlockState();
        long budget = entity.definition().capacity();
        assertTrue(budget > 0, "an item pipe must declare a positive per-tick capacity");

        hostTick(entity, state);
        assertEquals(budget, entity.reserve(budget, false).acceptedUnits());
        assertEquals(0, entity.reserve(1, false).acceptedUnits(),
            "one tick must not hand out more than its budget");

        hostTick(entity, state);
        assertEquals(budget, entity.reserve(budget, false).acceptedUnits(),
            "the second tick must start with the full budget again");
    }

    @Test
    void consecutiveEnergyTicksEachGetTheFullPacketBudget() {
        CatalogTransportBlockEntity entity = node(TransportKind.ELECTRIC_CABLE);
        BlockState state = entity.getBlockState();
        long bandwidth = entity.definition().bandwidth();
        long packetSize = probePacketSize(entity.definition());
        assertTrue(packetSize > entity.definition().perSegmentLoss(),
            "the probe packet must survive the per-segment loss to be measurable");

        hostTick(entity, state);
        var first = transfer(entity, packetSize, bandwidth);
        assertTrue(first.output().isPresent(), "the first tick must accept a full packet budget");
        assertEquals(bandwidth, first.packetsThisTick());

        hostTick(entity, state);
        var second = transfer(entity, packetSize, bandwidth);
        assertTrue(second.output().isPresent(), "the second tick must start with the full packet budget again");
        assertEquals(bandwidth, second.packetsThisTick());
    }

    private static EnergyConductionResult transfer(CatalogTransportBlockEntity entity, long size,
            long count) {
        return entity.transferEnergy(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, size, count), false);
    }

    /** Drives the production host tick; see the class javadoc for why no level is needed. */
    private static void hostTick(CatalogTransportBlockEntity entity, BlockState state) {
        for (AttachmentSide side : AttachmentSide.values()) {
            assertTrue(entity.attachments().attachment(side).isEmpty(),
                "the tick below is only level-free while the node has no attachments");
        }
        CatalogTransportBlockEntity.serverTick(null, BlockPos.ZERO, state, entity);
    }

    private static CatalogTransportBlockEntity node(TransportKind kind) {
        CatalogTransportBlock block = Gt6Blocks.catalogTransportBlocks().values().stream()
            .map(supplier -> (CatalogTransportBlock) supplier.get())
            .filter(candidate -> candidate.definition().kind() == kind)
            .filter(candidate -> kind != TransportKind.ELECTRIC_CABLE
                || probePacketSize(candidate.definition())
                    > candidate.definition().perSegmentLoss())
            .findFirst().orElseThrow();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static long probePacketSize(TransportCatalogEntry definition) {
        return Math.min(definition.maximumPacketSize(), definition.bandwidth());
    }
}
