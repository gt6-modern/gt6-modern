// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogHopperFlowGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final ResourceLocation ORDINARY_ID =
            ResourceLocation.parse("gt6modern:machine/storage_item/8000190");
    private static final ResourceLocation QUEUE_ID =
            ResourceLocation.parse("gt6modern:machine/storage_item/8200191");

    // ------------------------------------------------------------------
    // (1) real world ordinary Hopper -> catalog 25002 -> chest, automatic adjacency
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_catalog_hopper")
    public static void ordinaryHopperFeedsCatalogPipeIntoRealChest(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(2, 2, 3);
        BlockPos pipePos = new BlockPos(3, 2, 3);
        BlockPos chestPos = new BlockPos(4, 2, 3);

        // Set pipe and chest BEFORE the hopper so on-place adjacency is exercised.
        helper.setBlock(pipePos, pipe(25002));
        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());

        IItemHandler pipeCap = inventory(helper, pipePos, Direction.NORTH);
        IItemHandler chestCap = inventory(helper, chestPos, Direction.NORTH);
        require(pipeCap != null, "sided ItemHandler capability missing on catalog pipe 25002");
        require(chestCap != null, "sided ItemHandler capability missing on chest");

        // Named full-component IRON x7 fed through the real UP capability of the hopper.
        helper.setBlock(hopperPos, block(ORDINARY_ID).defaultBlockState().setValue(CatalogHopperBlock.FACING, Direction.EAST));
        IItemHandler hopperUp = inventory(helper, hopperPos, Direction.UP);
        require(hopperUp != null, "UP ItemHandler capability missing on ordinary hopper");

        ItemStack inserted = named(Items.IRON_INGOT, "flow1_iron", 7);
        ItemStack remainder = hopperUp.insertItem(0, inserted, false);
        require(remainder.isEmpty(), "hopper UP capability refused insertion: " + remainder);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (count(chestCap) != 7) {
                        throw new GameTestAssertException("waiting for chest to receive 7 named iron ingots");
                    }
                })
                .thenExecute(() -> {
                    int hopperCount = count(hopperUp);
                    int pipeCount = count(pipeCap);
                    int chestCount = count(chestCap);
                    require(hopperCount + pipeCount + chestCount == 7,
                            "hopper+pipe+chest total must be 7 but was "
                                    + (hopperCount + pipeCount + chestCount));
                    require(hopperCount == 0, "hopper should be empty but had " + hopperCount);
                    require(pipeCount == 0, "pipe 25002 should be empty but had " + pipeCount);

                    List<ItemStack> stacks = new ArrayList<>();
                    for (int slot = 0; slot < chestCap.getSlots(); slot++) {
                        stacks.add(chestCap.getStackInSlot(slot));
                    }
                    requireTotalIdentity(stacks, Items.IRON_INGOT, "flow1_iron", 7);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // (2) real Queue facing EAST into sink chest, FIFO by arrival order
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_catalog_hopper")
    public static void queueHopperTransfersOldestFirstThroughArrivalOrder(GameTestHelper helper) {
        BlockPos queuePos = new BlockPos(2, 2, 3);
        BlockPos chestPos = new BlockPos(3, 2, 3);

        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());
        IItemHandler chestCap = inventory(helper, chestPos, Direction.NORTH);
        require(chestCap != null, "sided ItemHandler capability missing on sink chest");

        helper.setBlock(queuePos, block(QUEUE_ID).defaultBlockState().setValue(CatalogHopperBlock.FACING, Direction.EAST));
        MachineBlockEntity queue = hopperEntity(helper, queuePos);
        CatalogHopperRuntime runtime = queue.hopper();
        require(runtime.getContainerSize() == 2, "queue runtime must have 2 slots but had " + runtime.getContainerSize());

        runtime.setMode(1);

        int lastSlot = runtime.getContainerSize() - 1;
        runtime.setItem(lastSlot, named(Items.GOLD_INGOT, "flow2_gold", 1)); // oldest
        runtime.setItem(0, named(Items.IRON_INGOT, "flow2_iron", 1));        // newest

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (count(chestCap) < 1) {
                        throw new GameTestAssertException("waiting for chest to receive first item");
                    }
                })
                .thenExecute(() -> {
                    require(count(chestCap) == 1,
                            "chest must hold exactly the first item after first arrival but had " + count(chestCap));
                    ItemStack first = firstNonEmpty(chestCap);
                    require(isNamed(first, Items.GOLD_INGOT, "flow2_gold", 1),
                            "first arrival must be oldest GOLD x1 but was " + first);
                    require(countQueue(queue) == 1,
                            "queue must still hold the newest item after first arrival but had " + countQueue(queue));
                    require(count(runtime.internalItemHandler()) == 1, "queue runtime total must be 1 after first arrival");
                })
                .thenWaitUntil(() -> {
                    if (count(chestCap) < 2) {
                        throw new GameTestAssertException("waiting for chest to receive both items");
                    }
                })
                .thenExecute(() -> {
                    require(countQueue(queue) == 0, "queue should be empty but had " + countQueue(queue));
                    require(count(runtime.internalItemHandler()) == 0, "queue runtime total should be 0");
                    ItemStack slot0 = chestCap.getStackInSlot(0);
                    ItemStack slot1 = chestCap.getStackInSlot(1);
                    require(isNamed(slot0, Items.GOLD_INGOT, "flow2_gold", 1),
                            "chest slot0 must be GOLD x1 but was " + slot0);
                    require(isNamed(slot1, Items.IRON_INGOT, "flow2_iron", 1),
                            "chest slot1 must be IRON x1 but was " + slot1);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // (3) transaction regression on real host: short-receiver rollback
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_catalog_hopper")
    public static void transactionRollsBackShortReceiverOnRealHost(GameTestHelper helper) {
        BlockPos ownerPos = new BlockPos(2, 2, 3);

        helper.setBlock(ownerPos, block(QUEUE_ID).defaultBlockState().setValue(CatalogHopperBlock.FACING, Direction.UP));
        MachineBlockEntity owner = hopperEntity(helper, ownerPos);
        CatalogHopperRuntime runtime = owner.hopper();
        require(runtime.getContainerSize() == 2, "queue runtime must have 2 slots but had " + runtime.getContainerSize());

        int lastSlot = runtime.getContainerSize() - 1;
        runtime.setItem(lastSlot, named(Items.STONE, "flow3_stone", 64));

        runtime.setMode(8);

        IItemHandler internal = runtime.internalItemHandler();
        ItemStack retained = internal.getStackInSlot(lastSlot);
        require(retained.getCount() == 64,
                "mode lowering must retain 64 owned items but had " + retained.getCount());
        require(isNamed(retained, Items.STONE, "flow3_stone", 64),
                "retained stack identity must be STONE x64 named flow3_stone but was " + retained);

        IItemHandler externalInput = runtime.itemHandler(Direction.NORTH);
        require(externalInput != null, "NORTH ItemHandler capability missing on queue hopper");
        require(externalInput.getSlotLimit(0) == 8,
                "external input slot limit must be 8 but was " + externalInput.getSlotLimit(0));
        ItemStack overfull = named(Items.STONE, "flow3_stone", 9);
        ItemStack overfullRemainder = externalInput.insertItem(0, overfull, true);
        require(overfullRemainder.getCount() == 1,
                "simulated insert of 9 into empty input must leave remainder 1 but left " + overfullRemainder.getCount());
        require(externalInput.getStackInSlot(0).isEmpty(),
                "simulated insert must not mutate empty input slot but found " + externalInput.getStackInSlot(0));
        ItemStack outputProbe = named(Items.STONE, "flow3_stone", 1);
        ItemStack outputRefused = runtime.itemHandler(Direction.DOWN).insertItem(1, outputProbe, true);
        require(outputRefused.getCount() == 1,
                "external insert into queue output view must be refused entirely (output is input-forbidden irrespective capacity)");
        ShortReceiverSink sink = new ShortReceiverSink();

        // Transaction regression on the real host: receiver accepts 8 then executes only 3; remainder rolls back.
        int moved = HopperItemTransfer.moveAtLeast(internal, lastSlot, sink, 8, 8);
        require(sink.insertedCount() == 3, "short receiver must execute exactly 3 but executed " + sink.insertedCount());
        require(moved == 3, "moveAtLeast must report 3 but reported " + moved);
        require(isNamed(sink.stored(), Items.STONE, "flow3_stone", 3),
                "sink must store full identity STONE x3 but stored " + sink.stored());

        int sourceCount = internal.getStackInSlot(lastSlot).getCount();
        require(sourceCount == 61, "source original slot must roll back to 61 but had " + sourceCount);
        require(sourceCount + sink.stored().getCount() == 64,
                "source+sink total must be 64 but was " + (sourceCount + sink.stored().getCount()));
        require(isNamed(internal.getStackInSlot(lastSlot), Items.STONE, "flow3_stone", 61),
                "rolled-back source identity must stay STONE x61 named flow3_stone but was "
                        + internal.getStackInSlot(lastSlot));
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static ItemStack named(net.minecraft.world.item.Item item, String name, int count) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static boolean isNamed(ItemStack stack, net.minecraft.world.item.Item item, String name, int count) {
        return stack.getCount() == count && ItemStack.isSameItemSameComponents(stack, named(item, name, count));
    }

    private static int count(IItemHandler handler) {
        if (handler == null) {
            throw new GameTestAssertException("cannot count a missing ItemHandler capability");
        }
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            total += handler.getStackInSlot(slot).getCount();
        }
        return total;
    }

    private static int countQueue(MachineBlockEntity queue) {
        return count(queue.hopper().internalItemHandler());
    }

    private static List<ItemStack> nonEmpty(IItemHandler handler) {
        List<ItemStack> out = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                out.add(stack);
            }
        }
        return out;
    }

    private static ItemStack firstNonEmpty(IItemHandler handler) {
        List<ItemStack> stacks = nonEmpty(handler);
        if (stacks.isEmpty()) {
            throw new GameTestAssertException("expected a non-empty stack but handler was empty");
        }
        return stacks.get(0);
    }

    private static void requireTotalIdentity(List<ItemStack> stacks, net.minecraft.world.item.Item item,
                                             String name, int expected) {
        int total = 0;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!isNamed(stack, item, name, stack.getCount())) {
                throw new GameTestAssertException("unexpected stack identity " + stack);
            }
            total += stack.getCount();
        }
        if (total != expected) {
            throw new GameTestAssertException("total identity count must be " + expected + " but was " + total);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Block block(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("missing block registry entry " + id);
        }
        return block;
    }

    private static MachineBlockEntity hopperEntity(GameTestHelper helper, BlockPos pos) {
        if (helper.getBlockEntity(pos) instanceof MachineBlockEntity entity) {
            return entity;
        }
        throw new GameTestAssertException("expected MachineBlockEntity at " + pos);
    }

    private static IItemHandler inventory(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(pos), side);
    }

    private static net.minecraft.world.level.block.state.BlockState pipe(int id) {
        return block(ResourceLocation.fromNamespaceAndPath("gt6modern", "transport/item_pipe/" + id)).defaultBlockState();
    }

    /**
     * Synthetic short receiver: simulates accepting up to 8 but executes only 3.
     * Used purely as a transaction-regression probe on the real host, not as a
     * model of normal world export.
     */
    private static final class ShortReceiverSink implements IItemHandler {

        private ItemStack stored = ItemStack.EMPTY;
        private int inserted;

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            check(slot);
            return stored.copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            check(slot);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                int room = 8 - stored.getCount();
                if (room <= 0) {
                    return stack.copy();
                }
                int planned = Math.min(room, stack.getCount());
                return stack.copyWithCount(stack.getCount() - planned);
            }
            int room = 8 - stored.getCount();
            int move = Math.min(3, Math.min(room, stack.getCount()));
            if (move <= 0) {
                return stack.copy();
            }
            if (stored.isEmpty()) {
                stored = stack.copyWithCount(move);
            } else if (ItemStack.isSameItemSameComponents(stored, stack)) {
                stored = stored.copyWithCount(stored.getCount() + move);
            } else {
                return stack.copy();
            }
            inserted += move;
            return stack.copyWithCount(stack.getCount() - move);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            check(slot);
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            check(slot);
            return 8;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            check(slot);
            return !stack.isEmpty();
        }

        ItemStack stored() {
            return stored.copy();
        }

        int insertedCount() {
            return inserted;
        }

        private static void check(int slot) {
            if (slot != 0) {
                throw new IndexOutOfBoundsException("slot " + slot + " out of range for single-slot sink");
            }
        }
    }
}
