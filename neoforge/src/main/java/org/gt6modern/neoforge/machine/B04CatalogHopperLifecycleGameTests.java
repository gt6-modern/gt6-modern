// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.machine.CatalogHopperBlock;
import org.gt6modern.neoforge.machine.CatalogHopperRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CatalogHopperLifecycleGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_catalog_hopper_lifecycle";
    private static final int TIMEOUT = 600;
    private static final BlockPos HOPPER_POS = new BlockPos(48004, 200, 48004);
    private static final String HOPPER_ID = "gt6modern:machine/storage_item/8200191";

    private B04CatalogHopperLifecycleGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void hopperSurvivesPhysicalChunkUnloadReload(GameTestHelper helper) {
        var level = helper.getLevel();
        int cx = HOPPER_POS.getX() >> 4;
        int cz = HOPPER_POS.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }

        BlockState[] originalState = new BlockState[1];
        boolean[] owned = new boolean[1];
        boolean[] cleaned = new boolean[1];

        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                level.getChunk(cx, cz);
                if (owned[0]) {
                    if (level.getBlockEntity(HOPPER_POS) instanceof MachineBlockEntity be
                            && be.hopper() != null) {
                        be.hopper().takeContentsForRemoval();
                    }
                    level.setBlockAndUpdate(HOPPER_POS,
                            originalState[0] != null ? originalState[0] : Blocks.AIR.defaultBlockState());
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                cleanup.run();
            }
        });

        LevelChunk[] oldChunk = new LevelChunk[1];
        MachineBlockEntity[] oldBE = new MachineBlockEntity[1];
        IItemHandler[] oldNorth = new IItemHandler[1];
        IItemHandler[] oldNull = new IItemHandler[1];

        level.setChunkForced(cx, cz, true);
        require(level.getForcedChunks().contains(chunkKey), "force ticket not registered");

        originalState[0] = level.getBlockState(HOPPER_POS);
        require(originalState[0].isAir(), "fixture position not air; refusing to overwrite");
        oldChunk[0] = level.getChunk(cx, cz);

        Block hopperBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(HOPPER_ID));
        require(hopperBlock != Blocks.AIR, "hopper block not registered: " + HOPPER_ID);
        require(hopperBlock instanceof CatalogHopperBlock, "registered block is not CatalogHopperBlock");

        BlockState state = hopperBlock.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP);
        level.setBlock(HOPPER_POS, state, Block.UPDATE_ALL);
        owned[0] = true;

        require(level.getBlockEntity(HOPPER_POS) instanceof MachineBlockEntity, "no MachineBlockEntity after placement");
        oldBE[0] = (MachineBlockEntity) level.getBlockEntity(HOPPER_POS);
        CatalogHopperRuntime hopper = oldBE[0].hopper();
        require(hopper != null, "hopper runtime missing");
        require(hopper.getMode() == 64, "unexpected initial mode");

        ItemStack seed = new ItemStack(Items.STONE, 64);
        seed.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("namedSTONE64"));
        hopper.setItem(1, seed);
        hopper.setMode(8);
        require(hopper.getMode() == 8, "mode not 8 after set");
        require(hopper.getItem(0).isEmpty(), "first slot not empty");

        oldNorth[0] = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, HOPPER_POS, Direction.NORTH);
        oldNull[0] = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, HOPPER_POS, null);
        require(oldNorth[0] != null, "NORTH item handler null");
        require(oldNull[0] != null, "null-side item handler null");

        level.getChunkSource().save(true);
        level.setChunkForced(cx, cz, false);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk still loaded");
                    }
                    if (!oldBE[0].isRemoved()) {
                        throw new GameTestAssertException("old BE not removed after unload");
                    }
                })
                .thenExecute(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk reloaded after unload");
                    }
                    assertStale(oldNorth[0], "NORTH");
                    assertStale(oldNull[0], "null");
                    assertBackingLast(oldBE[0], 64);
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk reloaded after post-idle stale assertions");
                    }
                })
                .thenIdle(45)
                .thenExecute(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk reloaded during idle window");
                    }
                    assertStale(oldNorth[0], "NORTH post-idle");
                    assertStale(oldNull[0], "null post-idle");
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk reloaded after post-idle stale assertions");
                    }
                })
                .thenExecute(() -> {
                    level.setChunkForced(cx, cz, true);
                    level.getChunk(cx, cz);
                })
                .thenWaitUntil(() -> {
                    LevelChunk chunkNow = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunkNow == null) {
                        throw new GameTestAssertException("chunk not loaded after reload");
                    }
                    if (chunkNow == oldChunk[0]) {
                        throw new GameTestAssertException("old chunk identity retained");
                    }
                    if (!(chunkNow.getBlockEntities().get(HOPPER_POS) instanceof MachineBlockEntity fresh)
                            || fresh == oldBE[0]) {
                        throw new GameTestAssertException("fresh BE identity not established");
                    }
                })
                .thenExecute(() -> {
                    require(level.getBlockEntity(HOPPER_POS) instanceof MachineBlockEntity, "fresh BE missing");
                    MachineBlockEntity fresh = (MachineBlockEntity) level.getBlockEntity(HOPPER_POS);
                    require(fresh != oldBE[0], "old BE identity retained");
                    require(!fresh.isRemoved(), "fresh BE removed");
                    CatalogHopperRuntime freshHopper = fresh.hopper();
                    require(freshHopper != null, "fresh hopper runtime missing");
                    require(freshHopper.getMode() == 8, "mode not 8 after reload");
                    assertFullStone64(freshHopper.getItem(1));
                    require(freshHopper.getItem(0).isEmpty(), "first slot not empty");

                    assertStale(oldNorth[0], "NORTH post-reload");
                    assertStale(oldNull[0], "null post-reload");

                    IItemHandler freshNorth = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, HOPPER_POS, Direction.NORTH);
                    require(freshNorth != null, "fresh NORTH handler null");

                    ItemStack insert3 = new ItemStack(Items.STONE, 3);
                    insert3.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("namedSTONE3"));
                    ItemStack sim = freshNorth.insertItem(0, insert3.copy(), true);
                    require(sim.isEmpty(), "simulated insert mutated/returned: " + sim.getCount());
                    require(freshHopper.getItem(0).isEmpty(), "first slot not empty after simulated insert");
                    assertFullStone64(freshHopper.getItem(1));

                    ItemStack real = freshNorth.insertItem(0, insert3.copy(), false);
                    require(real.isEmpty(), "real insert returned: " + real.getCount());
                    ItemStack source = freshHopper.getItem(0);
                    require(ItemStack.isSameItemSameComponents(source, insert3), "source identity changed");
                    require(source.getCount() == 3, "source count " + source.getCount());
                    assertFullStone64(freshHopper.getItem(1));
                    require(source.getCount() + 64 == 67, "total count mismatch");
                })
                .thenExecute(cleanup)
                .thenSucceed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void assertStale(IItemHandler handler, String label) {
        require(handler.getSlots() == 2, label + " stale handler slot count changed");
        require(handler.getStackInSlot(0).isEmpty(), label + " stale view0 not empty");
        require(handler.getStackInSlot(1).isEmpty(), label + " stale view1 not empty");
        ItemStack insert = new ItemStack(Items.STONE, 1);
        insert.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("namedSTONE64"));
        require(handler.insertItem(0, insert, true).getCount() == 1, label + " stale simulate insert accepted");
        require(handler.insertItem(0, insert, false).getCount() == 1, label + " stale real insert accepted");
        require(handler.extractItem(1, 1, true).isEmpty(), label + " stale simulate extract nonempty");
        require(handler.extractItem(1, 1, false).isEmpty(), label + " stale real extract nonempty");
    }

    private static void assertBackingLast(MachineBlockEntity be, int expected) {
        CatalogHopperRuntime hopper = be.hopper();
        require(hopper != null, "old hopper runtime missing");
        assertFullStone64(hopper.getItem(1));
        require(hopper.getItem(1).getCount() == expected, "old backing last count changed");
    }

    private static void assertFullStone64(ItemStack stack) {
        ItemStack expected = new ItemStack(Items.STONE, 64);
        expected.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("namedSTONE64"));
        require(!stack.isEmpty(), "expected namedSTONE64 but empty");
        require(stack.getCount() == 64, "expected 64 but got " + stack.getCount());
        require(ItemStack.isSameItemSameComponents(stack, expected), "stack identity changed: " + stack);
    }
}
