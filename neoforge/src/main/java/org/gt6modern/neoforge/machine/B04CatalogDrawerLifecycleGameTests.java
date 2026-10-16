// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CatalogDrawerLifecycleGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String CHEST_ID = "gt6modern:machine/storage_item/4000185";

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static CatalogDrawerBlock blockFor(String id) {
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        require(supplier != null, "no registered block for " + id);
        Block block = supplier.get();
        require(block instanceof CatalogDrawerBlock, "not a drawer block: " + id);
        return (CatalogDrawerBlock) block;
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER
                .interact(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                        AttachmentInteraction.configure(NamespacedId.parse(itemId), 0, 0, false))
                .attachment();
    }

    private static ItemStack named(Item base, String name, int count) {
        ItemStack stack = new ItemStack(base, count);
        stack.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name));
        return stack;
    }

    private static String nameOf(ItemStack stack) {
        var name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? "" : name.getString();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void physicallyUnloadedDrawerReloadsWithSavedContentsAndStaleViewsReject(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var cache = level.getChunkSource();
        BlockPos far = new BlockPos(31260, 200, 31260);
        ChunkPos chunkPos = new ChunkPos(far);
        final List<BlockPos> placed = new ArrayList<>();
        final AtomicBoolean cleaned = new AtomicBoolean();

        MachineBlockEntity host = null;
        BlockPos abs = null;
        IItemHandler staleRaw = null;
        IItemHandler staleCovered = null;
        String seededA = "kept_ä";
        String seededB = "kept_ö";
        int countA = 5;
        int countB = 7;

        try {
            require(!level.getForcedChunks().contains(ChunkPos.asLong(chunkPos.x, chunkPos.z)),
                    "far chunk unexpectedly force-loaded");
            cache.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true);
            require(level.getBlockState(far).isAir(), "far fixture position not air");

            CatalogDrawerBlock block = blockFor(CHEST_ID);
            level.setBlock(far, block.defaultBlockState().setValue(CatalogDrawerBlock.FACING, Direction.DOWN), Block.UPDATE_ALL);
            placed.add(far);

            var be = level.getBlockEntity(far);
            require(be instanceof MachineBlockEntity, "no host block entity at far fixture");
            host = (MachineBlockEntity) be;
            require(host.drawer() != null, "no drawer runtime at far fixture");
            abs = far;

            host.drawer().setItem(0, named(Items.DIAMOND, seededA, countA));
            host.drawer().setItem(30, named(Items.EMERALD, seededB, countB));
            host.attachments().install(AttachmentSide.NORTH, filter("minecraft:diamond"));

            staleRaw = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, null);
            staleCovered = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.NORTH);
            require(staleRaw != null, "no raw capability before unload");
            require(staleCovered != null, "no covered capability before unload");

            cache.save(true);
        } catch (RuntimeException e) {
            cleanupFixture(level, placed, cleaned, host);
            throw e;
        }

        final MachineBlockEntity originalHost = host;
        final BlockPos fixturePos = abs;
        final IItemHandler rawView = staleRaw;
        final IItemHandler coveredView = staleCovered;
        final int expectedA = countA;
        final int expectedB = countB;
        final String nameA = seededA;
        final String nameB = seededB;

        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) {
                cleanupFixture(level, placed, cleaned, originalHost);
            }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) {
                cleanupFixture(level, placed, cleaned, originalHost);
            }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                cleanupFixture(level, placed, cleaned, originalHost);
            }
        });

        helper.startSequence()
                .thenWaitUntil(() -> {
                    require(level.getServer().isSameThread(), "chunk probe must run on server thread");
                    require(cache.getChunkNow(chunkPos.x, chunkPos.z) == null,
                            "far drawer chunk was not physically evicted");
                    require(originalHost.isRemoved(), "far drawer block entity was not unloaded");
                })
                .thenExecute(() -> {
                    require(cache.getChunkNow(chunkPos.x, chunkPos.z) == null,
                            "chunk probe force-loaded the far chunk");

                    require(rawView.getStackInSlot(0).isEmpty(), "stale raw exposed unloaded content");
                    require(rawView.extractItem(0, expectedA, true).isEmpty(), "stale raw drained simulate");
                    require(rawView.extractItem(0, expectedA, false).isEmpty(), "stale raw drained executed");
                    require(rawView.insertItem(0, named(Items.DIAMOND, nameA, 1), false).getCount() == 1,
                            "stale raw accepted executed insert");
                    require(rawView.insertItem(0, named(Items.DIAMOND, nameA, 1), true).getCount() == 1,
                            "stale raw accepted simulated insert");
                    require(coveredView.getStackInSlot(0).isEmpty(), "stale covered exposed unloaded content");
                    require(coveredView.extractItem(0, expectedA, true).isEmpty(), "stale covered drained simulate");
                    require(coveredView.insertItem(0, named(Items.DIAMOND, nameA, 1), true).getCount() == 1,
                            "stale covered accepted simulated insert");
                    require(coveredView.extractItem(0, expectedA, false).isEmpty(), "stale covered drained executed");
                    require(coveredView.insertItem(0, named(Items.DIAMOND, nameA, 1), false).getCount() == 1,
                            "stale covered accepted insert");
                    require(cache.getChunkNow(chunkPos.x, chunkPos.z) == null,
                            "stale capability access force-loaded the chunk");

                    require(originalHost.drawer().getItem(0).getCount() == expectedA,
                            "old backing lost count A after unload");
                    require(nameOf(originalHost.drawer().getItem(0)).equals(nameA),
                            "old backing lost component A after unload");
                    require(originalHost.drawer().getItem(30).getCount() == expectedB,
                            "old backing lost count B after unload");
                    require(nameOf(originalHost.drawer().getItem(30)).equals(nameB),
                            "old backing lost component B after unload");
                })
                .thenIdle(25)
                .thenExecute(() -> {
                    require(cache.getChunkNow(chunkPos.x, chunkPos.z) == null,
                            "far chunk reloaded too early for unload tick window");
                    // Explicit load restores a fresh host identity with saved contents.
                    for (int x = chunkPos.x; x <= chunkPos.x; x++) {
                        cache.getChunk(x, chunkPos.z, ChunkStatus.FULL, true);
                    }
                    require(cache.getChunkNow(chunkPos.x, chunkPos.z) != null,
                            "explicit load did not restore the far chunk");

                    var reloaded = level.getBlockEntity(fixturePos);
                    require(reloaded instanceof MachineBlockEntity, "no host block entity after reload");
                    MachineBlockEntity fresh = (MachineBlockEntity) reloaded;
                    require(fresh.facing() == Direction.DOWN, "vertical facing not restored after physical reload");
                    require(fresh != originalHost, "reload reused the old host identity");
                    require(fresh.drawer() != null, "reloaded host has no drawer runtime");
                    require(fresh.drawer().getItem(0).getCount() == expectedA, "reloaded count A wrong");
                    require(nameOf(fresh.drawer().getItem(0)).equals(nameA), "reloaded component A wrong");
                    require(fresh.drawer().getItem(30).getCount() == expectedB, "reloaded count B wrong");
                    require(nameOf(fresh.drawer().getItem(30)).equals(nameB), "reloaded component B wrong");

                    require(rawView.getStackInSlot(0).isEmpty(), "stale raw revived after reload");
                    require(rawView.insertItem(0, named(Items.DIAMOND, nameA, 1), false).getCount() == 1,
                            "stale raw accepted insert after reload");
                    require(coveredView.extractItem(0, expectedA, false).isEmpty(),
                            "stale covered extracted after reload");

                    IItemHandler currentRaw = level.getCapability(Capabilities.ItemHandler.BLOCK, fixturePos, null);
                    require(currentRaw != null, "no current raw capability after reload");
                    ItemStack remainder = currentRaw.insertItem(2, named(Items.DIAMOND, "fresh", 2), false);
                    require(remainder.isEmpty(), "current raw rejected valid insert after reload");
                    require(fresh.drawer().getItem(2).getCount() == 2, "current raw insert did not land");
                    require(rawView.extractItem(0, 1, false).isEmpty(), "stale raw extracted after reload");
                    require(coveredView.insertItem(0, named(Items.DIAMOND, nameA, 1), false).getCount() == 1,
                            "stale covered accepted insert after reload");
                })
                .thenSucceed();
    }

    private static void cleanupFixture(ServerLevel level, List<BlockPos> placed, AtomicBoolean cleaned,
                                       MachineBlockEntity host) {
        if (!cleaned.compareAndSet(false, true)) {
            return;
        }
        try {
            for (BlockPos pos : placed) {
                level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, true);
                var be = level.getBlockEntity(pos);
                if (be instanceof MachineBlockEntity machine) {
                    if (machine.drawer() != null) {
                        machine.drawer().takeContentsForRemoval();
                    }
                }
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        } finally {
            if (host != null && host.drawer() != null) {
                host.drawer().takeContentsForRemoval();
            }
        }
    }
}
