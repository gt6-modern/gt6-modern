// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.AttachmentResourceIds;
import org.junit.jupiter.api.Test;

class BrassItemPipeBlockEntityTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void progressReadsTransferCountWindowWithoutMutatingSavedState() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.itemHandler(null).insertItem(0, new ItemStack(Items.COPPER_INGOT, 32), false);
        assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(0, 64),
            pipe.progressSensorReading(40));
        pipe.incrementTransferCounter(40);
        CompoundTag before = pipe.savePipeData(REGISTRIES);
        for (long time : new long[] {40, 59, 40}) {
            assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(64, 64),
                pipe.progressSensorReading(time));
        }
        assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(0, 64),
            pipe.progressSensorReading(60));
        assertEquals(before, pipe.savePipeData(REGISTRIES),
            "reading an expired window must not reset the real budget");
        assertEquals(32, pipe.itemHandler(null).getStackInSlot(0).getCount());
        assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(64, 64),
            pipe.progressSensorReading(40), "a projected read must not mutate the saved epoch");
    }

    @Test
    void progressRejectsFreshAndPreviouslyCountedQuarantinedOwnersUntilValidReplacement() {
        for (boolean previouslyCounted : new boolean[] {false, true}) {
            // Recovery stages a real Brass owner, so its block state must match that registered type.
            BrassItemPipeBlockEntity pipe = new BrassItemPipeBlockEntity(BlockPos.ZERO,
                org.gt6modern.neoforge.registration.Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
            if (previouslyCounted) pipe.incrementTransferCounter(40);
            CompoundTag valid = new CompoundTag();
            pipe.saveAdditional(valid, REGISTRIES);
            CompoundTag opaque = valid.copy();
            // The exact paid identity is retained inside an invalid attachment envelope.
            opaque.putString("gt6modern_attachments", "gt6modern:cover_retriever_item");
            pipe.loadAdditional(opaque, REGISTRIES);
            assertTrue(pipe.hasUnreadableRetrieverSnapshot());
            assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO, pipe.progressSensorReading(40));
            assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO, pipe.progressSensorReading(60));
            CompoundTag retained = new CompoundTag();
            pipe.saveAdditional(retained, REGISTRIES);
            assertEquals(opaque, retained, "progress reads must preserve the complete opaque snapshot");
            pipe.loadAdditional(valid, REGISTRIES);
            assertFalse(pipe.hasUnreadableRetrieverSnapshot());
            assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(previouslyCounted ? 64 : 0, 64),
                pipe.progressSensorReading(40));
            CompoundTag recovered = new CompoundTag();
            pipe.saveAdditional(recovered, REGISTRIES);
            assertEquals(valid, recovered, "valid replacement must restore the existing schema unchanged");
        }
    }

    @Test
    void progressRestoresExistingCounterWithoutChangingPersistenceSchema() {
        BrassItemPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.incrementTransferCounter(40);
        CompoundTag saved = original.savePipeData(REGISTRIES);
        BrassItemPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(saved, REGISTRIES);
        assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(64, 64),
            restored.progressSensorReading(59));
        assertEquals(new org.gt6modern.core.machine.sensor.SensorReading(0, 64),
            restored.progressSensorReading(60));
        assertEquals(saved, restored.savePipeData(REGISTRIES));
    }

    @Test
    void exposesPneumaticItemFamilyAndRejectsFluidPipeFamily() {
        BrassItemPipeBlockEntity first = pipe(BlockPos.ZERO);
        BrassItemPipeBlockEntity second = pipe(BlockPos.ZERO.east());
        BronzeFluidPipeBlockEntity fluid = new BronzeFluidPipeBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO.west(),
            Blocks.FURNACE.defaultBlockState()
        );

        assertEquals(StarterTransportTypes.BRASS_ITEM_PIPE, first.transportType());
        first.cycleSideConfiguration(Direction.EAST);
        assertTrue(first.canConnectTransport(Direction.EAST, second));
        assertFalse(first.canConnectTransport(Direction.WEST, fluid));

        first.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment()
        );
        first.attachments().install(
            AttachmentSide.EAST,
            Gt6Attachments.SHUTTER.defaultAttachment()
        );
        assertTrue(first.attachments().refreshHostState(side -> 0));
        assertFalse(first.canConnectTransport(Direction.EAST, second));
    }

    @Test
    void oneSlotAcceptsOnlyWhenEmptyAndSimulationDoesNotMutate() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        IItemHandler north = pipe.itemHandler(Direction.NORTH);
        ItemStack offered = new ItemStack(Items.COPPER_INGOT, 32);

        assertTrue(north.insertItem(0, offered, true).isEmpty());
        assertTrue(north.getStackInSlot(0).isEmpty());
        assertTrue(north.insertItem(0, offered, false).isEmpty());
        assertEquals(32, north.getStackInSlot(0).getCount());
        assertEquals(
            1,
            north.insertItem(0, new ItemStack(Items.COPPER_INGOT), false).getCount()
        );
        assertEquals(32, north.getStackInSlot(0).getCount());
    }

    @Test
    void everyFaceCyclesIndependentLegacyInputAndOutputGates() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        for (Direction side : Direction.values()) {
            IItemHandler handler = pipe.itemHandler(side);
            ItemStack offered = new ItemStack(Items.COPPER_INGOT, 1);

            assertTrue(handler.insertItem(0, offered, false).isEmpty());
            assertEquals(1, handler.extractItem(0, 1, false).getCount());

            pipe.cycleSideConfiguration(side); // input-only: output disabled
            assertEquals(0, pipe.disabledInputs());
            assertEquals(sideMask(side), pipe.disabledOutputs());
            assertTrue(handler.insertItem(0, offered, false).isEmpty());
            assertTrue(handler.extractItem(0, 1, false).isEmpty());
            assertEquals(1, pipe.itemHandler(null).getStackInSlot(0).getCount());
            assertEquals(1, pipe.itemHandler(null).extractItem(0, 1, false).getCount());

            pipe.cycleSideConfiguration(side); // output-only: input disabled
            assertEquals(sideMask(side), pipe.disabledInputs());
            assertEquals(0, pipe.disabledOutputs());
            assertEquals(1, handler.insertItem(0, offered, false).getCount());
            pipe.itemHandler(null).insertItem(0, offered, false);
            assertEquals(1, handler.extractItem(0, 1, false).getCount());

            pipe.cycleSideConfiguration(side); // closed
            assertEquals(sideMask(side), pipe.disabledInputs());
            assertEquals(sideMask(side), pipe.disabledOutputs());
            assertEquals(1, handler.insertItem(0, offered, false).getCount());
            assertTrue(handler.extractItem(0, 1, false).isEmpty());

            pipe.cycleSideConfiguration(side); // open
            assertEquals(0, pipe.disabledInputs());
            assertEquals(0, pipe.disabledOutputs());
            assertTrue(handler.extractItem(0, 1, false).isEmpty());
        }
    }

    @Test
    void sideConfigurationsRemainIndependentAcrossFaces() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);

        pipe.cycleSideConfiguration(Direction.NORTH);
        pipe.cycleSideConfiguration(Direction.EAST);
        pipe.cycleSideConfiguration(Direction.EAST);

        assertEquals(sideMask(Direction.EAST), pipe.disabledInputs());
        assertEquals(sideMask(Direction.NORTH), pipe.disabledOutputs());
    }

    @Test
    void sideInteractionPrioritizesAttachmentsRefusesPipesAndIsServerAuthoritative() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        BlockHitResult north = hit(Direction.NORTH);

        SideInteractionAccess cover = access(InteractionResult.CONSUME, false, pipe);
        assertEquals(
            InteractionResult.CONSUME,
            BrassItemPipeBlock.useWithoutItem(BlockPos.ZERO, north, cover)
        );
        assertEquals(1, cover.attachmentCalls);
        assertTrue(cover.lookups.isEmpty());
        assertEquals(0, pipe.disabledInputs());
        assertEquals(0, pipe.disabledOutputs());

        SideInteractionAccess adjacentPipe = access(InteractionResult.PASS, false, pipe);
        adjacentPipe.blockEntities.put(BlockPos.ZERO.north(), pipe(BlockPos.ZERO.north()));
        assertEquals(
            InteractionResult.PASS,
            BrassItemPipeBlock.useWithoutItem(BlockPos.ZERO, north, adjacentPipe)
        );
        assertEquals(List.of(BlockPos.ZERO, BlockPos.ZERO.north()), adjacentPipe.lookups);
        assertEquals(0, pipe.disabledOutputs());

        SideInteractionAccess client = access(InteractionResult.PASS, true, pipe);
        assertEquals(
            InteractionResult.SUCCESS,
            BrassItemPipeBlock.useWithoutItem(BlockPos.ZERO, north, client)
        );
        assertEquals(0, pipe.disabledOutputs());

        SideInteractionAccess server = access(InteractionResult.PASS, false, pipe);
        assertEquals(
            InteractionResult.SUCCESS,
            BrassItemPipeBlock.useWithoutItem(BlockPos.ZERO, north, server)
        );
        assertEquals(sideMask(Direction.NORTH), pipe.disabledOutputs());
    }

    @Test
    void activeEndpointEmissionHonorsAllModesAndOpenPathInvariants() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        ItemStackHandler destination = new ItemStackHandler(1);

        assertEquals(1, emitNorth(pipe, destination, null));
        assertEquals(1, destination.getStackInSlot(0).getCount());

        pipe.cycleSideConfiguration(Direction.NORTH); // input-only
        destination.setStackInSlot(0, ItemStack.EMPTY);
        assertEquals(0, emitNorth(pipe, destination, null));
        assertEquals(1, pipe.itemHandler(null).getStackInSlot(0).getCount());

        pipe.cycleSideConfiguration(Direction.NORTH); // output-only
        assertEquals(1, emitNorth(pipe, destination, null));

        pipe.cycleSideConfiguration(Direction.NORTH); // closed
        destination.setStackInSlot(0, ItemStack.EMPTY);
        assertEquals(0, emitNorth(pipe, destination, null));
        assertEquals(1, pipe.itemHandler(null).getStackInSlot(0).getCount());

        pipe.cycleSideConfiguration(Direction.NORTH); // open
        assertEquals(0, emitNorth(pipe, destination, Direction.NORTH));
        assertEquals(1, pipe.itemHandler(null).getStackInSlot(0).getCount());

        assertTrue(pipe.capacityAvailable(20));
        pipe.incrementTransferCounter(20);
        assertFalse(pipe.capacityAvailable(20));
        assertTrue(pipe.capacityAvailable(40));
    }

    @Test
    void itemAndRoutingCounterStateRoundTripWithoutDuplication() {
        BrassItemPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.cycleSideConfiguration(Direction.NORTH);
        original.cycleSideConfiguration(Direction.EAST);
        original.cycleSideConfiguration(Direction.EAST);
        original.itemHandler(Direction.UP).insertItem(
            0,
            new ItemStack(Items.IRON_INGOT, 17),
            false
        );
        original.incrementTransferCounter(40);

        CompoundTag saved = original.savePipeData(REGISTRIES);
        BrassItemPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(saved, REGISTRIES);

        assertEquals(17, restored.itemHandler(null).getStackInSlot(0).getCount());
        assertTrue(restored.itemHandler(null).getStackInSlot(0).is(Items.IRON_INGOT));
        assertEquals(sideMask(Direction.EAST), restored.disabledInputs());
        assertEquals(sideMask(Direction.NORTH), restored.disabledOutputs());
        assertEquals(Direction.UP, restored.receivedFrom());
        assertFalse(restored.capacityAvailable(40));
        assertTrue(restored.capacityAvailable(60));

        ItemStackHandler excludedDestination = new ItemStackHandler(1);
        assertEquals(
            0,
            restored.sendToAdjacentInventory(
                restored.itemHandler(null),
                restored.receivedFrom(),
                side -> side == Direction.UP ? excludedDestination : null
            )
        );
        assertEquals(17, restored.itemHandler(null).getStackInSlot(0).getCount());
    }

    @Test
    void schemaOneDefaultsBothDirectionMasksToOpen() {
        BrassItemPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.cycleSideConfiguration(Direction.NORTH);
        CompoundTag schemaOne = original.savePipeData(REGISTRIES);
        schemaOne.putInt("schema_version", 1);
        schemaOne.remove("disabled_inputs");
        schemaOne.remove("disabled_outputs");

        BrassItemPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(schemaOne, REGISTRIES);

        assertEquals(0, restored.disabledInputs());
        assertEquals(0, restored.disabledOutputs());
    }

    @Test
    void futureOrIncompleteStateFailsClosed() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.itemHandler(Direction.SOUTH).insertItem(
            0,
            new ItemStack(Items.GOLD_INGOT, 13),
            false
        );
        pipe.cycleSideConfiguration(Direction.NORTH);
        pipe.cycleSideConfiguration(Direction.EAST);
        pipe.cycleSideConfiguration(Direction.EAST);
        pipe.incrementTransferCounter(60);
        CompoundTag expected = pipe.savePipeData(REGISTRIES);

        CompoundTag future = malformedState(expected);
        future.putInt("schema_version", 3);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, future);

        CompoundTag incomplete = malformedState(expected);
        incomplete.remove("inventory");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, incomplete);

        CompoundTag invalidMask = malformedState(expected);
        invalidMask.putInt("disabled_inputs", 64);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, invalidMask);

        CompoundTag invalidOutputMask = malformedState(expected);
        invalidOutputMask.putInt("disabled_outputs", 64);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, invalidOutputMask);

        CompoundTag missingInputMask = malformedState(expected);
        missingInputMask.remove("disabled_inputs");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingInputMask);

        CompoundTag missingOutputMask = malformedState(expected);
        missingOutputMask.remove("disabled_outputs");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingOutputMask);

        CompoundTag invalidDirection = malformedState(expected);
        invalidDirection.putString("received_from", "diagonal");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, invalidDirection);

        CompoundTag wrongDirectionType = malformedState(expected);
        wrongDirectionType.putInt("received_from", Direction.NORTH.ordinal());
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, wrongDirectionType);

        CompoundTag missingCounterWindow = malformedState(expected);
        missingCounterWindow.remove("counter_window");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingCounterWindow);

        CompoundTag wrongCounterWindowType = malformedState(expected);
        wrongCounterWindowType.putInt("counter_window", 3);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, wrongCounterWindowType);

        CompoundTag missingTransfers = malformedState(expected);
        missingTransfers.remove("transfers");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingTransfers);

        CompoundTag wrongTransfersType = malformedState(expected);
        wrongTransfersType.putLong("transfers", 1L);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, wrongTransfersType);

        CompoundTag emptyInventory = malformedState(expected);
        emptyInventory.put("inventory", new CompoundTag());
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, emptyInventory);

        CompoundTag missingInventorySize = malformedState(expected);
        missingInventorySize.getCompound("inventory").remove("Size");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingInventorySize);

        CompoundTag wrongInventorySizeType = malformedState(expected);
        wrongInventorySizeType.getCompound("inventory").putString("Size", "one");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, wrongInventorySizeType);

        CompoundTag missingInventoryItems = malformedState(expected);
        missingInventoryItems.getCompound("inventory").remove("Items");
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, missingInventoryItems);

        CompoundTag wrongInventoryItemsType = malformedState(expected);
        wrongInventoryItemsType.getCompound("inventory").put("Items", new CompoundTag());
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, wrongInventoryItemsType);

        CompoundTag outOfRangeInventorySlot = malformedState(expected);
        ListTag outOfRangeItems = new ListTag();
        CompoundTag outOfRangeEntry = new CompoundTag();
        outOfRangeEntry.putInt("Slot", 1);
        outOfRangeItems.add(outOfRangeEntry);
        outOfRangeInventorySlot.getCompound("inventory").put("Items", outOfRangeItems);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, outOfRangeInventorySlot);

        CompoundTag unparseableInventoryEntry = malformedState(expected);
        ListTag unparseableItems = new ListTag();
        CompoundTag unparseableEntry = new CompoundTag();
        unparseableEntry.putInt("Slot", 0);
        unparseableEntry.putString("id", "gt6modern:not_an_item");
        unparseableItems.add(unparseableEntry);
        unparseableInventoryEntry.getCompound("inventory").put("Items", unparseableItems);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, unparseableInventoryEntry);

        CompoundTag negativeCounter = malformedState(expected);
        negativeCounter.putInt("transfers", -1);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, negativeCounter);

        CompoundTag excessCounter = malformedState(expected);
        excessCounter.putInt("transfers", 2);
        assertRejectedStateLeavesPipeUnchanged(pipe, expected, excessCounter);
    }

    private static void assertRejectedStateLeavesPipeUnchanged(
        BrassItemPipeBlockEntity pipe,
        CompoundTag expected,
        CompoundTag malformed
    ) {
        assertThrows(
            IllegalArgumentException.class,
            () -> pipe.loadPipeData(malformed, REGISTRIES)
        );
        assertEquals(expected, pipe.savePipeData(REGISTRIES));
        assertEquals(13, pipe.itemHandler(null).getStackInSlot(0).getCount());
        assertTrue(pipe.itemHandler(null).getStackInSlot(0).is(Items.GOLD_INGOT));
        assertEquals(Direction.SOUTH, pipe.receivedFrom());
        assertEquals(sideMask(Direction.EAST), pipe.disabledInputs());
        assertEquals(sideMask(Direction.NORTH), pipe.disabledOutputs());
        assertFalse(pipe.capacityAvailable(60));
    }

    private static CompoundTag malformedState(CompoundTag expected) {
        BrassItemPipeBlockEntity replacement = pipe(BlockPos.ZERO);
        replacement.itemHandler(null).insertItem(
            0,
            new ItemStack(Items.DIAMOND, 31),
            false
        );
        CompoundTag malformed = expected.copy();
        malformed.put(
            "inventory",
            replacement.savePipeData(REGISTRIES).getCompound("inventory").copy()
        );
        return malformed;
    }

    @Test
    void attachmentStatePersistsIndependentlyFromTheItemBuffer() {
        BrassItemPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
        );
        original.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(2, 9, false)
        );

        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        BrassItemPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadAdditional(saved, REGISTRIES);

        var attachment = restored.attachments().attachment(AttachmentSide.NORTH)
            .orElseThrow();
        assertEquals(8, Gt6Attachments.REDSTONE_EMITTER.weakSignal(attachment));
        assertTrue(restored.itemHandler(null).getStackInSlot(0).isEmpty());
    }

    @Test
    void itemFilterAppliesPerResourceWithoutJoiningThroughItsFace() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment()
        );
        pipe.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.configure(
                AttachmentResourceIds.item(new ItemStack(Items.IRON_INGOT)),
                0,
                0,
                false
            )
        );

        IItemHandler north = pipe.itemHandler(Direction.NORTH);
        assertEquals(
            4,
            north.insertItem(0, new ItemStack(Items.GOLD_INGOT, 4), false).getCount()
        );
        assertTrue(north.getStackInSlot(0).isEmpty());
        assertTrue(north.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty());
        assertFalse(pipe.canConnectTransport(
            Direction.NORTH,
            pipe(BlockPos.ZERO.north())
        ));

        pipe.attachments().install(
            AttachmentSide.SOUTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment()
        );
        assertTrue(pipe.attachments().refreshHostState(side -> 0));
        assertTrue(north.extractItem(0, 4, false).isEmpty());
        assertTrue(pipe.attachments().refreshHostState(side -> 15));
        assertEquals(4, north.extractItem(0, 4, true).getCount());

        pipe.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(0, 0, false)
        );
        assertTrue(north.extractItem(0, 4, false).isEmpty());
    }

    @Test
    void controllerAndShutterGateTopologyAndItemsWithoutLoss() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        pipe.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment()
        );
        pipe.attachments().install(
            AttachmentSide.EAST,
            Gt6Attachments.SHUTTER.defaultAttachment()
        );
        IItemHandler east = pipe.itemHandler(Direction.EAST);
        ItemStack offered = new ItemStack(Items.IRON_INGOT, 7);

        assertTrue(pipe.attachments().refreshHostState(side -> 0));
        ItemStack blocked = east.insertItem(0, offered, false);
        assertEquals(7, blocked.getCount());
        assertTrue(east.getStackInSlot(0).isEmpty());
        assertFalse(pipe.canConnectTransport(Direction.EAST, pipe(BlockPos.ZERO.east())));

        assertTrue(pipe.attachments().refreshHostState(side -> 15));
        assertTrue(east.insertItem(0, blocked, false).isEmpty());
        assertEquals(7, east.getStackInSlot(0).getCount());
        assertTrue(pipe.canConnectTransport(Direction.EAST, pipe(BlockPos.ZERO.east())));

        pipe.attachments().interact(
            AttachmentSide.EAST,
            AttachmentInteraction.use(0, 0, false)
        );
        assertTrue(east.extractItem(0, 7, false).isEmpty());
        assertEquals(7, east.getStackInSlot(0).getCount());
    }

    private static int emitNorth(
        BrassItemPipeBlockEntity pipe,
        ItemStackHandler destination,
        Direction excludedSide
    ) {
        if (pipe.itemHandler(null).getStackInSlot(0).isEmpty()) {
            pipe.itemHandler(null).insertItem(
                0,
                new ItemStack(Items.COPPER_INGOT),
                false
            );
        }
        return pipe.sendToAdjacentInventory(
            pipe.itemHandler(null),
            excludedSide,
            side -> side == Direction.NORTH ? destination : null
        );
    }

    private static BlockHitResult hit(Direction side) {
        return new BlockHitResult(Vec3.ZERO, side, BlockPos.ZERO, false);
    }

    private static SideInteractionAccess access(
        InteractionResult attachmentResult,
        boolean clientSide,
        BrassItemPipeBlockEntity pipe
    ) {
        SideInteractionAccess access = new SideInteractionAccess(attachmentResult, clientSide);
        access.blockEntities.put(BlockPos.ZERO, pipe);
        return access;
    }

    private static final class SideInteractionAccess
            implements BrassItemPipeBlock.SideConfigurationInteractionAccess {
        private final InteractionResult attachmentResult;
        private final boolean clientSide;
        private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
        private final List<BlockPos> lookups = new ArrayList<>();
        private int attachmentCalls;

        private SideInteractionAccess(InteractionResult attachmentResult, boolean clientSide) {
            this.attachmentResult = attachmentResult;
            this.clientSide = clientSide;
        }

        @Override
        public InteractionResult useSideAttachment() {
            attachmentCalls++;
            return attachmentResult;
        }

        @Override
        public BlockEntity blockEntityAt(BlockPos pos) {
            lookups.add(pos);
            return blockEntities.get(pos);
        }

        @Override
        public boolean isClientSide() {
            return clientSide;
        }
    }

    private static BrassItemPipeBlockEntity pipe(BlockPos position) {
        return new BrassItemPipeBlockEntity(
            BlockEntityType.FURNACE,
            position,
            Blocks.FURNACE.defaultBlockState()
        );
    }

    private static int sideMask(Direction side) {
        return switch (side) {
            case DOWN -> 0b00_0001;
            case UP -> 0b00_0010;
            case NORTH -> 0b00_0100;
            case SOUTH -> 0b00_1000;
            case WEST -> 0b01_0000;
            case EAST -> 0b10_0000;
        };
    }

    @Test void craftingOldRecordAndOtherCoverSurviveTwoFreshOwnersWithContents() {
        var original = pipe(BlockPos.ZERO);
        var crafting = new org.gt6modern.core.attachment.SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
        assertTrue(original.itemHandler(null).insertItem(0, new ItemStack(Items.COPPER_INGOT, 17), false).isEmpty());
        original.attachments().install(AttachmentSide.NORTH, crafting);
        original.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var expected = original.attachments().savePersistent();
        var saved = new CompoundTag(); original.saveAdditional(saved, REGISTRIES);
        for (int generation = 0; generation < 2; generation++) {
            var fresh = pipe(BlockPos.ZERO); fresh.loadAdditional(saved, REGISTRIES);
            assertEquals(expected, fresh.attachments().savePersistent());
            assertEquals(17, fresh.itemHandler(null).getStackInSlot(0).getCount());
            var next = new CompoundTag(); fresh.saveAdditional(next, REGISTRIES); saved = next;
        }
    }

}
