// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.transport.TransportEdge;
import org.gt6modern.core.transport.TransportNodeId;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Pure adapter-level contracts for the B04 item-pipe boundary fixes. Exercises the
 * real transport hosts and the pure {@link TransportLevelGraph} without a live level.
 */
class B04ItemPipeBoundaryTest {

    private static CatalogTransportBlockEntity catalog(BlockPos pos, int id) {
        CatalogTransportBlock block = (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks()
            .get(net.minecraft.resources.ResourceLocation.parse(
                "gt6modern:transport/item_pipe/" + id)).get();
        return new CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static BrassItemPipeBlockEntity brass(BlockPos pos) {
        return new BrassItemPipeBlockEntity(
            Gt6BlockEntities.BRASS_ITEM_PIPE.get(), pos, brassState());
    }

    private static BlockState brassState() {
        return Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();
    }

    private static BronzeFluidPipeBlockEntity bronze(BlockPos pos) {
        return new BronzeFluidPipeBlockEntity(
            Gt6BlockEntities.BRONZE_FLUID_PIPE.get(), pos,
            Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
    }

    @Test
    void itemPipeRequirementDiscriminatesLanes() {
        CatalogTransportBlockEntity item = catalog(BlockPos.ZERO, 25002);
        CatalogTransportBlockEntity item2 = catalog(new BlockPos(1, 0, 0), 25003);
        BrassItemPipeBlockEntity brassPipe = brass(new BlockPos(2, 0, 0));
        BronzeFluidPipeBlockEntity fluid = bronze(new BlockPos(3, 0, 0));

        assertTrue(item.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE));
        assertTrue(item2.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE));
        assertTrue(brassPipe.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE));
        assertFalse(fluid.supportsAttachment(AttachmentHostRequirement.ITEM_PIPE));
        assertTrue(fluid.supportsAttachment(AttachmentHostRequirement.FLUID));
    }

    @Test
    void crossLaneMutualDenialAcrossSixFaces() {
        CatalogTransportBlockEntity item = catalog(BlockPos.ZERO, 25002);
        BrassItemPipeBlockEntity brassPipe = brass(new BlockPos(1, 0, 0));

        for (Direction face : Direction.values()) {
            assertFalse(item.canConnectTransport(face, brassPipe),
                "catalog must reject brass on face " + face);
            assertFalse(brassPipe.canConnectTransport(face.getOpposite(), item),
                "brass must reject catalog on face " + face);
        }

        assertFalse(item.canConnectTransport(null, brassPipe));
        assertFalse(brassPipe.canConnectTransport(null, item));
        assertFalse(item.canConnectTransport(Direction.NORTH, null));
        assertFalse(brassPipe.canConnectTransport(Direction.SOUTH, null));
    }

    @Test
    void sameLaneAcceptanceCatalogBrassBronzeAcrossSixFaces() {
        for (Direction face : Direction.values()) {
            CatalogTransportBlockEntity c1 = catalog(BlockPos.ZERO, 25002);
            CatalogTransportBlockEntity c2 =
                catalog(BlockPos.ZERO.relative(face), 25003);
            assertTrue(c1.canConnectTransport(face, c2),
                "catalog/catalog denied on face " + face);
            assertTrue(c2.canConnectTransport(face.getOpposite(), c1),
                "catalog/catalog reverse denied on face " + face);

            BrassItemPipeBlockEntity b1 = brass(BlockPos.ZERO);
            BrassItemPipeBlockEntity b2 = brass(BlockPos.ZERO.relative(face));
            assertTrue(b1.canConnectTransport(face, b2),
                "brass/brass denied on face " + face);
            assertTrue(b2.canConnectTransport(face.getOpposite(), b1),
                "brass/brass reverse denied on face " + face);

            BronzeFluidPipeBlockEntity f1 = bronze(BlockPos.ZERO);
            BronzeFluidPipeBlockEntity f2 = bronze(BlockPos.ZERO.relative(face));
            assertTrue(f1.canConnectTransport(face, f2),
                "bronze/bronze denied on face " + face);
            assertTrue(f2.canConnectTransport(face.getOpposite(), f1),
                "bronze/bronze reverse denied on face " + face);
        }
    }

    @Test
    void brassToBronzeDeniedAndBronzeToBronzeAccepted() {
        BrassItemPipeBlockEntity brassPipe = brass(BlockPos.ZERO);
        BronzeFluidPipeBlockEntity fluid = bronze(new BlockPos(1, 0, 0));
        assertFalse(brassPipe.canConnectTransport(Direction.EAST, fluid));
        assertFalse(fluid.canConnectTransport(Direction.WEST, brassPipe));

        BronzeFluidPipeBlockEntity other = bronze(new BlockPos(1, 0, 0));
        assertTrue(fluid.canConnectTransport(Direction.EAST, other));
    }

    @Test
    void graphMixedLaneDisconnectedBothInsertionOrders() {
        for (Direction face : Direction.values()) {
            runMixedGraph(false, face);
            runMixedGraph(true, face);
        }
    }

    private static void runMixedGraph(boolean brassFirst, Direction face) {
        TransportLevelGraph graph = new TransportLevelGraph("minecraft:overworld");
        BlockPos aPos = BlockPos.ZERO;
        BlockPos bPos = BlockPos.ZERO.relative(face);
        CatalogTransportBlockEntity catalogHost = catalog(aPos, 25002);
        BrassItemPipeBlockEntity brassHost = brass(bPos);

        if (brassFirst) {
            graph.place(bPos, brassHost);
            graph.place(aPos, catalogHost);
        } else {
            graph.place(aPos, catalogHost);
            graph.place(bPos, brassHost);
        }
        assertEquals(2, graph.nodeCount());
        TransportNodeId a = graph.nodeIdAt(aPos);
        TransportNodeId b = graph.nodeIdAt(bPos);
        assertFalse(graph.edges().contains(TransportEdge.between(a, b)),
            "mixed lanes must not connect on face " + face);

        graph.place(bPos, catalog(bPos, 25003));
        assertTrue(graph.edges().contains(TransportEdge.between(a, b)),
            "same lane must connect on face " + face);

        graph.remove(bPos);
        assertEquals(1, graph.nodeCount());
        assertFalse(graph.edges().contains(TransportEdge.between(a, b)));

        graph.place(bPos, brass(bPos));
        assertFalse(graph.edges().contains(TransportEdge.between(a, b)));
    }

    @Test
    void graphSameLaneConnectedAllPositivePairsBothOrders() {
        for (Direction face : Direction.values()) {
            BlockPos aPos = BlockPos.ZERO;
            BlockPos bPos = aPos.relative(face);
            TransportNodeHost[][] pairs = {
                {catalog(aPos, 25002), catalog(bPos, 25003)},
                {brass(aPos), brass(bPos)},
                {bronze(aPos), bronze(bPos)}
            };
            for (TransportNodeHost[] pair : pairs) {
                for (boolean reverse : new boolean[] {false, true}) {
                    TransportLevelGraph graph = new TransportLevelGraph("minecraft:overworld");
                    if (reverse) {
                        graph.place(bPos, pair[1]);
                        graph.place(aPos, pair[0]);
                    } else {
                        graph.place(aPos, pair[0]);
                        graph.place(bPos, pair[1]);
                    }
                    assertEquals(2, graph.nodeCount());
                    TransportNodeId a = graph.nodeIdAt(aPos);
                    TransportNodeId b = graph.nodeIdAt(bPos);
                    assertTrue(graph.edges().contains(TransportEdge.between(a, b)),
                        "same lane must connect on face " + face + " reverse=" + reverse);
                }
            }
        }
    }

    @Test
    void installedFilterBlocksThenRemoveRestoresSameLaneTopology() {
        for (Direction face : Direction.values()) {
            filterRoundTrip(catalog(BlockPos.ZERO, 25002),
                catalog(BlockPos.ZERO.relative(face), 25003), face);
            filterRoundTrip(brass(BlockPos.ZERO), brass(BlockPos.ZERO.relative(face)), face);
        }
    }

    private static void filterRoundTrip(
        TransportNodeHost aHost, TransportNodeHost bHost, Direction face) {
        TransportLevelGraph graph = new TransportLevelGraph("minecraft:overworld");
        BlockPos aPos = BlockPos.ZERO;
        BlockPos bPos = BlockPos.ZERO.relative(face);
        graph.place(aPos, aHost);
        graph.place(bPos, bHost);
        TransportNodeId a = graph.nodeIdAt(aPos);
        TransportNodeId b = graph.nodeIdAt(bPos);
        assertTrue(graph.edges().contains(TransportEdge.between(a, b)));

        SideAttachmentHost sideHost = (SideAttachmentHost) aHost;
        sideHost.attachments().install(
            AttachmentDirections.attachmentSide(face),
            Gt6Attachments.ITEM_FILTER.defaultAttachment());
        assertFalse(sideHost.attachments().accessPolicy(
            AttachmentDirections.attachmentSide(face)).allowsConnection());
        graph.neighborChanged(aPos);
        assertFalse(graph.edges().contains(TransportEdge.between(a, b)),
            "installed filter must block same-lane topology on face " + face);

        sideHost.attachments().remove(AttachmentDirections.attachmentSide(face));
        graph.neighborChanged(aPos);
        assertTrue(graph.edges().contains(TransportEdge.between(a, b)),
            "removing filter must restore same-lane topology on face " + face);
    }
}
