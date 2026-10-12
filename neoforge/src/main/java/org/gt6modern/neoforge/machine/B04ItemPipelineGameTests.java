// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ItemPipelineTestSupport.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelineGameTests {
    @GameTest(template = TEMPLATE)
    public void itemEndpointDisconnectedQueriesNeverOwnOrExtractItems(GameTestHelper helper) {
        helper.setBlock(SOURCE, endpoint());
        for (Direction side : new Direction[]{null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            var handler = cap(helper, SOURCE, side);
            ItemStack offered = new ItemStack(Items.DIAMOND, 7);
            require(handler.getSlots() == 0 && handler.getStackInSlot(0).isEmpty() && handler.getSlotLimit(0) == 0,
                "Disconnected endpoint fabricated inventory information");
            require(!handler.isItemValid(0, offered), "Disconnected endpoint accepted validity");
            require(handler.insertItem(0, offered, false).getCount() == 7 && offered.getCount() == 7,
                "Disconnected endpoint consumed caller ownership");
            require(handler.extractItem(0, 64, false).isEmpty(), "Endpoint exposed extraction");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void oneItemSegmentConnectsEveryFacingAndEverySourceAccessSide(GameTestHelper helper) {
        for (Direction facing : Direction.values()) {
            var fixture = line(helper, facing, Blocks.CHEST.defaultBlockState());
            endpoint(helper, fixture.target()).setStopped(true);
            var chest = (ChestBlockEntity) helper.getBlockEntity(fixture.output());
            int count = 0;
            for (Direction side : new Direction[]{null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                var handler = cap(helper, fixture.source(), side);
                require(handler.getSlots() == 27, "One segment failed at endpoint facing " + facing + ", source side " + side);
                require(handler.insertItem(0, new ItemStack(Items.STONE), false).isEmpty(), "All-sided insertion failed");
                require(chest.getItem(0).getCount() == ++count, "Receiver stopped state incorrectly blocked incoming insertion");
                require(handler.extractItem(0, 1, false).isEmpty(), "Connected endpoint allowed extraction");
            }
            fixture.clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void itemPipelinePreservesComponentsSimulationCopiesAndExactRemainder(GameTestHelper helper) {
        var fixture = line(helper);
        var handler = cap(helper, fixture.source(), Direction.UP);
        var chest = (ChestBlockEntity) helper.getBlockEntity(fixture.output());
        CompoundTag data = new CompoundTag(); data.putShort("typed", (short) 9); data.putString("owner", "pipeline");
        ItemStack offered = new ItemStack(Items.IRON_INGOT, 4); offered.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        ItemStack before = offered.copy();
        chest.setItem(0, offered.copyWithCount(63));
        ItemStack simulated = handler.insertItem(0, offered, true);
        require(simulated.getCount() == 3 && ItemStack.isSameItemSameComponents(simulated, before), "Simulation changed exact remainder/components");
        require(chest.getItem(0).getCount() == 63 && offered.getCount() == 4, "Simulation mutated inventory or caller stack");
        ItemStack remainder = handler.insertItem(0, offered, false);
        require(remainder.getCount() == 3 && ItemStack.isSameItemSameComponents(remainder, before), "Partial insertion lost exact remainder/components");
        require(chest.getItem(0).getCount() == 64 && offered.getCount() == 4
            && ItemStack.isSameItemSameComponents(offered, before), "InvWrapper changed caller ownership");
        ItemStack read = handler.getStackInSlot(0); read.setCount(1); read.remove(DataComponents.CUSTOM_DATA);
        require(chest.getItem(0).getCount() == 64 && chest.getItem(0).has(DataComponents.CUSTOM_DATA), "Remote read leaked mutable inventory stack");
        require(handler.insertItem(0, offered, false).getCount() == 4, "Full output fabricated acceptance");
        require(handler.insertItem(-1, offered, false).getCount() == 4
            && handler.insertItem(999, offered, false).getCount() == 4, "Invalid slot consumed items");
        require(handler.extractItem(0, 64, true).isEmpty() && handler.extractItem(0, 64, false).isEmpty(), "Insert-only contract allowed extraction");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void receiverBackUsesTheActualFurnaceSideInsteadOfCallerSide(GameTestHelper helper) {
        var fixture = line(helper, Direction.WEST, Blocks.FURNACE.defaultBlockState());
        var handler = cap(helper, fixture.source(), Direction.UP);
        var furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(fixture.output());
        require(handler.getSlots() == 1, "Furnace side should expose only its fuel slot");
        ItemStack ore = new ItemStack(Items.RAW_IRON, 3);
        require(!handler.isItemValid(0, ore) && handler.insertItem(0, ore, false).getCount() == 3,
            "Caller UP side incorrectly replaced receiver WEST fuel-side access");
        require(handler.insertItem(0, new ItemStack(Items.COAL, 2), false).isEmpty(), "Correct furnace side refused fuel");
        require(furnace.getItem(0).isEmpty() && furnace.getItem(1).getCount() == 2, "Forwarding used wrong underlying furnace slot");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void itemPipelineUsesTheNativeCombinedDoubleChestCapability(GameTestHelper helper) {
        var fixture = line(helper, Direction.WEST, Blocks.CHEST.defaultBlockState()
            .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(fixture.output().east(), Blocks.CHEST.defaultBlockState()
            .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        var handler = cap(helper, fixture.source(), Direction.SOUTH);
        require(handler.getSlots() == 54, "Pipeline did not use native double-chest capability");
        require(handler.insertItem(53, new ItemStack(Items.EMERALD, 2), false).isEmpty(), "Second chest half was unreachable");
        var a = (ChestBlockEntity) helper.getBlockEntity(fixture.output());
        var b = (ChestBlockEntity) helper.getBlockEntity(fixture.output().east());
        int count = 0;
        for (int slot = 0; slot < 27; slot++) count += a.getItem(slot).getCount() + b.getItem(slot).getCount();
        require(count == 2, "Double-chest insertion was not conserved");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void itemReceiverClaimSurvivesSourceStopAndTransfersOnlyAfterRemoval(GameTestHelper helper) {
        var fixture = line(helper);
        BlockPos competitor = fixture.segment().north(2);
        helper.setBlock(fixture.segment().north(), segment());
        helper.setBlock(competitor, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        var first = cap(helper, fixture.source(), Direction.NORTH);
        var second = cap(helper, competitor, Direction.SOUTH);
        require(first.getSlots() == 27 && second.getSlots() == 0, "Receiver admitted two sources");
        endpoint(helper, fixture.source()).setStopped(true);
        require(first.getSlots() == 0 && second.getSlots() == 0, "Stopping a source released its live claim");
        helper.setBlock(fixture.source(), Blocks.AIR);
        require(second.getSlots() == 27, "Removing old source did not release its receiver");
        require(first.insertItem(0, new ItemStack(Items.GOLD_INGOT, 3), false).getCount() == 3, "Held removed-source facade still wrote");
        require(second.insertItem(0, new ItemStack(Items.GOLD_INGOT, 3), false).isEmpty(), "New exclusive source could not insert");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void itemEndpointsRejectAllFourFluidSegmentIdentities(GameTestHelper helper) {
        var fixture = line(helper);
        var handler = cap(helper, fixture.source(), Direction.EAST);
        for (String material : new String[]{"stainless_steel", "tungsten", "adamantium", "draconium"}) {
            helper.setBlock(fixture.segment(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + material)));
            require(handler.getSlots() == 0 && handler.insertItem(0, new ItemStack(Items.STONE, 2), false).getCount() == 2,
                "Item endpoint traversed fluid segment " + material);
        }
        helper.setBlock(fixture.segment(), segment());
        require(handler.getSlots() == 27, "Existing item facade did not discover restored item segment");
        helper.succeed();
    }
}
