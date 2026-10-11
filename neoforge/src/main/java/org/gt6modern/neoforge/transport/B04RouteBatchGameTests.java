// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Native benchmark/behaviour evidence for the batch-local routing fix. Uses the
 * package-visible {@link CatalogItemPipeRuntime.TickProbe} to count route builds,
 * cover refreshes and source-slot inspections deterministically. No wall-clock
 * assertions; the printed elapsedNs is evidence only.
 *
 * <p>Fixture A drives a real 2048-slot 25904 source at a window boundary: one
 * {@code tickServer} must build exactly one route, cover all 32 pipes, inspect each raw
 * slot once, and transfer all 2048 singletons. Fixture B saturates the cheap bottleneck
 * and requires the genuine invalidation path to reroute through the longer alternate
 * path to the same outlet.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04RouteBatchGameTests {

    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 1200, batch = "b04_route_batch")
    public static void real2048SourceDrainsInOneBatchWithSingleRouteBuild(GameTestHelper helper) {
        var level = helper.getLevel();

        // 4x2x4 cube of high-capacity 25904 pipes: 32 nodes total. One containing block
        // (5,3,5) is the outlet. (source is one of the 32.)
        for (int x = 2; x <= 5; x++) {
            for (int y = 2; y <= 3; y++) {
                for (int z = 2; z <= 5; z++) {
                    helper.setBlock(new BlockPos(x, y, z), pipe(25904));
                }
            }
        }
        BlockPos outletPos = new BlockPos(5, 3, 5);
        BlockPos sourcePos = new BlockPos(2, 2, 2);
        BlockPos chestA = new BlockPos(6, 3, 5);
        BlockPos chestB = new BlockPos(5, 4, 5);
        helper.setBlock(chestA, Blocks.CHEST.defaultBlockState());
        helper.setBlock(chestB, Blocks.CHEST.defaultBlockState());

        CatalogTransportBlockEntity source = node(helper, sourcePos);
        IItemHandler sourceInv = inventory(helper, sourcePos, Direction.UP);
        require(sourceInv.getSlots() == 2048, "25904 source must expose 2048 slots");

        CatalogTransportBlockEntity outlet = node(helper, outletPos);

        final CatalogItemPipeRuntime.TickProbe[] probeHolder = new CatalogItemPipeRuntime.TickProbe[1];
        final long[] initialWindowTimeHolder = new long[1];

        helper.startSequence()
            .thenWaitUntil(() -> require(
                Math.floorMod(level.getGameTime(), 20) == 0L,
                "align to window start"))
            .thenExecute(() -> {
                initialWindowTimeHolder[0] = level.getGameTime();
                // Inventory is empty before this point: pipe ticks could not move anything.
                int placed = 0;
                for (int slot = 0; slot < 2048; slot++) {
                    ItemStack one = new ItemStack(Items.IRON_INGOT, 1);
                    require(sourceInv.insertItem(slot, one, false).isEmpty(),
                        "source slot " + slot + " must accept a singleton");
                    placed++;
                }
                require(placed == 2048, "must fill all 2048 slots");

                // Prime the window so the immediately following real tickServer call runs.
                source.itemPipeRuntime().state().finishAttempt(false);

                CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
                long start = System.nanoTime();
                source.itemPipeRuntime().tickServer(level, source, probe);
                long elapsed = System.nanoTime() - start;
                probeHolder[0] = probe;

                System.out.println("[B04RouteBatch:A] sourceSlots=2048"
                    + " successfulTransfers=" + probe.successfulTransfers
                    + " routeBuilds=" + probe.routeBuilds
                    + " coverRefreshes=" + probe.coverRefreshes
                    + " sourceSlotInspections=" + probe.sourceSlotInspections
                    + " elapsedNs=" + elapsed);
            })
            .thenExecute(() -> {
                CatalogItemPipeRuntime.TickProbe probe = probeHolder[0];
                require(probe.successfulTransfers == 2048,
                    "expected 2048 successful transfers but got " + probe.successfulTransfers);
                require(probe.routeBuilds == 1,
                    "unsaturated connected path must reuse exactly one route build but got " + probe.routeBuilds);
                require(probe.coverRefreshes == 32,
                    "all 32 pipe nodes must be covered once but got " + probe.coverRefreshes);
                require(probe.sourceSlotInspections == 4096,
                    "cursor must scan each raw slot at construction and again per advanced "
                        + "slot (2N bounded) but got " + probe.sourceSlotInspections);

                int sinkTotal = count(inventory(helper, chestA, Direction.NORTH))
                    + count(inventory(helper, chestB, Direction.NORTH));
                require(sinkTotal == 2048, "sinks must total 2048 but had " + sinkTotal);
                require(outlet.itemPipeRuntime().state().snapshot().transfers() == 2048,
                    "outlet must record 2048 transfers but had "
                        + outlet.itemPipeRuntime().state().snapshot().transfers());
                require(source.itemPipeRuntime().state().snapshot().transfers() == 2048,
                    "source must record 2048 transfers but had "
                        + source.itemPipeRuntime().state().snapshot().transfers());
                int remaining = 0;
                for (int slot = 0; slot < 2048; slot++) {
                    remaining += source.itemPipeRuntime().stackInSlot(slot).getCount();
                }
                require(remaining == 0, "source must be fully drained but had " + remaining);
            })
            .thenExecute(() -> {
                // Same window: refill one slot, re-prime, call tickServer again; capacity
                // is exhausted so nothing must move and the item must remain.
                require(sourceInv.insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty(),
                    "refill slot 0 into exhausted-window source");
                source.itemPipeRuntime().state().finishAttempt(false);
                CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
                source.itemPipeRuntime().tickServer(level, source, probe);
                require(probe.successfulTransfers == 0,
                    "exhausted window must admit nothing, got " + probe.successfulTransfers);
                require(source.itemPipeRuntime().stackInSlot(0).getCount() == 1,
                    "retained item must survive same-window exhaustion");
            })
            .thenWaitUntil(() -> require(
                Math.floorMod(level.getGameTime(), 20) == 10L,
                "reach mid-window boundary"))
            .thenExecute(() -> {
                require(source.itemPipeRuntime().stackInSlot(0).getCount() == 1,
                    "retained item must still be present at +10 within same 20-window");
            })
            .thenWaitUntil(() -> require(
                count(inventory(helper, chestA, Direction.NORTH))
                    + count(inventory(helper, chestB, Direction.NORTH)) == 2049,
                "next window must deliver the retained singleton"))
            .thenExecute(() -> {
                long initialWindowTime = initialWindowTimeHolder[0];
                require(level.getGameTime() < initialWindowTime + 40L,
                    "retained singleton must be delivered within the next 20-tick window, "
                        + "but game time reached " + level.getGameTime()
                        + " (initial window " + initialWindowTime + ")");
                int sinkTotal = count(inventory(helper, chestA, Direction.NORTH))
                    + count(inventory(helper, chestB, Direction.NORTH));
                require(sinkTotal == 2049, "final sink total must be 2049 but was " + sinkTotal);
                int remaining = 0;
                for (int slot = 0; slot < 2048; slot++) {
                    remaining += source.itemPipeRuntime().stackInSlot(slot).getCount();
                }
                require(remaining == 0, "source must end empty but had " + remaining);
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_route_batch")
    public static void saturatedCheapBranchReroutesToSameOutlet(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos sourcePos = new BlockPos(2, 2, 3);
        BlockPos bottleneckPos = new BlockPos(3, 2, 3);   // pipe 25002 cap 1, high cost
        BlockPos outletPos = new BlockPos(4, 2, 3);       // pipe 25004 cap 4
        BlockPos chestPos = new BlockPos(5, 2, 3);

        BlockPos altA = new BlockPos(2, 2, 4);
        BlockPos altB = new BlockPos(3, 2, 4);
        BlockPos altC = new BlockPos(4, 2, 4);

        helper.setBlock(sourcePos, pipe(25004));
        helper.setBlock(bottleneckPos, pipe(25002));
        helper.setBlock(outletPos, pipe(25004));
        helper.setBlock(altA, pipe(25007));
        helper.setBlock(altB, pipe(25007));
        helper.setBlock(altC, pipe(25007));
        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());

        CatalogTransportBlockEntity source = node(helper, sourcePos);
        CatalogTransportBlockEntity bottleneck = node(helper, bottleneckPos);
        CatalogTransportBlockEntity outlet = node(helper, outletPos);
        CatalogTransportBlockEntity altANode = node(helper, altA);
        CatalogTransportBlockEntity altBNode = node(helper, altB);
        CatalogTransportBlockEntity altCNode = node(helper, altC);

        IItemHandler sourceInv = inventory(helper, sourcePos, Direction.UP);
        IItemHandler chestInv = inventory(helper, chestPos, Direction.NORTH);

        ItemStack namedA = new ItemStack(Items.IRON_INGOT, 1);
        namedA.set(DataComponents.CUSTOM_NAME, Component.literal("routeA"));
        ItemStack namedB = new ItemStack(Items.GOLD_INGOT, 1);
        namedB.set(DataComponents.CUSTOM_NAME, Component.literal("routeB"));

        final ItemStack[] expected = new ItemStack[2];

        helper.startSequence()
            .thenWaitUntil(() -> require(
                Math.floorMod(level.getGameTime(), 20) == 10L,
                "align to mid-window boundary"))
            .thenExecute(() -> {
                require(sourceInv.insertItem(0, namedA.copy(), false).isEmpty(), "insert namedA");
                require(sourceInv.insertItem(1, namedB.copy(), false).isEmpty(), "insert namedB");
                expected[0] = namedA;
                expected[1] = namedB;

                source.itemPipeRuntime().state().finishAttempt(false);

                CatalogItemPipeRuntime.TickProbe probe = new CatalogItemPipeRuntime.TickProbe();
                long start = System.nanoTime();
                source.itemPipeRuntime().tickServer(level, source, probe);
                long elapsed = System.nanoTime() - start;

                System.out.println("[B04RouteBatch:B] successfulTransfers=" + probe.successfulTransfers
                    + " routeBuilds=" + probe.routeBuilds
                    + " coverRefreshes=" + probe.coverRefreshes
                    + " sourceSlotInspections=" + probe.sourceSlotInspections
                    + " elapsedNs=" + elapsed);

                require(probe.successfulTransfers == 2,
                    "both named singletons must transfer, got " + probe.successfulTransfers);
                require(probe.routeBuilds == 2,
                    "saturation must trigger exactly one reroute, got " + probe.routeBuilds);

                require(bottleneck.itemPipeRuntime().state().snapshot().transfers() == 1,
                    "cheap bottleneck must record 1 transfer but had "
                        + bottleneck.itemPipeRuntime().state().snapshot().transfers());
                require(source.itemPipeRuntime().state().snapshot().transfers() == 2,
                    "source must record 2 transfers but had "
                        + source.itemPipeRuntime().state().snapshot().transfers());
                require(outlet.itemPipeRuntime().state().snapshot().transfers() == 2,
                    "outlet must record 2 transfers but had "
                        + outlet.itemPipeRuntime().state().snapshot().transfers());
                require(altANode.itemPipeRuntime().state().snapshot().transfers() == 1,
                    "alternate node A must record 1 transfer");
                require(altBNode.itemPipeRuntime().state().snapshot().transfers() == 1,
                    "alternate node B must record 1 transfer");
                require(altCNode.itemPipeRuntime().state().snapshot().transfers() == 1,
                    "alternate node C must record 1 transfer");

                int chestTotal = count(chestInv);
                require(chestTotal == 2, "chest must receive 2 items but got " + chestTotal);
                int remaining = 0;
                for (int slot = 0; slot < sourceInv.getSlots(); slot++) {
                    remaining += sourceInv.getStackInSlot(slot).getCount();
                }
                require(remaining == 0, "source must be drained but had " + remaining);

                boolean sawA = false;
                boolean sawB = false;
                for (int slot = 0; slot < chestInv.getSlots(); slot++) {
                    ItemStack got = chestInv.getStackInSlot(slot);
                    if (ItemStack.isSameItemSameComponents(got, expected[0])) {
                        sawA = true;
                    }
                    if (ItemStack.isSameItemSameComponents(got, expected[1])) {
                        sawB = true;
                    }
                }
                require(sawA, "namedA component must survive intact");
                require(sawB, "namedB component must survive intact");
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
            "block entity at " + relative + " is not CatalogTransportBlockEntity but "
                + (be == null ? "null" : be.getClass().getName()));
        return (CatalogTransportBlockEntity) be;
    }

    private static void require(boolean condition, String message) throws GameTestAssertException {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
