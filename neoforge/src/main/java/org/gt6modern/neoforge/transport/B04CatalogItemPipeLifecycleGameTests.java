// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;

import java.util.List;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogItemPipeLifecycleGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int PIPE_ID = 25003;

    private static final int FAR_X = 28004;
    private static final int FAR_Y = 200;
    private static final int FAR_Z = 28004;

    private static final String ALPHA_NAME = "alpha";
    private static final String BETA_NAME = "beta";

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_catalog_item_lifecycle")
    public void realChunkUnloadRebuildsCatalogComponentAndPreservesStacks(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos source = new BlockPos(FAR_X, FAR_Y, FAR_Z);
        BlockPos second = source.east(1);
        BlockPos chestPos = source.east(2);

        int cx = source.getX() >> 4;
        int cz = source.getZ() >> 4;
        long chunkKey = ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }

        // Fixture originals; captured lazily so cleanup never clobbers data we
        // did not observe or did not own.
        final BlockState[] originalSource = new BlockState[1];
        final BlockState[] originalSecond = new BlockState[1];
        final BlockState[] originalChest = new BlockState[1];
        final boolean[] ownedSource = new boolean[1];
        final boolean[] ownedSecond = new boolean[1];
        final boolean[] ownedChest = new boolean[1];

        final boolean[] cleaned = new boolean[1];
        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            // Test-cleanup load only. This explicit getChunk / force reload is
            // distinct from the production no-load observation waits that assert
            // unloaded state and never load chunks during assertion phases.
            try {
                // Only reload if the chunk is not already loaded; getChunk
                // otherwise is cheap and idempotent.
                level.getChunk(cx, cz);
                if (ownedChest[0]) {
                    var be = level.getBlockEntity(chestPos);
                    if (be instanceof Container container) {
                        container.clearContent();
                    }
                }
                if (ownedSecond[0]) {
                    var be = level.getBlockEntity(second);
                    if (be instanceof CatalogTransportBlockEntity node) {
                        node.itemPipeRuntime().drainContents();
                    }
                }
                if (ownedSource[0]) {
                    var be = level.getBlockEntity(source);
                    if (be instanceof CatalogTransportBlockEntity node) {
                        node.itemPipeRuntime().drainContents();
                    }
                }
                if (originalChest[0] != null && ownedChest[0]) {
                    level.setBlockAndUpdate(chestPos, originalChest[0]);
                }
                if (originalSecond[0] != null && ownedSecond[0]) {
                    level.setBlockAndUpdate(second, originalSecond[0]);
                }
                if (originalSource[0] != null && ownedSource[0]) {
                    level.setBlockAndUpdate(source, originalSource[0]);
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.runAfterDelay(599L, cleanup);

        boolean[] outputEnabled = new boolean[1];
        IItemHandler sourceInto = null;
        try {
            level.setChunkForced(cx, cz, true);
            if (!level.getForcedChunks().contains(chunkKey)) {
                throw new GameTestAssertException("force ticket not registered");
            }
            level.getChunk(cx, cz);

            originalSource[0] = level.getBlockState(source);
            originalSecond[0] = level.getBlockState(second);
            originalChest[0] = level.getBlockState(chestPos);
            if (!originalSource[0].isAir() || !originalSecond[0].isAir() || !originalChest[0].isAir()) {
                throw new GameTestAssertException("fixture position not air; refusing to overwrite existing data");
            }

            // Place two catalog pipes. No chest yet on purpose; output is added
            // only after the unload/reload rebuild has been validated.
            level.setBlock(source, pipeState(), 3);
            ownedSource[0] = true;
            level.setBlock(second, pipeState(), 3);
            ownedSecond[0] = true;

            if (!(level.getBlockEntity(source) instanceof CatalogTransportBlockEntity)) {
                throw new GameTestAssertException("no catalog BE after source placement");
            }
            if (!(level.getBlockEntity(second) instanceof CatalogTransportBlockEntity)) {
                throw new GameTestAssertException("no catalog BE after second placement");
            }

            // Setup-only capability read (real sided capability runtime).
            sourceInto = level.getCapability(
                    Capabilities.ItemHandler.BLOCK, source, Direction.UP);
            if (sourceInto == null) {
                throw new GameTestAssertException("no UP item capability on source pipe");
            }
            sourceInto.insertItem(0, named(ALPHA_NAME, 7), false);
            sourceInto.insertItem(1, named(BETA_NAME, 11), false);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        final IItemHandler setupSourceInto = sourceInto;
        final CatalogTransportBlockEntity[] oldSource = new CatalogTransportBlockEntity[1];
        final CatalogTransportBlockEntity[] oldSecond = new CatalogTransportBlockEntity[1];
        final IItemHandler[] oldSourceInto = new IItemHandler[1];

        helper.startSequence()
                .thenExecute(() -> {
                    try {
                        CatalogTransportBlockEntity s = node(helper, source);
                        CatalogTransportBlockEntity p = node(helper, second);
                        oldSource[0] = s;
                        oldSecond[0] = p;
                        if (setupSourceInto == null
                                || count(setupSourceInto) != 18) {
                            throw new GameTestAssertException("setup source must hold sum 18");
                        }
                        requireExactSlot(setupSourceInto, 0, ALPHA_NAME, 7);
                        requireExactSlot(setupSourceInto, 1, BETA_NAME, 11);
                        IItemHandler pInto = pipeHandler(helper, second, Direction.UP);
                        if (count(pInto) != 0) {
                            throw new GameTestAssertException("second pipe must start empty");
                        }
                        // Do not assume prior source is null; just require this
                        // pipe advertises UP as its input origin.
                        if (s.itemPipeRuntime().state().receivedFrom() != AttachmentSide.UP) {
                            throw new GameTestAssertException("source input origin must be UP");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Idle >= 25 production ticks, no manual ticks.
                .thenIdle(25)
                .thenExecute(() -> {
                    try {
                        if (count(setupSourceInto) != 18) {
                            throw new GameTestAssertException("source must retain both stacks during idle");
                        }
                        requireExactSlot(setupSourceInto, 0, ALPHA_NAME, 7);
                        requireExactSlot(setupSourceInto, 1, BETA_NAME, 11);
                        IItemHandler pInto = pipeHandler(helper, second, Direction.UP);
                        if (count(pInto) != 0) {
                            throw new GameTestAssertException("second pipe must stay empty until output enabled");
                        }
                        var graph = graph(level);
                        var component = graph.componentAt(source).orElseThrow(() ->
                                new GameTestAssertException("no component at source before unload"));
                        var ids = component.nodes();
                        if (ids.size() != 2) {
                            throw new GameTestAssertException("component must have exactly 2 nodes, got " + ids.size());
                        }
                        if (!ids.contains(graph.nodeIdAt(source)) || !ids.contains(graph.nodeIdAt(second))) {
                            throw new GameTestAssertException("component must comprise exactly source and second");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(() -> {
                    try {
                        // Capture the real old capability before unloading; it
                        // must reject after setRemoved.
                        oldSourceInto[0] = level.getCapability(
                                Capabilities.ItemHandler.BLOCK, source, Direction.UP);
                        if (oldSourceInto[0] == null) {
                            throw new GameTestAssertException("no old source UP capability");
                        }
                        level.getChunkSource().save(true);
                        level.setChunkForced(cx, cz, false);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Unload wait: no BE/block/capability/getChunk calls, only
                // no-ticket chunk map + graph absence checks.
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk still loaded");
                    }
                    var unloadGraph = graphOrNull(level);
                    if (unloadGraph != null
                            && (unloadGraph.contains(source) || unloadGraph.contains(second))) {
                        throw new GameTestAssertException("graph still has component after unload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk still loaded at stale check");
                        }
                        if (oldSource[0].isRemoved() == false) {
                            throw new GameTestAssertException("old source BE not removed after unload");
                        }
                        if (oldSecond[0].isRemoved() == false) {
                            throw new GameTestAssertException("old second BE not removed after unload");
                        }
                        ItemStack extracted = oldSourceInto[0].extractItem(0, 1, false);
                        if (!extracted.isEmpty()) {
                            throw new GameTestAssertException("stale old capability extracted after unload");
                        }
                        // Distinct IRON token must be fully rejected through the
                        // stale capability.
                        ItemStack rejected = oldSourceInto[0].insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false);
                        if (rejected.getCount() != 1 || !rejected.is(Items.IRON_INGOT)) {
                            throw new GameTestAssertException("stale old capability accepted IRON token");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Long unloaded window, still no load APIs.
                .thenIdle(45)
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk reloaded unexpectedly");
                        }
                        var idleGraph = graphOrNull(level);
                        if (idleGraph != null
                                && (idleGraph.contains(source) || idleGraph.contains(second))) {
                            throw new GameTestAssertException("graph rebuilt without reload");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(() -> {
                    try {
                        level.setChunkForced(cx, cz, true);
                        level.getChunk(cx, cz);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenWaitUntil(() -> {
                    var chunkNow = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunkNow == null) {
                        throw new GameTestAssertException("chunk not loaded yet");
                    }
                    var beSource = chunkNow.getBlockEntities().get(source);
                    var beSecond = chunkNow.getBlockEntities().get(second);
                    if (!(beSource instanceof CatalogTransportBlockEntity freshSource)) {
                        throw new GameTestAssertException("fresh source BE not present in loaded chunk");
                    }
                    if (!(beSecond instanceof CatalogTransportBlockEntity freshSecond)) {
                        throw new GameTestAssertException("fresh second BE not present in loaded chunk");
                    }
                    if (freshSource == oldSource[0] || freshSecond == oldSecond[0]) {
                        throw new GameTestAssertException("old BE identity retained after reload");
                    }
                    var reloadGraph = graphOrNull(level);
                    if (reloadGraph == null
                            || reloadGraph.componentAt(source).isEmpty()
                            || !reloadGraph.componentAt(source).get().nodes().contains(reloadGraph.nodeIdAt(source))
                            || !reloadGraph.componentAt(source).get().nodes().contains(reloadGraph.nodeIdAt(second))) {
                        throw new GameTestAssertException("graph component not rebuilt yet");
                    }
                    if (reloadGraph.componentAt(source).get().nodes().size() != 2) {
                        throw new GameTestAssertException("graph component not exactly 2 nodes after reload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        CatalogTransportBlockEntity beSource = node(level, source);
                        CatalogTransportBlockEntity beSecond = node(level, second);
                        CatalogTransportBlockEntity freshSource = beSource;
                        CatalogTransportBlockEntity freshSecond = beSecond;
                        if (freshSource == oldSource[0] || freshSecond == oldSecond[0]) {
                            throw new GameTestAssertException("old BE identity retained after reload");
                        }
                        if (freshSource.isRemoved() || freshSecond.isRemoved()) {
                            throw new GameTestAssertException("fresh BE already removed");
                        }
                        var graph = graph(level);
                        var component = graph.componentAt(source).orElseThrow(() ->
                                new GameTestAssertException("component not rebuilt after reload"));
                        var ids = component.nodes();
                        if (ids.size() != 2
                                || !ids.contains(graph.nodeIdAt(source))
                                || !ids.contains(graph.nodeIdAt(second))) {
                            throw new GameTestAssertException("component not rebuilt exactly for source and second");
                        }
                        if (freshSource.itemPipeRuntime().state().receivedFrom() != AttachmentSide.UP) {
                            throw new GameTestAssertException("receivedFrom must remain UP after reload");
                        }
                        IItemHandler freshInto = freshSource.itemHandler(Direction.UP);
                        if (freshInto == null) {
                            throw new GameTestAssertException("no fresh UP capability after reload");
                        }
                        if (count(freshInto) != 18) {
                            throw new GameTestAssertException("fresh source must hold sum 18 after reload");
                        }
                        requireExactSlot(freshInto, 0, ALPHA_NAME, 7);
                        requireExactSlot(freshInto, 1, BETA_NAME, 11);
                        if (count(freshSecond.itemHandler(Direction.UP)) != 0) {
                            throw new GameTestAssertException("second pipe must stay empty after reload");
                        }
                        // Stale old capability remains inert even after reload of a
                        // fresh BE instance.
                        ItemStack staleExtract = oldSourceInto[0].extractItem(0, 1, false);
                        if (!staleExtract.isEmpty()) {
                            throw new GameTestAssertException("stale old capability revived after reload");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(() -> {
                    try {
                        // Output is wired only now, after rebuild has been proven.
                        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
                        ownedChest[0] = true;
                        if (!(level.getBlockEntity(chestPos) instanceof Container)) {
                            throw new GameTestAssertException("no chest container after placement");
                        }
                        outputEnabled[0] = true;
                        // Confirm fresh node still exposes UP input with both exact stacks.
                        CatalogTransportBlockEntity freshSource = node(helper, source);
                        IItemHandler freshInto = freshSource.itemHandler(Direction.UP);
                        requireExactSlot(freshInto, 0, ALPHA_NAME, 7);
                        requireExactSlot(freshInto, 1, BETA_NAME, 11);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Real production delivery ticks; poll through loaded BE container,
                // never through level capability.
                .thenWaitUntil(() -> {
                    Container chest = chestContainer(level, chestPos);
                    int total = countContainer(chest);
                    if (total != 18) {
                        throw new GameTestAssertException("chest not fully supplied yet: " + total);
                    }
                })
                .thenExecute(() -> {
                    try {
                        if (!outputEnabled[0]) {
                            throw new GameTestAssertException("output was not enabled");
                        }
                        Container chest = chestContainer(level, chestPos);
                        if (countContainer(chest) != 18) {
                            throw new GameTestAssertException("chest total must be 18");
                        }
                        int alpha = namedCount(chest, ALPHA_NAME);
                        int beta = namedCount(chest, BETA_NAME);
                        if (alpha != 7 || beta != 11) {
                            throw new GameTestAssertException(
                                    "named conservation failed alpha=" + alpha + " beta=" + beta);
                        }
                        int total = 0;
                        for (int i = 0; i < chest.getContainerSize(); i++) {
                            ItemStack st = chest.getItem(i);
                            if (st.isEmpty()) continue;
                            if (!isNamed(st, ALPHA_NAME) && !isNamed(st, BETA_NAME)) {
                                throw new GameTestAssertException("unexpected extra item type in chest: " + st);
                            }
                            total += st.getCount();
                        }
                        if (total != 18) {
                            throw new GameTestAssertException("chest named total must be 18, got " + total);
                        }
                        CatalogTransportBlockEntity freshSource = node(helper, source);
                        CatalogTransportBlockEntity freshSecond = node(helper, second);
                        IItemHandler srcInto = freshSource.itemHandler(Direction.UP);
                        IItemHandler secondInto = freshSecond.itemHandler(Direction.UP);
                        if (count(srcInto) != 0) {
                            throw new GameTestAssertException("source must end empty");
                        }
                        if (count(secondInto) != 0) {
                            throw new GameTestAssertException("second pipe must end empty");
                        }
                        int grand = count(srcInto) + count(secondInto) + total;
                        if (grand != 18) {
                            throw new GameTestAssertException("grand total must be 18, got " + grand);
                        }
                        cleanup.run();
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_catalog_item_lifecycle")
    public void filterDisconnectAndRemovalConserveCatalogItems(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos source = helper.absolutePos(new BlockPos(2, 2, 3));
        BlockPos middle = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos outlet = helper.absolutePos(new BlockPos(4, 2, 3));
        BlockPos chestPos = helper.absolutePos(new BlockPos(5, 2, 3));

        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(2, 1, 3)), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(3, 1, 3)), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(4, 1, 3)), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(5, 1, 3)), Blocks.STONE.defaultBlockState());

        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(source, pipeState());
        level.setBlockAndUpdate(middle, pipeState());
        level.setBlockAndUpdate(outlet, pipeState());

        CatalogTransportBlockEntity oldMiddle = node(level, middle);

        CatalogTransportBlockEntity outletNode = node(level, outlet);
        outletNode.attachments().install(
                AttachmentSide.EAST,
                org.gt6modern.neoforge.attachment.Gt6Attachments.ITEM_FILTER.defaultAttachment());
        outletNode.attachments().interact(
                AttachmentSide.EAST,
                org.gt6modern.core.attachment.AttachmentInteraction.configure(
                        org.gt6modern.neoforge.attachment.AttachmentResourceIds.item(new ItemStack(Items.IRON_INGOT)),
                        0, 0, false));

        IItemHandler sourceUp = pipeHandler(helper, source, Direction.UP);
        ItemStack remainder = sourceUp.insertItem(0, named("b04_filter_alpha", 5), false);
        require(remainder.isEmpty(), "source UP must accept alpha payload, got " + remainder);
        requireExactSlot(sourceUp, 0, "b04_filter_alpha", 5);

        helper.runAfterDelay(40, () -> {
            requireExactSlot(sourceUp, 0, "b04_filter_alpha", 5);
            require(count(pipeHandler(helper, middle, Direction.UP)) == 0, "middle must hold no items");
            require(count(pipeHandler(helper, outlet, Direction.UP)) == 0, "outlet must hold no items");
            require(countContainer(chestContainer(level, chestPos)) == 0, "chest must be empty when gold rejected by iron whitelist");
            require(graph(level).componentAt(source).orElseThrow().nodes().size() == 3, "graph must connect source/middle/outlet");

            node(level, outlet).attachments().remove(AttachmentSide.EAST);

            helper.runAfterDelay(40, () -> {
                require(namedCount(chestContainer(level, chestPos), "b04_filter_alpha") == 5,
                        "chest must receive alpha after filter removal");
                require(count(pipeHandler(helper, source, Direction.UP)) == 0, "source pipe must drain");
                require(count(pipeHandler(helper, middle, Direction.UP)) == 0, "middle pipe must drain");
                require(count(pipeHandler(helper, outlet, Direction.UP)) == 0, "outlet pipe must drain");

                level.setBlockAndUpdate(middle, Blocks.AIR.defaultBlockState());

                helper.runAfterDelay(40, () -> {
                    require(!graph(level).contains(middle), "graph must exclude removed middle pipe");
                    require(graph(level).componentAt(source).orElseThrow().nodes().size() == 1,
                            "graph must exclude removed middle pipe");

                    IItemHandler srcUp2 = pipeHandler(helper, source, Direction.UP);
                    ItemStack betaRemainder = srcUp2.insertItem(0, named("b04_disconnect_beta", 6), false);
                    require(betaRemainder.isEmpty(), "source UP must accept beta payload, got " + betaRemainder);

                    helper.runAfterDelay(40, () -> {
                        requireExactSlot(srcUp2, 0, "b04_disconnect_beta", 6);
                        require(namedCount(chestContainer(level, chestPos), "b04_filter_alpha") == 5,
                                "chest alpha must be unchanged while disconnected");
                        require(countContainer(chestContainer(level, chestPos)) == 5,
                                "chest must hold exactly alpha while disconnected");

                        level.setBlockAndUpdate(middle, pipeState());
                        CatalogTransportBlockEntity freshMiddle = node(level, middle);
                        require(freshMiddle != oldMiddle, "middle BE must be replaced after re-place");
                        require(graph(level).componentAt(source).orElseThrow().nodes().size() == 3,
                                "graph must reconnect after middle re-place");

                        helper.runAfterDelay(60, () -> {
                            Container chest = chestContainer(level, chestPos);
                            require(namedCount(chest, "b04_filter_alpha") == 5, "chest must retain alpha");
                            require(namedCount(chest, "b04_disconnect_beta") == 6, "chest must receive beta after reconnect");
                            require(count(pipeHandler(helper, source, Direction.UP)) == 0, "source pipe drained");
                            require(count(pipeHandler(helper, middle, Direction.UP)) == 0, "middle pipe drained");
                            require(count(pipeHandler(helper, outlet, Direction.UP)) == 0, "outlet pipe drained");

                            level.setBlockAndUpdate(middle, Blocks.AIR.defaultBlockState());

                            IItemHandler srcUp3 = pipeHandler(helper, source, Direction.UP);
                            ItemStack gammaRemainder = srcUp3.insertItem(0, named("b04_drop_gamma", 7), false);
                            require(gammaRemainder.isEmpty(), "source UP must accept gamma payload, got " + gammaRemainder);
                            CatalogTransportBlockEntity oldSource = node(level, source);

                            level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());

                            assertGammaDropped(helper, level, source, 7, "initial drop");
                            require(namedCount(chestContainer(level, chestPos), "b04_filter_alpha") == 5,
                                    "chest alpha must remain after source removal");
                            require(namedCount(chestContainer(level, chestPos), "b04_disconnect_beta") == 6,
                                    "chest beta must remain after source removal");
                            require(count(oldSource.itemHandler(Direction.UP)) == 0,
                                    "removed source inventory must hold zero items");
                            require(oldSource.itemHandler(Direction.UP)
                                            .extractItem(0, 64, false).isEmpty(),
                                    "removed source inventory must not yield any item");
                            require(graphOrNull(level) == null || (!graph(level).contains(source) && !graph(level).contains(middle)),
                                    "graph must exclude removed source");

                            level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
                            helper.runAfterDelay(5, () -> {
                                assertGammaDropped(helper, level, source, 7, "repeat drop");
                                require(countContainer(chestContainer(level, chestPos)) == 11,
                                        "chest must still hold alpha+beta 11 total");

                                discardGammaDrops(helper, level, source);
                                Container cleanupChest = chestContainer(level, chestPos);
                                for (int i = 0; i < cleanupChest.getContainerSize(); i++) {
                                    cleanupChest.setItem(i, ItemStack.EMPTY);
                                }
                                helper.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    private static void assertGammaDropped(GameTestHelper helper, net.minecraft.server.level.ServerLevel level,
                                           BlockPos source, int expected, String label) {
        int sum = gammaEntitySum(helper, level, source);
        require(sum == expected, label + ": expected gamma sum " + expected + ", got " + sum);
        int matched = 0;
        for (var entity : gammaEntities(helper, level, source)) {
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
                ItemStack stack = item.getItem();
                require(ItemStack.isSameItemSameComponents(stack, named("b04_drop_gamma", 1)),
                        label + ": counted entity must be gamma, got " + stack);
                matched += stack.getCount();
            }
        }
        require(matched == expected, label + ": matched gamma count " + matched + " != " + expected);
    }

    private static int gammaEntitySum(GameTestHelper helper, net.minecraft.server.level.ServerLevel level,
                                      BlockPos source) {
        int sum = 0;
        for (var entity : gammaEntities(helper, level, source)) {
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
                sum += item.getItem().getCount();
            }
        }
        return sum;
    }

    private static java.util.List<net.minecraft.world.entity.Entity> gammaEntities(
            GameTestHelper helper, net.minecraft.server.level.ServerLevel level, BlockPos source) {
        return level.getEntities((net.minecraft.world.entity.Entity) null,
                new net.minecraft.world.phys.AABB(source).inflate(2),
                e -> e instanceof net.minecraft.world.entity.item.ItemEntity item
                        && ItemStack.isSameItemSameComponents(item.getItem(), named("b04_drop_gamma", 1)));
    }

    private static void discardGammaDrops(GameTestHelper helper, net.minecraft.server.level.ServerLevel level,
                                          BlockPos source) {
        for (var entity : gammaEntities(helper, level, source)) {
            if (entity instanceof net.minecraft.world.entity.item.ItemEntity item
                    && ItemStack.isSameItemSameComponents(item.getItem(), named("b04_drop_gamma", 1))) {
                item.discard();
            }
        }
    }

    private static BlockState pipeState() {
        var holder = org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks().get(
                net.minecraft.resources.ResourceLocation.parse(
                        "gt6modern:transport/item_pipe/" + PIPE_ID));
        require(holder != null, "missing catalog pipe " + PIPE_ID);
        return holder.get().defaultBlockState();
    }

    private static ItemStack named(String name, int count) {
        ItemStack stack = new ItemStack(Items.GOLD_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static boolean isNamed(ItemStack stack, String name) {
        return !stack.isEmpty()
                && ItemStack.isSameItemSameComponents(stack, named(name, 1));
    }

    private static void requireExactSlot(IItemHandler handler, int slot, String name, int count) {
        if (handler == null) {
            throw new GameTestAssertException("null handler for slot check");
        }
        ItemStack stack = handler.getStackInSlot(slot);
        if (!ItemStack.isSameItemSameComponents(stack, named(name, count))) {
            throw new GameTestAssertException("slot " + slot + " must be exactly " + name + " x" + count + ", got " + stack);
        }
        if (stack.getCount() != count) {
            throw new GameTestAssertException("slot " + slot + " count must be " + count + ", got " + stack.getCount());
        }
    }

    private static int count(IItemHandler handler) {
        if (handler == null) {
            throw new GameTestAssertException("null handler");
        }
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
        }
        return total;
    }

    private static int countContainer(Container container) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            total += container.getItem(i).getCount();
        }
        return total;
    }

    private static int namedCount(Container container, String name) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack st = container.getItem(i);
            if (!st.isEmpty() && isNamed(st, name)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static Container chestContainer(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var chunkNow = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunkNow == null) {
            throw new GameTestAssertException("chunk not loaded for chest at " + pos);
        }
        var be = chunkNow.getBlockEntities().get(pos);
        if (!(be instanceof Container container)) {
            throw new GameTestAssertException("chest BE is not a Container at " + pos);
        }
        return container;
    }

    private static IItemHandler pipeHandler(GameTestHelper helper, BlockPos pos, Direction side) {
        CatalogTransportBlockEntity node = node(helper, pos);
        IItemHandler handler = node.itemHandler(side);
        if (handler == null) {
            throw new GameTestAssertException("no item handler on " + pos + " side " + side);
        }
        return handler;
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos pos) {
        return node(helper.getLevel(), pos);
    }

    private static CatalogTransportBlockEntity node(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var chunkNow = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunkNow == null) {
            throw new GameTestAssertException("chunk not loaded for node at " + pos);
        }
        var be = chunkNow.getBlockEntities().get(pos);
        if (!(be instanceof CatalogTransportBlockEntity catalog)) {
            throw new GameTestAssertException("block entity at " + pos + " is not CatalogTransportBlockEntity");
        }
        return catalog;
    }

    private static TransportLevelGraph graph(net.minecraft.server.level.ServerLevel level) {
        return Gt6TransportNetworks.networkIfPresent(level)
                .orElseThrow(() -> new GameTestAssertException("no transport network present"));
    }

    private static TransportLevelGraph graphOrNull(net.minecraft.server.level.ServerLevel level) {
        return Gt6TransportNetworks.networkIfPresent(level).orElse(null);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
