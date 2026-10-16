// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ExtenderSignalGameTests.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04ExtenderSignalLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_extender_signals")
    public void realSignalChainWorksCyclesTerminateAndReplacedHostIsRejected(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 3, 3));
        List<BlockPos> owned = new ArrayList<>();
        try {
            var first = place(level, pos, 30755, owned);
            var second = place(level, pos.east(), 30755, owned);
            set(level, pos.east(2), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 6), owned);
            equal(6, first.extender().comparatorOn(Direction.WEST), "two real bridges must not be blanket-rejected");
            // Weak bridge inputs physically reflect. Adjacent bridges form an actual query cycle.
            equal(0, first.getBlockState().getSignal(level, pos, Direction.WEST), "cyclic weak query terminates");
            set(level, pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), owned);
            equal(15, first.getBlockState().getSignal(level, pos, Direction.WEST), "reentry flag clears after cycle");
            equal(0, second.extender().weakSignal(Direction.EAST), "replaced host rejects held runtime");
            equal(0, second.extender().comparatorOn(Direction.WEST), "replaced host rejects held analog runtime");
            var disabled = place(level, pos.east(), 30000, owned);
            disabled.attachments().install(AttachmentSide.WEST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal", "15")));
            equal(15, level.getSignal(pos.east(), Direction.EAST), "disabled-profile cover remains a redstone source");
            equal(0, first.extender().comparatorOn(Direction.WEST), "disabled extender analog is zero, not cover fallback");
            set(level, pos, Blocks.AIR.defaultBlockState(), owned);
            equal(0, first.extender().weakSignal(Direction.WEST), "removed host rejects cached reference");
        } finally { cleanup(level, owned); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_extender_signals")
    public void naturalTicksRefreshComparatorBehindSolidAfterInputChanges(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 3, 4));
        List<BlockPos> owned = new ArrayList<>();
        var host = place(level, pos, 30755, owned);
        BlockPos input = pos.east(), consumer = pos.west(2);
        set(level, input, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 3), owned);
        set(level, pos.west(), Blocks.STONE.defaultBlockState(), owned);
        set(level, consumer.below(), Blocks.STONE.defaultBlockState(), owned);
        set(level, consumer, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST), owned);
        helper.runAfterDelay(119, () -> cleanup(level, owned));
        helper.startSequence()
            .thenWaitUntil(() -> equal(3, ((ComparatorBlockEntity) level.getBlockEntity(consumer)).getOutputSignal(), "natural initial comparator"))
            .thenExecute(() -> level.setBlockAndUpdate(input, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 7)))
            .thenWaitUntil(() -> equal(7, ((ComparatorBlockEntity) level.getBlockEntity(consumer)).getOutputSignal(), "natural changed comparator"))
            .thenExecute(() -> level.removeBlock(input, false))
            .thenWaitUntil(() -> equal(0, ((ComparatorBlockEntity) level.getBlockEntity(consumer)).getOutputSignal(), "natural removal comparator"))
            .thenExecute(() -> cleanup(level, owned))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_extender_signals_unload")
    public void extenderDoubleChestPartnerUnloadAndFullReconstruction(GameTestHelper helper) {
        unloadedDoubleChest(helper, 30255);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_extender_signals_unload")
    public void bridgeDoubleChestPartnerUnloadAndFullReconstruction(GameTestHelper helper) {
        unloadedDoubleChest(helper, 30755);
    }

    private static void unloadedDoubleChest(GameTestHelper helper, int legacyId) {
        var level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int cx = (origin.getX() >> 4) + 256 + (legacyId == 30755 ? 16 : 0);
        int cz = (origin.getZ() >> 4) + 256;
        BlockPos chest = new BlockPos((cx << 4) + 15, 200, (cz << 4) + 8);
        BlockPos partner = chest.east(), hostPos = chest.west();
        int anchor = cx - 2;
        require(!level.getForcedChunks().contains(ChunkPos.asLong(anchor, cz))
            && !level.getForcedChunks().contains(ChunkPos.asLong(cx + 1, cz)), "existing fixture force ticket");
        List<BlockPos> owned = new ArrayList<>();
        boolean[] cleaned = {false};
        Runnable cleanup = () -> {
            if (cleaned[0]) return;
            cleaned[0] = true;
            try {
                for (BlockPos pos : owned) {
                    level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                    if (level.getBlockEntity(pos) instanceof ChestBlockEntity container) container.clearContent();
                }
                cleanup(level, owned);
            } finally {
                level.setChunkForced(anchor, cz, false);
                level.setChunkForced(cx + 1, cz, false);
            }
        };
        level.setChunkForced(anchor, cz, true);
        level.setChunkForced(cx + 1, cz, true);
        helper.runAfterDelay(599, cleanup);
        try {
            level.getChunk(cx, cz);
            level.getChunk(cx + 1, cz);
            set(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.LEFT), owned);
            set(level, partner, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.RIGHT), owned);
            var oldPartner = (ChestBlockEntity) level.getBlockEntity(partner);
            var firstChest = (ChestBlockEntity) level.getBlockEntity(chest);
            for (int slot = 0; slot < 27; slot++) {
                firstChest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
                oldPartner.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            firstChest.setChanged(); oldPartner.setChanged();
            var oldHost = place(level, hostPos, legacyId, owned);
            oldHost.extender().setFront(Direction.EAST);
            oldHost.extender().setSecond(Direction.UP);
            oldHost.attachments().install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            oldHost.extender().tickSignals();
            equal(15, oldHost.extender().comparatorOn(Direction.WEST), "full double-chest initial analog");
            level.getChunkSource().save(true);
            level.setChunkForced(cx + 1, cz, false);
            helper.startSequence()
                .thenWaitUntil(() -> {
                    require(level.getChunkSource().getChunkNow(cx + 1, cz) == null, "partner still FULL");
                    require(level.getChunkSource().getChunkNow(cx, cz) != null, "host unexpectedly absent");
                })
                .thenExecuteFor(45, () -> {
                    oldHost.extender().tickSignals();
                    equal(0, oldHost.extender().comparatorOn(Direction.WEST), "absent double-chest partner must not be read");
                    require(level.getChunkSource().getChunkNow(cx + 1, cz) == null, "analog query loaded partner");
                })
                .thenExecute(() -> level.setChunkForced(anchor, cz, false))
                .thenWaitUntil(() -> {
                    require(level.getChunkSource().getChunkNow(cx, cz) == null, "host still FULL");
                    require(level.getChunkSource().getChunkNow(cx + 1, cz) == null, "partner still FULL");
                    require(oldHost.isRemoved() && oldPartner.isRemoved(), "old BEs not physically removed");
                })
                .thenExecute(() -> {
                    equal(0, oldHost.extender().comparatorOn(Direction.WEST), "old host after physical unload");
                    level.setChunkForced(anchor, cz, true);
                    level.setChunkForced(cx + 1, cz, true);
                    level.getChunk(cx, cz); level.getChunk(cx + 1, cz);
                })
                .thenWaitUntil(() -> {
                    var chunk = level.getChunkSource().getChunkNow(cx, cz);
                    var partnerChunk = level.getChunkSource().getChunkNow(cx + 1, cz);
                    require(chunk != null && partnerChunk != null, "explicit reload incomplete");
                    require(chunk.getBlockEntities().get(hostPos) instanceof MachineBlockEntity, "new host absent");
                    require(partnerChunk.getBlockEntities().get(partner) instanceof ChestBlockEntity, "new partner absent");
                })
                .thenExecute(() -> {
                    try {
                        var restored = (MachineBlockEntity) level.getBlockEntity(hostPos);
                        require(restored != oldHost, "host identity not reconstructed");
                        require(restored.extender().front() == Direction.EAST && restored.extender().second() == Direction.UP, "saved facings changed");
                        require(restored.attachments().attachment(AttachmentSide.NORTH).isPresent(), "saved cover absent");
                        restored.extender().tickSignals();
                        equal(15, restored.extender().comparatorOn(Direction.WEST), "restored double-chest analog");
                        equal(0, oldHost.extender().comparatorOn(Direction.WEST), "held old runtime gained access to replacement");
                        equal(64, ((ChestBlockEntity) level.getBlockEntity(partner)).getItem(0).getCount(), "analog read altered inventory");
                    } finally { cleanup.run(); }
                })
                .thenSucceed();
        } catch (RuntimeException failure) { cleanup.run(); throw failure; }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }
}
