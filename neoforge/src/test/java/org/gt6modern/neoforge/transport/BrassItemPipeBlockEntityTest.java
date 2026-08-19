// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.items.IItemHandler;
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
    void exposesPneumaticItemFamilyAndRejectsFluidPipeFamily() {
        BrassItemPipeBlockEntity first = pipe(BlockPos.ZERO);
        BrassItemPipeBlockEntity second = pipe(BlockPos.ZERO.east());
        BronzeFluidPipeBlockEntity fluid = new BronzeFluidPipeBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO.west(),
            Blocks.FURNACE.defaultBlockState()
        );

        assertEquals(StarterTransportTypes.BRASS_ITEM_PIPE, first.transportType());
        assertTrue(first.canConnectTransport(Direction.EAST, second));
        assertFalse(first.canConnectTransport(Direction.WEST, fluid));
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
    void itemAndRoutingCounterStateRoundTripWithoutDuplication() {
        BrassItemPipeBlockEntity original = pipe(BlockPos.ZERO);
        original.itemHandler(Direction.UP).insertItem(
            0,
            new ItemStack(Items.IRON_INGOT, 17),
            false
        );

        CompoundTag saved = original.savePipeData(REGISTRIES);
        BrassItemPipeBlockEntity restored = pipe(BlockPos.ZERO);
        restored.loadPipeData(saved, REGISTRIES);

        assertEquals(17, restored.itemHandler(null).getStackInSlot(0).getCount());
        assertTrue(restored.itemHandler(null).getStackInSlot(0).is(Items.IRON_INGOT));
    }

    @Test
    void futureOrIncompleteStateFailsClosed() {
        BrassItemPipeBlockEntity pipe = pipe(BlockPos.ZERO);
        CompoundTag future = pipe.savePipeData(REGISTRIES);
        future.putInt("schema_version", 2);
        assertThrows(
            IllegalArgumentException.class,
            () -> pipe.loadPipeData(future, REGISTRIES)
        );

        CompoundTag incomplete = new CompoundTag();
        incomplete.putInt("schema_version", 1);
        assertThrows(
            IllegalArgumentException.class,
            () -> pipe.loadPipeData(incomplete, REGISTRIES)
        );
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

    private static BrassItemPipeBlockEntity pipe(BlockPos position) {
        return new BrassItemPipeBlockEntity(
            BlockEntityType.FURNACE,
            position,
            Blocks.FURNACE.defaultBlockState()
        );
    }
}
