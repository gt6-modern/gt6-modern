// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B04BottleCrateGameTests.*;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BottleCrateLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_bottle_crate")
    public static void bottleCrateSurvivalBreakKeepsOnePortableCarrierAndNativePlacementRestoresComponents(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var wood = BottleCrateState.WOODS.get(3);
            var host = f.crate(f.anchor, wood.machineId(), Direction.WEST);
            ItemStack glass = named(41, "packed glass");
            ItemStack potion = new ItemStack(Items.POTION);
            potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LONG_FIRE_RESISTANCE));
            potion.set(DataComponents.CUSTOM_NAME, Component.literal("packed potion"));
            host.bottleCrate().setItem(1, glass);
            host.bottleCrate().setItem(8, potion);
            var stale = f.level.getCapability(Capabilities.ItemHandler.BLOCK, f.anchor, Direction.UP);
            require(f.actor.gameMode.destroyBlock(f.anchor), "native survival block harvest failed");
            var drops = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.anchor).inflate(1.5));
            require(drops.size() == 1, "crate content scattered or extra carrier dropped");
            ItemStack carrier = drops.getFirst().getItem().copy();
            require(carrier.is(item(wood.machineId()).getItem()) && carrier.getCount() == 1 && carrier.getMaxStackSize() == 1,
                "nonempty portable carrier is not exactly one unstackable crate");
            drops.getFirst().discard();
            require(host.bottleCrate().isEmpty() && stale.extractItem(1, 64, false).isEmpty(), "removed host retained active content");
            f.set(f.anchor.below(), Blocks.STONE.defaultBlockState());
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, carrier.copyWithCount(2));
            require(!click(f.actor, f.anchor.below(), Direction.UP, new Vec3(.5, 1, .5)).consumesAction()
                && f.actor.getMainHandItem().getCount() == 2 && f.level.isEmptyBlock(f.anchor),
                "stacked nonempty portable payload changed world or consumed input");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, carrier);
            require(click(f.actor, f.anchor.below(), Direction.UP, new Vec3(.5, 1, .5)).consumesAction(), "portable native placement failed");
            require(f.actor.getMainHandItem().isEmpty(), "portable placement did not consume its carrier");
            var restored = (MachineBlockEntity) f.level.getBlockEntity(f.anchor);
            require(restored != host && ItemStack.matches(glass, restored.bottleCrate().getItem(1))
                && ItemStack.matches(potion, restored.bottleCrate().getItem(8)), "native replacement lost inventory components");
            require(stale.extractItem(1, 64, false).isEmpty(), "stale view gained access to new host");
            restored.bottleCrate().clearContent();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_bottle_crate")
    public static void bottleCrateEmptySurvivalDropsMergeWithFreshStacksForAllSixWoods(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (var wood : BottleCrateState.WOODS) {
                f.actor.getInventory().clearContent();
                f.crate(f.anchor, wood.machineId(), Direction.NORTH);
                require(f.actor.gameMode.destroyBlock(f.anchor), "empty crate native harvest failed");
                var drops = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.anchor).inflate(1.5));
                require(drops.size() == 1, "empty crate did not produce exactly one drop");
                ItemStack fresh = item(wood.machineId()), recovered = drops.getFirst().getItem().copy();
                int limit = wood.index() == 0 ? 64 : 16;
                require(fresh.getMaxStackSize() == limit && recovered.getCount() == 1
                    && ItemStack.isSameItemSameComponents(fresh, recovered), "empty harvest differs from fresh crate components");
                f.actor.getInventory().setItem(0, fresh.copyWithCount(limit - 1));
                require(f.actor.getInventory().add(recovered) && recovered.isEmpty()
                    && f.actor.getInventory().getItem(0).getCount() == limit, "native inventory did not merge the empty crate drop");
                drops.getFirst().discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_bottle_crate")
    public static void bottleCrateOldOakCoversRemainInactiveAndReturnExactlyOnceOnBreak(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        var original = f.crate(f.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.NORTH);
        var oldCovers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        oldCovers.install(org.gt6modern.core.attachment.AttachmentSide.NORTH,
            org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal", "15"))
                .withConfiguration(org.gt6modern.core.attachment.AttachmentFields.of("strong", "1")));
        oldCovers.install(org.gt6modern.core.attachment.AttachmentSide.UP,
            org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted")));
        oldCovers.refreshHostState(side -> 15);
        var legacy = original.saveWithFullMetadata(f.level.registryAccess());
        var payload = legacy.getCompound("gt6modern_machine");
        payload.remove("catalog_bottle_crate");
        payload.put("covers", oldCovers.savePersistent());
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(f.anchor, original.getBlockState(), legacy,
            f.level.registryAccess());
        require(loaded instanceof MachineBlockEntity, "old Oak host failed to restore");
        f.level.removeBlockEntity(f.anchor);
        f.level.setBlockEntity(loaded);
        MachineBlockEntity host = (MachineBlockEntity) loaded;
        require(host.bottleCrate().isEmpty() && java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values())
                .allMatch(side -> host.attachments().attachment(side).isEmpty())
            && host.saveWithFullMetadata(f.level.registryAccess()).getCompound("gt6modern_machine")
                .getCompound("covers").equals(oldCovers.savePersistent()),
            "generic Oak upgrade lost paid covers, exposed active covers or fabricated bottles");
        require(host.attachments().accessPolicy(org.gt6modern.core.attachment.AttachmentSide.UP).allowsItemInsert(),
            "old shutter still gates public pipe connection policy");
        var handler = f.level.getCapability(Capabilities.ItemHandler.BLOCK, f.anchor, Direction.UP);
        require(handler != null && handler.insertItem(0, named(7, "legacy Oak"), false).isEmpty(), "old shutter gated crate");
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { f.close(); }
        });
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(host.observedServerTicks() >= 3, "no real host ticks occurred");
            require(java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values())
                .allMatch(side -> host.attachments().attachment(side).isEmpty()), "old covers became active or visible");
            for (Direction side : Direction.values()) {
                require(host.getBlockState().getSignal(f.level, f.anchor, side) == 0
                    && host.getBlockState().getDirectSignal(f.level, f.anchor, side) == 0, "old emitter still active");
            }
            require(host.saveWithFullMetadata(f.level.registryAccess()).getCompound("gt6modern_machine")
                .getCompound("covers").equals(oldCovers.savePersistent()), "resave lost old cover data");
            f.level.destroyBlock(f.anchor, true, f.actor);
            var drops = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.anchor).inflate(1.5));
            for (var cover : java.util.List.of(org.gt6modern.neoforge.registration.Gt6Items.REDSTONE_EMITTER_COVER.get(),
                    org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get())) {
                require(drops.stream().filter(entity -> entity.getItem().is(cover))
                    .mapToInt(entity -> entity.getItem().getCount()).sum() == 1, "paid cover was not returned exactly once");
            }
            require(drops.stream().filter(entity -> entity.getItem().is(item(BottleCrateState.WOODS.getFirst().machineId()).getItem()))
                .mapToInt(entity -> entity.getItem().getCount()).sum() == 1, "old Oak break lost portable carrier");
            drops.forEach(ItemEntity::discard);
            require(java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values())
                .allMatch(side -> host.attachments().attachment(side).isEmpty()) && handler.extractItem(0, 64, false).isEmpty(), "removal did not consume ownership");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_bottle_crate")
    public static void bottleCrateTwoServerPlayersCannotWithdrawTheSameStoredStack(GameTestHelper helper) {
        try (Fixture first = new Fixture(helper); Fixture second = new Fixture(helper)) {
            var host = first.crate(first.anchor, BottleCrateState.WOODS.getFirst().machineId(), Direction.NORTH);
            host.bottleCrate().setItem(4, named(37, "single-owner batch"));
            clickCell(first.actor, first.anchor, 4);
            clickCell(second.actor, first.anchor, 4);
            require(first.actor.getMainHandItem().getCount() == 37 && second.actor.getMainHandItem().isEmpty()
                && host.bottleCrate().isEmpty(), "two server-authoritative clicks duplicated a stack");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650, batch = "b04_bottle_crate")
    public static void bottleCratePhysicallyUnloadsAndRestoresNineSlotsWithOldCapabilityDisabled(GameTestHelper helper) {
        var level = helper.getLevel();
        var cache = level.getChunkSource();
        BlockPos far = new BlockPos(32160, 200, 32160);
        ChunkPos chunk = new ChunkPos(far);
        require(!level.getForcedChunks().contains(chunk.toLong()), "fixture chunk already forced");
        cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
        require(level.isEmptyBlock(far), "far fixture occupied");
        AtomicBoolean cleaned = new AtomicBoolean();
        helper.testInfo.addListener(new GameTestListener() {
            private void cleanup() {
                if (!cleaned.compareAndSet(false, true)) return;
                cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
                if (level.getBlockEntity(far) instanceof MachineBlockEntity be && be.bottleCrate() != null) be.bottleCrate().clearContent();
                level.setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
            }
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup(); }
        });
        level.setBlockAndUpdate(far, block(BottleCrateState.WOODS.get(4).machineId()).setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        MachineBlockEntity old = (MachineBlockEntity) level.getBlockEntity(far);
        for (int slot = 0; slot < 9; slot++) old.bottleCrate().setItem(slot, named(slot + 3, "unload-" + slot));
        var cached = level.getCapability(Capabilities.ItemHandler.BLOCK, far, Direction.DOWN);
        require(cached != null, "pre-unload capability absent");
        cache.save(true);
        helper.startSequence().thenWaitUntil(() -> {
            require(cache.getChunkNow(chunk.x, chunk.z) == null && old.isRemoved(), "waiting for physical chunk eviction");
        }).thenExecute(() -> {
            require(cached.getStackInSlot(0).isEmpty() && cached.extractItem(0, 64, false).isEmpty(), "old handler reads unloaded crate");
            require(cached.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 5), false).getCount() == 5, "old handler inserts after unload");
            require(cache.getChunkNow(chunk.x, chunk.z) == null, "old capability forced chunk load");
        }).thenIdle(25).thenExecute(() -> {
            cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
            require(level.getBlockEntity(far) instanceof MachineBlockEntity restored && restored != old, "fresh host did not restore");
            var restored = (MachineBlockEntity) level.getBlockEntity(far);
            require(restored.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "facing lost after reload");
            for (int slot = 0; slot < 9; slot++) require(ItemStack.matches(named(slot + 3, "unload-" + slot), restored.bottleCrate().getItem(slot)),
                "reload changed slot " + slot);
            require(cached.extractItem(0, 64, false).isEmpty(), "old handler reattached to fresh block entity");
        }).thenSucceed();
    }
}
