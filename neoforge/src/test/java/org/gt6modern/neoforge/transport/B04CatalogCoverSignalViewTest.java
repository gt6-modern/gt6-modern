// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Verifies that registered transport blocks expose cover and native redstone
 * signals on all six physical faces through the real {@link BlockState}
 * signal methods, using actual registered block states and the actual
 * catalog transport block entity alongside a plain map-backed
 * {@link BlockGetter} that only stores data (no mocked outputs).
 *
 * <p>This test deliberately does not exercise the private loaded-signal view
 * wrapper; every assertion goes through the public {@code BlockState} signal
 * queries with a real runtime load seeded through a schema-1 {@link CompoundTag}.
 */
class B04CatalogCoverSignalViewTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final BlockPos POS = new BlockPos(3, 64, 3);

    private static CatalogTransportBlock block(String path) {
        return (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.parse("gt6modern:transport/" + path))
                .get();
    }

    private static SideAttachment emitter7Strong() {
        return Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                .withConfiguration(AttachmentFields.of("strong", "1"))
                .withState(AttachmentFields.of("signal", "7"));
    }

    private static void seedCommitted(CatalogTransportBlockEntity be, int mode, long raw, int received) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("legacy_id", be.definition().legacyId());
        tag.putInt("mode", mode);
        tag.putLong("raw", raw);
        tag.putInt("received", received);
        be.redstoneRuntime().load(tag);
    }

    private static int weak(BlockState state, BlockGetter view, Direction query) {
        return state.getSignal(view, POS, query);
    }

    private static int strong(BlockState state, BlockGetter view, Direction query) {
        return state.getDirectSignal(view, POS, query);
    }

    @Test
    void registeredElectricCableEmitterOnlyExposesStrongSevenOnPhysicalFaceOnly() {
        CatalogTransportBlock cable = block("electric_cable/28066");
        for (Direction physical : Direction.values()) {
            BlockState state = cable.defaultBlockState();
            CatalogTransportBlockEntity be =
                    new CatalogTransportBlockEntity(POS, state);
            be.attachments().install(AttachmentDirections.attachmentSide(physical), emitter7Strong());

            SingleBeLevel view = new SingleBeLevel()
                    .put(POS, state, be);
            for (Direction d : Direction.values()) {
                view.put(POS.relative(d),
                        Blocks.STONE.defaultBlockState(), null);
            }

            assertEquals(7, weak(state, view, physical.getOpposite()),
                    "weak signal on physical face " + physical);
            assertEquals(7, strong(state, view, physical.getOpposite()),
                    "strong signal on physical face " + physical);
            assertEquals(0, weak(state, view, physical),
                    "weak signal on opposite face of " + physical);
            assertEquals(0, strong(state, view, physical),
                    "strong signal on opposite face of " + physical);
        }
    }

    @Test
    void registeredRedstoneWireNativeMaximumSurvivesCoverOnBothSides() {
        CatalogTransportBlock wire = block("redstone_wire/27000");
        long raw = 15L * Integer.MAX_VALUE;
        for (Direction physical : Direction.values()) {
            BlockState state = wire.defaultBlockState();
            CatalogTransportBlockEntity be =
                    new CatalogTransportBlockEntity(POS, state);
            seedCommitted(be, 0, raw, -1);
            be.attachments().install(AttachmentDirections.attachmentSide(physical), emitter7Strong());

            SingleBeLevel view = new SingleBeLevel()
                    .put(POS, state, be);
            for (Direction d : Direction.values()) {
                view.put(POS.relative(d),
                        Blocks.STONE.defaultBlockState(), null);
            }

            assertEquals(14, weak(state, view, physical.getOpposite()),
                    "weak on physical face " + physical);
            assertEquals(14, strong(state, view, physical.getOpposite()),
                    "strong on physical face " + physical);
            assertEquals(14, weak(state, view, physical),
                    "weak on opposite face of " + physical);
            assertEquals(14, strong(state, view, physical),
                    "strong on opposite face of " + physical);
        }
    }

    @Test
    void registeredRedstoneWireCoverOnOppositeLeavesReceivedFaceClear() {
        CatalogTransportBlock wire = block("redstone_wire/27000");
        long raw = 15L * Integer.MAX_VALUE;
        for (Direction physical : Direction.values()) {
            BlockState state = wire.defaultBlockState();
            CatalogTransportBlockEntity be =
                    new CatalogTransportBlockEntity(POS, state);
            seedCommitted(be, 0, raw, physical.ordinal());
            be.attachments().install(
                    AttachmentDirections.attachmentSide(physical.getOpposite()),
                    emitter7Strong());

            SingleBeLevel view = new SingleBeLevel()
                    .put(POS, state, be);
            for (Direction d : Direction.values()) {
                view.put(POS.relative(d),
                        Blocks.STONE.defaultBlockState(), null);
            }

            assertEquals(0, weak(state, view, physical.getOpposite()),
                    "weak on received face " + physical);
            assertEquals(0, strong(state, view, physical.getOpposite()),
                    "strong on received face " + physical);
            assertEquals(14, weak(state, view, physical),
                    "weak on cover face " + physical.getOpposite());
            assertEquals(14, strong(state, view, physical),
                    "strong on cover face " + physical.getOpposite());

            assertEquals(0, be.redstoneRuntime().outputSignal(view, physical),
                    "runtime output toward received face " + physical);
        }
    }

    /** Plain map-backed BlockGetter storing real BlockStates without outputs. */
    private static final class SingleBeLevel implements BlockGetter {
        private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
        private final Map<BlockPos, BlockState> states = new HashMap<>();

        SingleBeLevel put(BlockPos pos, BlockState state, BlockEntity be) {
            states.put(pos, state);
            if (be != null) {
                blockEntities.put(pos, be);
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
