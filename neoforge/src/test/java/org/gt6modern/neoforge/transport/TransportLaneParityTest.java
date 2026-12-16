// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * D159 parity ledger for the three transport lanes (catalog, Brass item pipe,
 * Bronze fluid pipe), narrowed to what this file actually asserts: the shared
 * block surface (the six connection properties, render shape, occlusion and
 * signal source), the base geometry of every connection mask at diameter 8, and
 * the cover strong-signal difference between the catalog lane and the two named
 * lanes on a non-{@code Level} {@link BlockGetter}. "same" entries lock the shared
 * surface; the one "different" entry carries its D159 reference, so converging
 * that behaviour means changing that assertion, not discovering it by accident.
 *
 * <p>Not covered by this ledger: capability-based connections, the Bronze
 * steam-engine front exception, and the Brass side-configuration loop (D159
 * items 1, 2 and 4). Do not read this file as complete coverage of D159.</p>
 */
class TransportLaneParityTest {
    private static final BlockPos POS = new BlockPos(2, 64, 2);
    /** The named lanes call {@code TransportConnectionGeometry.shape(state)}, diameter 8. */
    private static final int NAMED_LANE_DIAMETER = 8;

    private record Lane(String name, Block block) {}

    private static CatalogTransportBlock catalogBlock() {
        TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.diameterPixels() == NAMED_LANE_DIAMETER)
            .findFirst()
            .orElseThrow();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            entry.id().namespace(), entry.id().path());
        return (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks().get(id).get();
    }

    private static Lane catalog() {
        return new Lane("catalog", catalogBlock());
    }

    private static Lane brass() {
        return new Lane("brass", Gt6Blocks.BRASS_ITEM_PIPE.get());
    }

    private static Lane bronze() {
        return new Lane("bronze", Gt6Blocks.BRONZE_FLUID_PIPE.get());
    }

    private static Stream<Lane> lanes() {
        return Stream.of(catalog(), brass(), bronze());
    }

    private static BlockState withMask(Block block, int mask) {
        BlockState state = block.defaultBlockState();
        for (Direction direction : Direction.values()) {
            state = TransportConnectionGeometry.withConnection(
                state, direction, (mask & (1 << direction.ordinal())) != 0);
        }
        return state;
    }

    private static Set<String> propertyNames(BlockState state) {
        Set<String> names = new TreeSet<>();
        for (Property<?> property : state.getProperties()) {
            names.add(property.getName());
        }
        return names;
    }

    private static SideAttachment emitter7Strong() {
        return Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withConfiguration(AttachmentFields.of("strong", "1"))
            .withState(AttachmentFields.of("signal", "7"));
    }

    /** D159 shared surface: six connection booleans, expected same on all three lanes. */
    @ParameterizedTest
    @MethodSource("lanes")
    void declaresTheSameSixConnectionProperties(Lane lane) {
        Set<String> expected = Set.of("north", "south", "east", "west", "up", "down");
        assertEquals(expected, propertyNames(lane.block().defaultBlockState()), lane.name());
    }

    /** D159 shared surface: render shape, empty occlusion, signal-source flag. Expected same. */
    @ParameterizedTest
    @MethodSource("lanes")
    void renderShapeOcclusionAndSignalSourceAgree(Lane lane) {
        BlockState state = lane.block().defaultBlockState();
        assertEquals(RenderShape.MODEL, state.getRenderShape(), lane.name() + " render shape");
        assertTrue(state.getOcclusionShape(EmptyBlockGetter.INSTANCE, POS).isEmpty(),
            lane.name() + " occlusion shape");
        assertTrue(state.isSignalSource(), lane.name() + " isSignalSource");
    }

    /** D159 item 5: geometry for the same connection bitmask and diameter. Expected same. */
    @ParameterizedTest
    @MethodSource("lanes")
    void geometryMatchesTheCatalogLaneForEveryConnectionMask(Lane lane) {
        Block catalogBlock = catalogBlock();
        for (int mask = 0; mask < 64; mask++) {
            BlockState expected = withMask(catalogBlock, mask);
            BlockState actual = withMask(lane.block(), mask);
            String message = lane.name() + " mask " + mask;
            assertEquals(shape(expected.getShape(EmptyBlockGetter.INSTANCE, POS)),
                shape(actual.getShape(EmptyBlockGetter.INSTANCE, POS)), message + " outline");
            assertEquals(shape(expected.getCollisionShape(EmptyBlockGetter.INSTANCE, POS)),
                shape(actual.getCollisionShape(EmptyBlockGetter.INSTANCE, POS)), message + " collision");
        }
    }

    private static List<String> shape(VoxelShape shape) {
        return shape.toAabbs().stream().map(box -> box.toString()).toList();
    }

    /**
     * D159 item 3: expected different. The catalog lane resolves a cover's strong
     * signal from any {@link BlockGetter}; the two named lanes report 0 unless the
     * view is a {@code Level}. Neither lane has a strong signal that the other one
     * lacks in game (the block methods are called with a Level there) - this entry
     * records the contract difference so a convergence or a drift is visible.
     */
    @Test
    void coverStrongSignalDivergesOnANonLevelView() {
        Direction physical = Direction.NORTH;
        BlockState catalogState = catalogBlock().defaultBlockState();
        CatalogTransportBlockEntity catalogEntity = new CatalogTransportBlockEntity(POS, catalogState);
        catalogEntity.attachments().install(AttachmentDirections.attachmentSide(physical), emitter7Strong());

        SingleBeView view = new SingleBeView().put(POS, catalogState, catalogEntity);
        assertEquals(7, catalogState.getDirectSignal(view, POS, physical.getOpposite()),
            "catalog lane reads the cover strong signal from a non-Level view");

        for (Lane lane : List.of(brass(), bronze())) {
            BlockState state = lane.block().defaultBlockState();
            for (Direction direction : Direction.values()) {
                assertEquals(0, state.getDirectSignal(view, POS, direction),
                    lane.name() + " reports no strong signal on a non-Level view");
            }
        }
    }

    /** Plain map-backed {@link BlockGetter}; stores data only, no outputs. */
    private static final class SingleBeView implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();

        SingleBeView put(BlockPos pos, BlockState state, BlockEntity entity) {
            states.put(pos, state);
            if (entity != null) {
                blockEntities.put(pos, entity);
            }
            return this;
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return blockEntities.get(pos);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return states.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 320;
        }

        @Override
        public int getMinBuildHeight() {
            return -64;
        }
    }
}
