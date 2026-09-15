// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingPhase;
import org.junit.jupiter.api.Test;

/** H03 S2: generic machine_state channel — property, update tag, and consumer wiring. */
class MachineVisualStateChannelTest {
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void serializedNameRoundTripsAndUnknownValuesFallBackToIdle() {
        for (MachineVisualState state : MachineVisualState.values()) {
            assertSame(state, MachineVisualState.parse(state.getSerializedName()));
        }
        assertSame(MachineVisualState.IDLE, MachineVisualState.parse("processing"));
        assertSame(MachineVisualState.IDLE, MachineVisualState.parse(""));
    }

    @Test
    void processingPhasesProjectToIdleAndActive() {
        assertSame(MachineVisualState.IDLE, MachineVisualState.fromProcessing(ProcessingPhase.IDLE));
        assertSame(MachineVisualState.ACTIVE, MachineVisualState.fromProcessing(ProcessingPhase.PROCESSING));
        assertSame(MachineVisualState.ACTIVE, MachineVisualState.fromProcessing(ProcessingPhase.AWAITING_COMPLETION));
        assertSame(MachineVisualState.ACTIVE, MachineVisualState.fromProcessing(ProcessingPhase.OUTPUT_BLOCKED));
    }

    @Test
    void machineBlockExposesMachineStatePropertyWithIdleDefault() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BASIC_PROCESSING).get(0);
        MachineBlock block = machineBlock(entry);
        BlockState defaultState = block.defaultBlockState();
        assertTrue(defaultState.hasProperty(MachineBlock.VISUAL_STATE), "catalog machine blocks must declare machine_state");
        assertSame(MachineVisualState.IDLE, defaultState.getValue(MachineBlock.VISUAL_STATE));
        // The channel is writable, so a texture batch can emit machine_state= variants.
        BlockState active = defaultState.setValue(MachineBlock.VISUAL_STATE, MachineVisualState.ACTIVE);
        assertSame(MachineVisualState.ACTIVE, active.getValue(MachineBlock.VISUAL_STATE));
    }

    @Test
    void basicProcessingConsumerDefaultsToIdleBeforeAnyWork() {
        MachineBlockEntity entity = entity(MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BASIC_PROCESSING).get(0));
        assertSame(MachineVisualState.IDLE, entity.visualState());
    }

    @Test
    void declaredVisualStateSourceIsAuthoritativeOnServerAndSyncsThroughUpdateTag() {
        MachineBlockEntity server = entity(basicProcessingEntry());
        server.setVisualStateSource(() -> MachineVisualState.ACTIVE);
        assertSame(MachineVisualState.ACTIVE, server.visualState());

        CompoundTag tag = server.getUpdateTag(REGISTRIES);
        assertEquals("active", tag.getString("gt6modern_visual_state"));

        MachineBlockEntity client = entity(basicProcessingEntry());
        client.handleUpdateTag(tag, REGISTRIES);
        // Client shells mirror the synced value without re-computing.
        assertSame(MachineVisualState.ACTIVE, client.synchronizedVisualState());

        client.handleUpdateTag(new CompoundTag(), REGISTRIES);
        assertSame(MachineVisualState.IDLE, client.synchronizedVisualState(), "missing payload must fall back to the static layer");
    }

    @Test
    void corruptVisualStatePayloadFallsBackToIdleInsteadOfFailing() {
        MachineBlockEntity client = entity(basicProcessingEntry());
        CompoundTag corrupt = new CompoundTag();
        corrupt.putString("gt6modern_visual_state", "not-a-state");
        client.handleUpdateTag(corrupt, REGISTRIES);
        assertSame(MachineVisualState.IDLE, client.synchronizedVisualState());
    }

    private static MachineCatalogEntry basicProcessingEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).get(0);
    }

    /** A registered catalog machine block, proving the property lives on real content. */
    private static MachineBlock machineBlock(MachineCatalogEntry entry) {
        return (MachineBlock) org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
            .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()))
            .get();
    }

    private static MachineBlockEntity entity(MachineCatalogEntry entry) {
        return new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(),
            entry
        );
    }
}
