// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogItemPipeGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_catalog_item")
    public static void ordinaryHopperFeedsCatalogNetworkAndChest(GameTestHelper helper) {
        BlockPos chestPos = new BlockPos(5, 2, 3);
        BlockPos pipeA = new BlockPos(4, 2, 3);
        BlockPos pipeB = new BlockPos(3, 2, 3);
        BlockPos hopperPos = new BlockPos(2, 2, 3);

        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());
        helper.setBlock(pipeA, pipe(25003));
        CatalogTransportBlockEntity nodeA = node(helper, pipeA);
        require(helper.getBlockState(pipeA).getValue(TransportConnectionGeometry.property(Direction.EAST)), "pipe 25003 EAST connection property must be true");
        helper.setBlock(pipeB, pipe(25002));
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));

        Container hopper = (Container) helper.getBlockEntity(hopperPos);
        hopper.setItem(0, new ItemStack(Items.IRON_INGOT, 4));

        IItemHandler capA = inventory(helper, pipeA, Direction.NORTH);
        IItemHandler capB = inventory(helper, pipeB, Direction.SOUTH);
        require(capA != null, "sided ItemHandler capability missing on catalog pipe 25003");
        require(capB != null, "sided ItemHandler capability missing on catalog pipe 25002");

        CatalogTransportBlockEntity nodeB = node(helper, pipeB);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (count(inventory(helper, chestPos, Direction.NORTH)) != 4) {
                        throw new GameTestAssertException("waiting for chest to receive 4 iron ingots");
                    }
                })
                .thenExecute(() -> {
                    int hopperCount = count(inventory(helper, hopperPos, Direction.UP));
                    int pipeACount = count(inventory(helper, pipeA, Direction.NORTH));
                    int pipeBCount = count(inventory(helper, pipeB, Direction.SOUTH));
                    int chestCount = count(inventory(helper, chestPos, Direction.NORTH));

                    require(hopperCount == 0, "hopper should be empty but had " + hopperCount);
                    require(pipeACount == 0, "pipe 25003 should be empty but had " + pipeACount);
                    require(pipeBCount == 0, "pipe 25002 should be empty but had " + pipeBCount);
                    require(hopperCount + pipeACount + pipeBCount + chestCount == 4,
                            "source+pipe+sink total must be exactly 4 but was "
                                    + (hopperCount + pipeACount + pipeBCount + chestCount));

                    require(nodeA.getBlockState().getValue(TransportConnectionGeometry.property(Direction.WEST)), "pipe 25003 WEST connection property must be true");
                    require(nodeB.getBlockState().getValue(TransportConnectionGeometry.property(Direction.WEST)), "pipe 25002 WEST connection property must be true");
                    require(nodeB.getBlockState().getValue(TransportConnectionGeometry.property(Direction.EAST)), "pipe 25002 EAST connection property must be true");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_catalog_item")
    public static void weightedNormalBranchBeatsRestrictivePipe(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(3, 2, 3);
        BlockPos restrictivePos = new BlockPos(2, 2, 3);
        BlockPos westChestPos = new BlockPos(1, 2, 3);
        BlockPos normalPos = new BlockPos(4, 2, 3);
        BlockPos eastChestPos = new BlockPos(5, 2, 3);

        helper.setBlock(sourcePos, pipe(25003));
        helper.setBlock(restrictivePos, pipe(25005));
        helper.setBlock(westChestPos, Blocks.CHEST.defaultBlockState());
        helper.setBlock(normalPos, pipe(25002));
        helper.setBlock(eastChestPos, Blocks.CHEST.defaultBlockState());

        CatalogTransportBlockEntity sourceNode = node(helper, sourcePos);
        CatalogTransportBlockEntity restrictiveNode = node(helper, restrictivePos);
        CatalogTransportBlockEntity normalNode = node(helper, normalPos);

        ItemStack payload = new ItemStack(Items.GOLD_INGOT, 8);
        payload.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("catalog weighted payload"));

        IItemHandler sourceCap = inventory(helper, sourcePos, Direction.UP);
        require(sourceCap != null, "source catalog pipe 25003 UP capability missing");
        ItemStack remainder = sourceCap.insertItem(0, payload.copy(), false);
        require(remainder.getCount() == 0, "source insert should accept full 8 gold payload but remainder was " + remainder.getCount());

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (count(inventory(helper, eastChestPos, Direction.NORTH)) != 8) {
                        throw new GameTestAssertException("waiting for east chest to receive 8 gold ingots");
                    }
                })
                .thenExecute(() -> {
                    int eastCount = count(inventory(helper, eastChestPos, Direction.NORTH));
                    int westCount = count(inventory(helper, westChestPos, Direction.NORTH));
                    int sourceCount = count(inventory(helper, sourcePos, Direction.UP));

                    require(westCount == 0, "west chest should be empty but had " + westCount);
                    require(sourceCount == 0, "source pipe should be empty but had " + sourceCount);
                    require(eastCount == 8, "east chest count must be exactly 8 but was " + eastCount);

                    IItemHandler eastHandler = inventory(helper, eastChestPos, Direction.NORTH);
                    ItemStack received = ItemStack.EMPTY;
                    for (int i = 0; i < eastHandler.getSlots(); i++) {
                        ItemStack slot = eastHandler.getStackInSlot(i);
                        if (!slot.isEmpty()) {
                            received = slot;
                            break;
                        }
                    }
                    require(!received.isEmpty(), "east chest has no non-empty slot");
                    require(received.getItem() == Items.GOLD_INGOT, "east chest item type mismatch: " + BuiltInRegistries.ITEM.getKey(received.getItem()));
                    require(received.getCount() == 8, "east chest stack count must be 8 but was " + received.getCount());
                    require(ItemStack.isSameItemSameComponents(received, payload), "east chest received stack components do not match original named payload");

                    require(restrictiveNode.itemPipeRuntime().state().snapshot().transfers() == 0,
                            "restrictive 25005 node should have 0 transfers but had "
                                    + restrictiveNode.itemPipeRuntime().state().snapshot().transfers());
                    require(normalNode.itemPipeRuntime().state().snapshot().transfers() == 1,
                            "normal 25002 node should have 1 transfer but had "
                                    + normalNode.itemPipeRuntime().state().snapshot().transfers());
                    require(sourceNode.itemPipeRuntime().state().snapshot().transfers() == 1,
                            "source 25003 node should have 1 transfer but had "
                                    + sourceNode.itemPipeRuntime().state().snapshot().transfers());
                })
                .thenSucceed();
    }

@GameTest(template = B04CatalogItemPipeGameTests.TEMPLATE, timeoutTicks = 300, batch = "b04_catalog_item")
public void catalogHopperInputsAreConsumedByRealCanner(GameTestHelper helper) {
    BlockPos hopperPos = new BlockPos(1, 2, 3);
    BlockPos pipe1Pos = new BlockPos(2, 2, 3);
    BlockPos pipe2Pos = new BlockPos(3, 2, 3);
    BlockPos cannerPos = new BlockPos(4, 2, 3);

    helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
    helper.setBlock(pipe1Pos, pipe(25003));
    helper.setBlock(pipe2Pos, pipe(25003));
    helper.setBlock(cannerPos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/20161")).get().defaultBlockState());

    require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998")), "emptycan registered");
    require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("gt6modern:standalone_multi_item_cans_12")), "output registered");

    Container hopper = (Container) helper.getBlockEntity(hopperPos);
    hopper.setItem(0, new ItemStack(Items.ROTTEN_FLESH, 1));
    hopper.setItem(1, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998")), 1));

    org.gt6modern.neoforge.machine.MachineBlockEntity machine = (org.gt6modern.neoforge.machine.MachineBlockEntity) helper.getBlockEntity(cannerPos);
    IItemHandler input = machine.itemHandler(Direction.UP);
    IItemHandler output = machine.itemHandler(Direction.DOWN);

    helper.startSequence()
        .thenIdle(1)
        .thenExecute(() -> {
            var energy = helper.getLevel().getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, machine.getBlockPos(), machine.facing().getOpposite());
            require(energy != null, "source Canner rear energy capability missing");
            var received = energy.receive(
                new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 32, 16), false);
            require(received.acceptedPackets() == 16, "EU admission");
        })
        .thenWaitUntil(() -> require(count(output) == 1, "output count 1"))
        .thenExecute(() -> {
            ItemStack result = output.getStackInSlot(0);
            require(result.getCount() == 1, "cannedmeat exactly 1");
            require(result.getItem() == BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_cans_12")), "cannedmeat item");
            require(result.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME) != null
                && result.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME).equals(
                    net.minecraft.network.chat.Component.translatable("item.gt6modern.canned_food.meat")), "cannedmeat name");
            require(count(inventory(helper, hopperPos, Direction.UP)) == 0, "hopper empty");
            require(count(inventory(helper, pipe1Pos, Direction.UP)) == 0, "pipe1 empty");
            require(count(inventory(helper, pipe2Pos, Direction.UP)) == 0, "pipe2 empty");
            require(count(input) == 0, "machine input empty");
        })
        .thenSucceed();
}

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_catalog_item")
    public static void sameTickSourcesShareBottleneckDespiteCompatibilityReset(GameTestHelper helper) {
        net.minecraft.core.BlockPos sourceAPos = new net.minecraft.core.BlockPos(3, 2, 2);
        net.minecraft.core.BlockPos sourceBPos = new net.minecraft.core.BlockPos(3, 2, 4);
        net.minecraft.core.BlockPos bottleneckPos = new net.minecraft.core.BlockPos(3, 2, 3);
        net.minecraft.core.BlockPos outletPos = new net.minecraft.core.BlockPos(4, 2, 3);
        net.minecraft.core.BlockPos chestPos = new net.minecraft.core.BlockPos(5, 2, 3);

        helper.setBlock(sourceAPos, pipe(25003));
        helper.setBlock(sourceBPos, pipe(25003));
        helper.setBlock(bottleneckPos, pipe(25002));
        helper.setBlock(outletPos, pipe(25003));
        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());

        net.minecraft.world.level.Level level = helper.getLevel();

        IItemHandler sourceAInv = inventory(helper, sourceAPos, Direction.UP);
        IItemHandler sourceBInv = inventory(helper, sourceBPos, Direction.UP);
        IItemHandler chestInv = inventory(helper, chestPos, Direction.UP);
        IItemHandler bottleneckInv = inventory(helper, bottleneckPos, Direction.UP);
        IItemHandler outletInv = inventory(helper, outletPos, Direction.UP);

        CatalogTransportBlockEntity center = node(helper, bottleneckPos);
        CatalogTransportBlockEntity outlet = node(helper, outletPos);
        CatalogTransportBlockEntity sourceANode = node(helper, sourceAPos);
        CatalogTransportBlockEntity sourceBNode = node(helper, sourceBPos);

        final int[] firstCount = {0};
        final long[] firstWindow = {-1L};

        helper.startSequence()
                .thenWaitUntil(() -> require(
                        Math.floorMod(level.getGameTime(), 20) == 1L,
                        "align input just after window start"))
                .thenExecute(() -> {
                    ItemStack stackA = new ItemStack(Items.IRON_INGOT, 3);
                    ItemStack stackB = new ItemStack(Items.GOLD_INGOT, 4);
                    ItemStack remA = sourceAInv.insertItem(0, stackA, false);
                    ItemStack remB = sourceBInv.insertItem(0, stackB, false);
                    require(remA.isEmpty(), "sourceA insert must leave no remainder");
                    require(remB.isEmpty(), "sourceB insert must leave no remainder");
                })
                .thenWaitUntil(() -> require(
                        count(chestInv) > 0,
                        "chest must receive from shared bottleneck"))
                .thenExecute(() -> {
                    firstCount[0] = count(chestInv);
                    firstWindow[0] = center.itemPipeRuntime().state().snapshot().counterWindow();
                    require(firstCount[0] == 3 || firstCount[0] == 4,
                            "bottleneck window count must be one source portion (3 or 4), got " + firstCount[0]);
                    require(firstCount[0] != 7,
                            "bottleneck window must not admit both sources");
                    require(center.itemPipeRuntime().state().snapshot().transfers() == 1L,
                            "center snapshot transfers must be 1");
                    int total = count(sourceAInv) + count(sourceBInv) + count(chestInv)
                            + count(bottleneckInv) + count(outletInv);
                    require(total == 7, "sum of live contents must be 7, got " + total);
                })
                .thenWaitUntil(() -> require(
                        Math.floorMod(level.getGameTime(), 20) == 10L
                                && Math.floorDiv(level.getGameTime(), 20) == firstWindow[0],
                        "same-window second attempt boundary"))
                .thenExecute(() -> {
                    long gameTime = level.getGameTime();
                    require(center.itemPipeRuntime().state().remainingCapacity(gameTime) == 0L,
                            "center must be at capacity before compat reset probe");

                    center.reserve(1L, false);
                    CatalogTransportBlockEntity.serverTick(
                            level, center.getBlockPos(), center.getBlockState(), center);

                    require(center.reserve(1L, true).acceptedUnits() == 1L,
                            "compat reset must not free real capacity");
                    require(center.itemPipeRuntime().state().remainingCapacity(gameTime) == 0L,
                            "center real state must remain at capacity after reset");

                    int countA = count(sourceAInv);
                    int countB = count(sourceBInv);
                    CatalogTransportBlockEntity loser;
                    IItemHandler loserInv;
                    if (countA > 0) {
                        loser = sourceANode;
                        loserInv = sourceAInv;
                    } else {
                        require(countB > 0, "one source must still hold the loser portion");
                        loser = sourceBNode;
                        loserInv = sourceBInv;
                    }
                    int loserBefore = count(loserInv);
                    require(loserBefore == 7 - firstCount[0],
                            "loser portion must be 7 - firstCount, got " + loserBefore);

                    CatalogTransportBlockEntity.serverTick(
                            level, loser.getBlockPos(), loser.getBlockState(), loser);
                    CatalogTransportBlockEntity.serverTick(
                            level, loser.getBlockPos(), loser.getBlockState(), loser);

                    require(count(chestInv) == firstCount[0],
                            "chest must not grow during same-window reset abuse");
                    require(count(loserInv) == loserBefore,
                            "loser contents must be unchanged after reset abuse");
                    require(center.itemPipeRuntime().state().snapshot().transfers() == 1L,
                            "center snapshot transfers must stay 1 after reset abuse");
                    int winnerCount = countA > 0 ? countB : countA;
                    require(winnerCount == 0, "winner source must be fully drained");
                })
                .thenWaitUntil(() -> require(
                        count(chestInv) == 7,
                        "later window must complete the full transfer"))
                .thenExecute(() -> {
                    require(count(sourceAInv) == 0, "sourceA must end empty");
                    require(count(sourceBInv) == 0, "sourceB must end empty");
                    require(count(bottleneckInv) == 0, "center must end empty");
                    require(count(outletInv) == 0, "outlet must end empty");
                    int total = count(sourceAInv) + count(sourceBInv) + count(chestInv)
                            + count(bottleneckInv) + count(outletInv);
                    require(total == 7, "final sum must be 7, got " + total);
                })
                .thenSucceed();
    }

    private static BlockState pipe(int id) {
        var holder = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.parse("gt6modern:transport/item_pipe/" + id));
        require(holder != null, "missing catalog transport block for item_pipe/" + id);
        return holder.get().defaultBlockState();
    }

    private static IItemHandler inventory(GameTestHelper helper, BlockPos relative, Direction side) {
        IItemHandler handler = helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, helper.absolutePos(relative), side);
        if (handler == null) {
            throw new GameTestAssertException("no ItemHandler capability at " + relative + " side " + side);
        }
        return handler;
    }

    private static int count(IItemHandler handler) {
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
        }
        return total;
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos relative) {
        Object be = helper.getBlockEntity(relative);
        require(be instanceof CatalogTransportBlockEntity,
                "block entity at " + relative + " is not CatalogTransportBlockEntity but " + (be == null ? "null" : be.getClass().getName()));
        return (CatalogTransportBlockEntity) be;
    }

    private static void require(boolean condition, String message) throws GameTestAssertException {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
