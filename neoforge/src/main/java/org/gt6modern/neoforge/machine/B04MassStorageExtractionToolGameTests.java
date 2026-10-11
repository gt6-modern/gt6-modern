// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.Host;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.content.MaterialFormKeys;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassStorageExtractionToolGameTests {

    private static final BlockPos REL = new BlockPos(3, 2, 3);
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private B04MassStorageExtractionToolGameTests() {
    }

static Host fresh(GameTestHelper helper, String tool, int whole, long partial) {
    cleanup(helper);
    Host host = B04MassStorageToolGameTests.host(helper, tool);
    CatalogMassStorageRuntime runtime = host.machine().massStorage();
    CatalogMassStorageRuntime standalone = new CatalogMassStorageRuntime(
            runtime.capacity(), () -> {}, () -> true);
    standalone.insert(new ItemStack(Items.IRON_INGOT, 1), false);
    CompoundTag tag = standalone.save(helper.getLevel().registryAccess());
    tag.putInt("whole", whole);
    tag.putLong("partial", partial);
    var registries = helper.getLevel().registryAccess();
    runtime.load(tag, registries);
    return host;
}

static void cleanup(GameTestHelper helper) {
    var level = helper.getLevel();
    BlockEntity be = level.getBlockEntity(helper.absolutePos(REL));
    if (be instanceof MachineBlockEntity machine && machine.massStorage() != null) {
        machine.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.NORTH);
        CatalogMassStorageRuntime runtime = machine.massStorage();
        var registries = level.registryAccess();
        runtime.load(new CatalogMassStorageRuntime(
                runtime.capacity(), () -> {}, () -> true).save(registries), registries);
    }
    B04MassStorageToolGameTests.cleanup(helper);
}

    private static int chunkCount(Host host) {
        int total = 0;
        Player player = host.player();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (key != null && key.toString()
                    .equals(MaterialFormKeys.formItemId("chunk_gt").toString())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @GameTest(template = TEMPLATE)
    public static void pincersKeepWholeAndResidual(GameTestHelper helper) {
        try {
            for (boolean sneak : new boolean[] { false, true }) {
                Host h = fresh(helper, "pincers", 5, U / 4 + U / 36);
                h.player().setShiftKeyDown(sneak);
                ItemStack held = h.player().getMainHandItem().copy();

                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                        Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));
                B04MassStorageToolGameTests.assertWear(helper,
                        h.player().getMainHandItem(), held, 1);
                CatalogMassStorageRuntime runtime = h.machine().massStorage();
                helper.assertTrue(runtime.wholeCount() == 5
                        && runtime.partialUnits() == U / 36
                        && runtime.filterStack().is(Items.IRON_INGOT),
                        "pincers should preserve whole+residual and iron filter");
                helper.assertTrue(chunkCount(h) == 1,
                        "pincers first click should yield one chunk");

                ItemStack held2 = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                        Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));
                B04MassStorageToolGameTests.assertWear(helper,
                        h.player().getMainHandItem(), held2, 1);
                helper.assertTrue(chunkCount(h) == 1,
                        "pincers second click should not add chunks");
                helper.assertTrue(runtime.wholeCount() == 5 && runtime.partialUnits() == U / 36,
                        "pincers second click should keep whole+residual");

                runtime.setMode(MassStorageState.MODE_SEALED);
                ItemStack held3 = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                        Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));
                B04MassStorageToolGameTests.assertWear(helper,
                        h.player().getMainHandItem(), held3, 0);
                helper.assertTrue(runtime.wholeCount() == 5 && runtime.partialUnits() == U / 36
                        && runtime.filterStack().is(Items.IRON_INGOT),
                        "sealed pincers should not modify storage");

                runtime.setMode(0);
                h.machine().attachments().install(
                        org.gt6modern.core.attachment.AttachmentSide.NORTH,
                        org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
                ItemStack held4 = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND,
                        Direction.NORTH, B04MassStorageToolGameTests.northCenter(h));
                B04MassStorageToolGameTests.assertWear(helper,
                        h.player().getMainHandItem(), held4, 0);
                helper.assertTrue(runtime.wholeCount() == 5 && runtime.partialUnits() == U / 36
                        && runtime.filterStack().is(Items.IRON_INGOT),
                        "shuttered pincers should not modify storage");
            }
        } finally {
            cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void softHammerWorldDropsAndEmptyFilterReset(GameTestHelper helper) {
        net.minecraft.world.phys.AABB dropArea =
                new net.minecraft.world.phys.AABB(helper.absolutePos(REL)).inflate(2);
        String chunkId = MaterialFormKeys.formItemId("chunk_gt").toString();
        try {
            Host host = fresh(helper, "softhammer", 65, U / 4 + U / 36);
            CatalogMassStorageRuntime runtime = host.machine().massStorage();
            ItemStack held = host.player().getItemInHand(InteractionHand.MAIN_HAND);
            ItemStack before = held.copy();

            B04MassStorageToolGameTests.click(
                    host, InteractionHand.MAIN_HAND, Direction.NORTH,
                    B04MassStorageToolGameTests.northCenter(host));

            B04MassStorageToolGameTests.assertWear(helper, held, before, 20L);

            java.util.List<net.minecraft.world.entity.item.ItemEntity> drops =
                    helper.getLevel().getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class, dropArea);
            int ironTotal = 0;
            int chunkTotal = 0;
            int ironEntities = 0;
            int chunkEntities = 0;
            net.minecraft.core.BlockPos hostPos = host.abs();
            for (net.minecraft.world.entity.item.ItemEntity entity : drops) {
                ItemStack stack = entity.getItem();
                if (stack.is(Items.IRON_INGOT)) {
                    ironTotal += stack.getCount();
                    ironEntities++;
                    helper.assertTrue(entity.getDeltaMovement().lengthSqr() == 0.0D,
                            "iron ingot entity should have zero velocity");
                    helper.assertTrue(
                            entity.getX() == hostPos.getX() + 0.5D
                                    && entity.getY() == hostPos.getY() + 0.5D
                                    && entity.getZ() == hostPos.getZ() - 0.5D,
                            "iron ingot entity at wrong position: "
                                    + entity.getX() + "," + entity.getY() + "," + entity.getZ());
                } else {
                    ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (key != null && key.toString().equals(chunkId)) {
                        chunkTotal += stack.getCount();
                        chunkEntities++;
                        helper.assertTrue(
                                entity.getX() == hostPos.getX() + 0.5D
                                        && entity.getY() == hostPos.getY() + 0.5D
                                        && entity.getZ() == hostPos.getZ() + 0.5D,
                                "chunk_gt entity at wrong position: "
                                        + entity.getX() + "," + entity.getY() + "," + entity.getZ());
                    }
                }
            }
            helper.assertTrue(ironTotal == 65,
                    "expected 65 iron ingots at front NORTH center but got " + ironTotal);
            helper.assertTrue(chunkTotal == 1,
                    "expected 1 chunk_gt at block center but got " + chunkTotal);
            helper.assertTrue(ironEntities == 2,
                    "expected 2 iron ingot entities but got " + ironEntities);
            helper.assertTrue(chunkEntities == 1,
                    "expected 1 chunk_gt entity but got " + chunkEntities);

            helper.assertTrue(runtime.wholeCount() == 0,
                    "whole should be 0 but was " + runtime.wholeCount());
            helper.assertTrue(runtime.partialUnits() == U / 36L,
                    "partial should be U/36 but was " + runtime.partialUnits());
            helper.assertTrue(runtime.filterStack().is(Items.IRON_INGOT),
                    "IRON filter should be retained");

            Host empty = fresh(helper, "softhammer", 0, 0);
            runtime = empty.machine().massStorage();
            helper.assertTrue(runtime.filterStack().is(Items.IRON_INGOT),
                    "IRON filter should be present before click");
            held = empty.player().getItemInHand(InteractionHand.MAIN_HAND);
            before = held.copy();

            B04MassStorageToolGameTests.click(
                    empty, InteractionHand.MAIN_HAND, Direction.NORTH,
                    B04MassStorageToolGameTests.northCenter(empty));

            B04MassStorageToolGameTests.assertWear(helper, held, before, 20L);
            helper.assertTrue(runtime.filterStack().isEmpty(),
                    "filter should be empty after manual reset");
            helper.assertTrue(runtime.wholeCount() == 0,
                    "whole should be 0 but was " + runtime.wholeCount());
            helper.assertTrue(runtime.partialUnits() == 0,
                    "partial should be 0 but was " + runtime.partialUnits());
            helper.assertTrue(runtime.mode() == 0, "mode should be 0 but was " + runtime.mode());
        } finally {
            java.util.List<net.minecraft.world.entity.item.ItemEntity> leftovers =
                    helper.getLevel().getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class, dropArea);
            for (net.minecraft.world.entity.item.ItemEntity entity : leftovers) {
                ItemStack stack = entity.getItem();
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (stack.is(Items.IRON_INGOT)
                        || (key != null && key.toString().equals(chunkId))) {
                    entity.discard();
                }
            }
            cleanup(helper);
        }
        helper.succeed();
    }
    // ==== inserted into B04MassStorageExtractionToolGameTests ====

    @GameTest(template = TEMPLATE)
    public static void creativeFullInventoryCancelledDropKeepsPartial(GameTestHelper helper) {
        Host host = fresh(helper, "pincers", 5,
                (U / 4) + (U / 36));
        var player = host.player();
        player.setGameMode(GameType.CREATIVE);

        boolean registered = false;
        Probe probe = null;
        try {
            // keep selected slot empty of pincers; fill main 1..35 and off hand with STONE64
            for (int slot = 1; slot <= 35; slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            }
            player.getInventory().offhand.set(0, new ItemStack(Items.STONE, 64));

            var held = player.getMainHandItem().copy();
            if (chunkCount(host) != 0) {
                helper.fail("expected zero chunks in inventory before click");
            }

            var cached = helper.getLevel().getCapability(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    host.abs(), Direction.UP);
            if (cached == null) {
                helper.fail("expected cached ItemHandler capability");
            }

            probe = new Probe(host, cached);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(probe);
            registered = true;

            // first real click -> cancelled
            B04MassStorageToolGameTests.click(host, InteractionHand.MAIN_HAND, Direction.NORTH, B04MassStorageToolGameTests.northCenter(host));

            if (probe.calls != 1) {
                helper.fail("probe.calls expected 1, got " + probe.calls);
            }
            assertStored(helper, host, 5, (U / 4) + (U / 36));
            if (chunkCount(host) != 0) {
                helper.fail("expected zero chunks after cancelled click");
            }
            assertNoChunkNear(helper, host);
            B04MassStorageToolGameTests.assertWear(helper, player.getMainHandItem(), held, 0L);

            // second real click -> allowed
            probe.cancel = false;
            B04MassStorageToolGameTests.click(host, InteractionHand.MAIN_HAND, Direction.NORTH, B04MassStorageToolGameTests.northCenter(host));

            if (probe.calls != 2) {
                helper.fail("probe.calls expected 2, got " + probe.calls);
            }
            assertStored(helper, host, 5, (U / 36));
            if (chunkCount(host) != 0) {
                helper.fail("expected zero chunks after allowed click");
            }
            assertExactlyOneChunkNear(helper, host);
            B04MassStorageToolGameTests.assertWear(helper, player.getMainHandItem(), held, 0L);

            if (!ItemStack.isSameItemSameComponents(player.getMainHandItem(), held)
                    || player.getMainHandItem().getCount() != held.getCount()) {
                helper.fail("main hand held mismatch");
            }
        } finally {
            if (registered && probe != null) {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(probe);
            }
            discardChunkEntities(helper, host);
            cleanup(helper);
        }
        helper.succeed();
    }

    private static void assertStored(GameTestHelper helper, Host host, int whole, long partial) {
        CompoundTag tag = host.machine().massStorage()
                .save(helper.getLevel().registryAccess());
        if (tag.getInt("whole") != whole || tag.getLong("partial") != partial) {
            helper.fail("stored mismatch: whole=" + tag.getInt("whole")
                    + " partial=" + tag.getLong("partial")
                    + " expected whole=" + whole + " partial=" + partial);
        }
    }

    private static void assertNoChunkNear(GameTestHelper helper, Host host) {
        var box = chunkBox(helper, host);
        for (var entity : helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, box)) {
            if (isChunk(entity.getItem())) {
                helper.fail("unexpected chunk entity near machine (cancelled click)");
            }
        }
    }

    private static void assertExactlyOneChunkNear(GameTestHelper helper, Host host) {
        int count = 0;
        for (var entity : helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, chunkBox(helper, host))) {
            if (isChunk(entity.getItem())) {
                count += entity.getItem().getCount();
            }
        }
        if (count != 1) {
            helper.fail("expected exactly one chunk entity, got " + count);
        }
    }

    private static void discardChunkEntities(GameTestHelper helper, Host host) {
        for (var entity : helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, chunkBox(helper, host))) {
            if (isChunk(entity.getItem())) {
                entity.discard();
            }
        }
    }

    private static net.minecraft.world.phys.AABB chunkBox(GameTestHelper helper, Host host) {
        return new net.minecraft.world.phys.AABB(host.abs()).inflate(2.0D);
    }

    private static boolean isChunk(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null
                && key.toString().equals(MaterialFormKeys.formItemId("chunk_gt").toString());
    }

    public static final class Probe {

        private final Host host;
        private final net.neoforged.neoforge.items.IItemHandler cached;
        public volatile boolean cancel = true;
        public volatile int calls;

        Probe(Host host, net.neoforged.neoforge.items.IItemHandler cached) {
            this.host = host;
            this.cached = cached;
        }

        @net.neoforged.bus.api.SubscribeEvent
        public void onEntityJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
            var level = event.getLevel();
            if (level == null || level != host.helper().getLevel()) {
                return;
            }
            if (!(event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity itemEntity)) {
                return;
            }
            if (!isChunk(itemEntity.getItem())) {
                return;
            }
            var pos = itemEntity.position();
            if (pos.x != host.abs().getX()
                    || pos.y != host.abs().getY()
                    || pos.z != host.abs().getZ() - 1.0D) {
                return;
            }

            calls++;
            if (host.machine().massStorage().canUseTools()) {
                host.helper().fail("runtime.canUseTools expected false in probe");
            }
            if (!cached.extractItem(1, 64, false).isEmpty()) {
                host.helper().fail("cached.extractItem expected empty stack in probe");
            }
            if (cancel) {
                event.setCanceled(true);
            }
        }
    }

}
