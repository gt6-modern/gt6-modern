// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Native L133 actions. Embedded connections exercise server authority, not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ReinforcedWoodChestGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos REL = new BlockPos(3, 2, 3);
    static final String LEAD_CHEST = "gt6modern:machine/storage_item/500178";
    static final List<String> MATERIALS = List.of("lead", "gold", "tungsten", "octine", "lumium", "infinity");
    private B04ReinforcedWoodChestGameTests() { }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static List<MachineCatalogEntry> entries() {
        return MaterialChestLockerVariant.all().stream().filter(MaterialChestLockerVariant::woodChest).map(MaterialChestLockerVariant::entry)
            .sorted(Comparator.comparingInt(MachineCatalogEntry::legacyId)).toList();
    }
    static MachineCatalogEntry entry(String material) {
        return entries().stream().filter(e -> e.materialId().equals("gt6modern:" + material)).findFirst().orElseThrow();
    }
    static List<MachineCatalogEntry> representatives() {
        var result = new ArrayList<MachineCatalogEntry>();
        for (String material : MATERIALS) result.add(entry(material));
        return List.copyOf(result);
    }
    static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing item " + id); return stack;
    }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, MachineCatalogEntry entry, Direction facing) {
        var state = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState();
        state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        level.setBlockAndUpdate(pos, state);
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing native host " + entry.id());
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return B04StorageInserterGameTests.player(level, pos); }
    static void close(ServerPlayer actor) { B04StorageInserterGameTests.closePlayer(actor); }
    static InteractionResult click(ServerPlayer actor, BlockPos pos, Direction side) {
        return B04StorageInserterGameTests.click(actor, pos, side, InteractionHand.MAIN_HAND);
    }
    static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("reinforced wood Chest " + role)); return stack;
    }
    static void assertWork(ItemStack before, ItemStack after, String action, long work) {
        ItemStack expected = before.copy();
        ToolItemStateAdapter.write(expected, ToolItemStateAdapter.prepareUse(expected, action, work, RandomSource.create(42)).orElseThrow());
        require(ItemStack.matches(expected, after), "wrong " + action + " work/components for " + work);
    }
    private static void cleanupWhenFinished(GameTestHelper helper, Runnable cleanup) {
        var cleaned = new java.util.concurrent.atomic.AtomicBoolean();
        Runnable once = () -> { if (cleaned.compareAndSet(false, true)) cleanup.run(); };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { once.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { once.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { once.run(); }
        });
    }
    static Container inventory(MachineBlockEntity host) { return host.chest(); }
    static ItemStack named(net.minecraft.world.item.Item type, int count, String name) {
        var stack = new ItemStack(type, count); stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return stack;
    }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            if (host.chest() != null) host.chest().takeContentsForRemoval();
            for (AttachmentSide side : AttachmentSide.values()) host.attachments().remove(side);
        }
        if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_reinforced_wood_chest")
    public static void reinforcedWoodAllMaterialsExposeSourceShapeHarvestAndEverySideInventory(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            require(entries().size() == 60, "expected sixty source materials");
            for (var entry : entries()) {
                var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState();
                require(host.isMaterialChest() && !host.isMaterialLocker(), "wrong material runtime");
                require(state.is(BlockTags.MINEABLE_WITH_AXE) && !state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.requiresCorrectToolForDrops(), "wood tool contract changed");
                require(state.getSoundType() == SoundType.WOOD && state.getLightEmission(level, pos) == 0, "source sound/light changed");
                require(Math.abs(state.getDestroySpeed(level, pos) - Float.parseFloat(entry.hardness())) < .0001F, "source hardness changed");
                require(Math.abs(state.getBlock().getExplosionResistance() - Float.parseFloat(entry.resistance())) < .0001F, "source resistance changed");
                require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == 500 ? 64 : 16), "historical64/new16 drift");
                var bounds = state.getShape(level, pos).bounds(); var collision = state.getCollisionShape(level, pos).bounds();
                var expected = new AABB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 14 / 16.0, 15 / 16.0);
                require(bounds.equals(expected) && collision.equals(expected), "source selection/collision shape changed");
                for (Direction side : Direction.values()) {
                    require(state.getFlammability(level, pos, side) == 150 && state.getFireSpreadSpeed(level, pos, side) == 150, "actual inherited wood fire hooks must both be150");
                    require(!state.isFaceSturdy(level, pos, side), "Chest gained solid support face");
                    var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                    require(!host.canInstallAttachment(AttachmentDirections.attachmentSide(side)), "wood chest accepted new cover");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get(), 2)); click(actor, pos, side); actor.closeContainer();
                    require(actor.getMainHandItem().getCount() == 2 && host.attachments().currentVisuals().isEmpty(), "cover use charged or installed");
                    require(state.getSignal(level, pos, side) == 0 && state.getDirectSignal(level, pos, side) == 0, "crafting trapped chest bestowed trapped redstone");
                    require(handler != null && handler.getSlots() == 54, "missing native side " + side);
                    ItemStack offered = new ItemStack(Items.DIAMOND, 64);
                    require(handler.insertItem(0, offered.copy(), false).isEmpty() && ItemStack.matches(offered, handler.extractItem(0, 64, false)), "side insertion/extraction lost contents");
                }
                require(state.getAnalogOutputSignal(level, pos) == 0, "empty wood comparator nonzero");
                for (int slot = 0; slot < 54; slot++) host.chest().setItem(slot, new ItemStack(Items.STONE, 64));
                require(state.getAnalogOutputSignal(level, pos) == 15, "full wood comparator not15"); host.chest().clearContent();
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_AXE));
                require(state.canHarvestBlock(level, pos, actor), "wood axe0 harvest changed");
                clear(level, pos);
            }

        } finally { close(actor); clear(level, pos); }
        com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "reinforcedWoodAllMaterialsExposeSourceShapeHarvestAndEverySideInventory");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_reinforced_wood_chest")
    public static void horizontalWoodChestWrenchesPaySourceWorkAndPreserveContents(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var entry : representatives()) {
                var host = place(level, pos, entry, Direction.NORTH);
                var kept = named(Items.DIAMOND, 1, entry.materialId()); inventory(host).setItem(0, kept.copy());
                for (Direction side : Direction.values()) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var before = actor.getMainHandItem().copy(); var facing = host.facing();
                    click(actor, pos, side);
                    boolean legal = side.getAxis().isHorizontal();
                    require(host.facing() == (legal ? side : facing), "wrench target/facing changed");
                    if (legal) assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                    else require(ItemStack.matches(before, actor.getMainHandItem()), "vertical Chest wrench wore tool");
                    require(ItemStack.matches(kept, inventory(host).getItem(0)), "rotation altered contents");
                }
                actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var before = actor.getMainHandItem().copy();
                click(actor, pos, host.facing()); assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                before = actor.getMainHandItem().copy();
                actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(new Vec3(pos.getX() + .1, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
                require(host.facing() == Direction.WEST, "top edge did not choose horizontal west"); assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                before = actor.getMainHandItem().copy();
                actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(new Vec3(pos.getX() + .5, pos.getY() + .9, pos.getZ()), Direction.NORTH, pos, false));
                require(host.facing() == Direction.WEST && ItemStack.matches(before, actor.getMainHandItem()), "vertical edge target rotated or wore tool");
                require(ItemStack.matches(kept, host.chest().getItem(0)) && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "rotation changed/dropped contents");
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "horizontalWoodChestWrenchesPaySourceWorkAndPreserveContents");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_reinforced_wood_chest")
    public static void reinforcedWoodPincersUseFiveSourceStagesPreserveComponentsAndPayOnlyActualWork(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var host = place(level, pos, entry("gold"), Direction.NORTH);
        try {
            ItemStack merged = named(Items.DIAMOND, 7, "same-state");
            ItemStack named = named(Items.EMERALD, 11, "deferred-state");
            ItemStack damaged = new ItemStack(Items.IRON_SWORD); damaged.setDamageValue(7);
            var tag = new net.minecraft.nbt.CompoundTag(); tag.putString("source", "pincers"); damaged.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            host.chest().setItem(0, merged.copy()); host.chest().setItem(1, new ItemStack(Items.STONE, 13));
            host.chest().setItem(2, named.copy()); host.chest().setItem(3, damaged.copy()); host.chest().setItem(4, new ItemStack(Items.IRON_SHOVEL));
            actor.getInventory().setItem(2, merged.copyWithCount(60));
            actor.setItemInHand(InteractionHand.MAIN_HAND, tool("pincers")); var before = actor.getMainHandItem().copy();
            click(actor, pos, Direction.NORTH); assertWork(before, actor.getMainHandItem(), "pincers", 17);
            require(actor.getInventory().getItem(2).getCount() == 64 && host.chest().getItem(0).getCount() == 3, "merge stage did not cap existing stack");
            require(actor.getInventory().getItem(9).is(Items.STONE) && actor.getInventory().getItem(9).getCount() == 13, "plain-stack stage wrong range");
            require(ItemStack.matches(named, host.chest().getItem(2)) && ItemStack.matches(damaged, host.chest().getItem(3)), "successful early stages swept deferred data");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); assertWork(before, actor.getMainHandItem(), "pincers", 14);
            require(host.chest().getItem(0).isEmpty() && host.chest().getItem(2).isEmpty() && ItemStack.matches(damaged, host.chest().getItem(3)), "stateful stack stage ordering wrong");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); assertWork(before, actor.getMainHandItem(), "pincers", 1);
            require(host.chest().getItem(3).isEmpty() && host.chest().getItem(4).is(Items.IRON_SHOVEL), "stateful unstackable stage consumed final fallback");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); assertWork(before, actor.getMainHandItem(), "pincers", 1);
            require(host.chest().isEmpty(), "final unstackable fallback missing");
            for (int slot = 1; slot < 36; slot++) actor.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            host.chest().setItem(53, named.copy()); before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH);
            assertWork(before, actor.getMainHandItem(), "pincers", 1);
            require(ItemStack.matches(named, host.chest().getItem(53)), "full backpack lost source item");
            require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "pincers spawned loose fallback drops");
        } finally { close(actor); clear(level, pos); }
        com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "reinforcedWoodPincersUseFiveSourceStagesPreserveComponentsAndPayOnlyActualWork");
        helper.succeed();
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_reinforced_wood_chest")
    public static void reinforcedWoodTwoRealMenusCountOpenerTransitionsAndRecoverDistantOrReplacedSessions(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var host = place(level, pos, entry("lead"), Direction.NORTH);
        var first = player(level, pos); var second = player(level, pos);
        cleanupWhenFinished(helper, () -> { close(first); close(second); clear(level, pos); clear(level, pos.above()); });
        level.addNewPlayer(first); level.addNewPlayer(second);
        helper.startSequence().thenExecute(() -> {
            require(click(first, pos, Direction.NORTH).consumesAction() && first.containerMenu instanceof ChestMenu, "first actual menu missing");
            require(host.materialChestOpenerCount() == 1, "first menu did not start opener");
            require(click(second, pos, Direction.NORTH).consumesAction() && second.containerMenu instanceof ChestMenu, "second actual menu missing");
            require(host.materialChestOpenerCount() == 2, "second menu did not start opener");
            var menuA = (ChestMenu) first.containerMenu; var menuB = (ChestMenu) second.containerMenu;
            require(menuA.getRowCount() == 6 && menuA.slots.size() == 90 && menuB.slots.size() == 90, "wood menu must be54+36");
            var shared = named(Items.DIAMOND, 13, "shared wood inventory"); host.chest().setItem(53, shared.copy());
            require(ItemStack.matches(shared, menuB.getSlot(53).getItem()), "second viewer missed shared contents");
            require(ItemStack.matches(shared, menuA.quickMoveStack(first, 53)) && menuB.getSlot(53).getItem().isEmpty()
                && first.getInventory().countItem(Items.DIAMOND) == 13, "wood shift-click duplicated or lost contents");
            first.closeContainer(); require(host.materialChestOpenerCount() == 1, "first close shut other viewer");
            var sync = host.getUpdateTag(level.registryAccess());
            require(!sync.contains("catalog_chest") && !sync.getCompound("gt6modern_machine").contains("catalog_chest")
                && sync.getInt("gt6modern_chest_openers") == 1, "animation sync leaked inventory or lost current opener count");
            second.setPos(Vec3.atCenterOf(pos).add(20, 0, 0));
        }).thenIdle(8).thenExecute(() -> {
            require(host.materialChestOpenerCount() == 0, "scheduled recheck left distant opener"); second.closeContainer();
            first.setPos(Vec3.atCenterOf(pos).add(0, 0, 1)); click(first, pos, Direction.NORTH);
            require(host.materialChestOpenerCount() == 1, "reopened menu lost opener");
            first.containerMenu = first.inventoryMenu; // Simulate an interrupted menu transition without stopOpen.
        }).thenIdle(8).thenExecute(() -> {
            require(host.materialChestOpenerCount() == 0, "interrupted menu kept lid open");
            second.setPos(Vec3.atCenterOf(pos).add(0, 0, 1)); click(second, pos, Direction.NORTH);
            require(host.materialChestOpenerCount() == 1, "disconnect fixture failed to open");
            close(second);
        }).thenIdle(8).thenExecute(() -> {
            require(host.materialChestOpenerCount() == 0, "disconnected viewer kept lid open");
            level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState()); click(first, pos, Direction.NORTH);
            require(first.containerMenu == first.inventoryMenu, "solid underside did not block new menu");
            clear(level, pos.above()); click(first, pos, Direction.NORTH); var staleMenu = first.containerMenu;
            clear(level, pos); require(!staleMenu.stillValid(first), "removed chest kept menu authority");
        }).thenExecute(() -> { com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "reinforcedWoodTwoRealMenusCountOpenerTransitionsAndRecoverDistantOrReplacedSessions"); }).thenSucceed();
    }



    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_reinforced_wood_chest")
    public static void nativeHopperPipeWoodChestTransportPreservesExactEquipment(GameTestHelper helper) {
        var level = helper.getLevel(); var base = helper.absolutePos(REL);
        var positions = List.of(base);
        cleanupWhenFinished(helper, () -> {
            for (var pos : positions) for (var target : List.of(pos, pos.west(), pos.west(2), pos.below(), pos.below(2))) clear(level, target);
        });
        for (int i = 0; i < positions.size(); i++) {
            var pos = positions.get(i); place(level, pos, entry("tungsten"), Direction.NORTH);
            level.setBlockAndUpdate(pos.west(), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
            level.setBlockAndUpdate(pos.west(2), Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, Direction.EAST));
            var input = (Container) level.getBlockEntity(pos.west(2));
            input.setItem(0, named(Items.DIAMOND_BOOTS, 1, "transport boots")); input.setItem(1, named(Items.DIAMOND_HELMET, 1, "transport helmet"));
        }
        helper.startSequence().thenWaitUntil(() -> {
            for (var pos : positions) require(nativeCount(level, pos) == 2, "waiting native hopper→pipe→reinforced wood Chest");
        }).thenExecute(() -> {
            for (var pos : positions) {
                require(nativeCount(level, pos.west()) == 0 && nativeCount(level, pos.west(2)) == 0, "native pipe duplicated source");
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                level.setBlockAndUpdate(pos.below(2), Blocks.CHEST.defaultBlockState()); level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
            }
        }).thenWaitUntil(() -> {
            for (var pos : positions) require(nativeCount(level, pos.below(2)) == 2, "waiting native extraction hopper");
        }).thenExecute(() -> {
            for (var pos : positions) {
                require(nativeCount(level, pos) == 0 && nativeCount(level, pos.below()) == 0, "hopper duplicated equipment");
                var output = (Container) level.getBlockEntity(pos.below(2));
                for (var expected : List.of(named(Items.DIAMOND_BOOTS, 1, "transport boots"), named(Items.DIAMOND_HELMET, 1, "transport helmet"))) {
                    int found = 0; for (int slot = 0; slot < output.getContainerSize(); slot++) if (ItemStack.matches(expected, output.getItem(slot))) found++;
                    require(found == 1, "transport lost equipment components");
                }
            }
        }).thenExecute(() -> { com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "nativeHopperPipeWoodChestTransportPreservesExactEquipment"); }).thenSucceed();
    }
    private static int nativeCount(ServerLevel level, BlockPos pos) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(handler != null, "missing real consumer capability");
        int count = 0; for (int slot = 0; slot < handler.getSlots(); slot++) count += handler.getStackInSlot(slot).getCount(); return count;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_reinforced_wood_chest")
    public static void axeAndEmptyHandSurvivalHarvestBothScatterShellAndComponentsOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String material : MATERIALS) for (boolean axe : new boolean[] {false, true}) {
                actor.getInventory().clearContent(); var entry = entry(material);
                var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState();
                var kept = B04ReinforcedWoodChestLifecycleGameTests.complexItem(material); host.chest().setItem(53, kept.copy());
                var woodenAxe = new ItemStack(Items.WOODEN_AXE);
                require(woodenAxe.getDestroySpeed(state) > ItemStack.EMPTY.getDestroySpeed(state)
                    && new ItemStack(Items.WOODEN_PICKAXE).getDestroySpeed(state) == ItemStack.EMPTY.getDestroySpeed(state), "axe effectiveness/empty hand speed drift");
                actor.setItemInHand(InteractionHand.MAIN_HAND, axe ? woodenAxe : ItemStack.EMPTY);
                require(state.canHarvestBlock(level, pos, actor) && actor.gameMode.destroyBlock(pos), "wood harvest incorrectly requires a tool");
                state.onRemove(level, pos, Blocks.AIR.defaultBlockState(), false);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
                require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(kept, e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "wood harvest lost/duplicated components");
                require(drops.stream().filter(e -> ItemStack.isSameItemSameComponents(item(entry.id().toString()), e.getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "wood harvest lost/duplicated shell");
                require(host.chest().takeContentsForRemoval().isEmpty(), "harvest replayed contents"); clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "axeAndEmptyHandSurvivalHarvestBothScatterShellAndComponentsOnce");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_reinforced_wood_chest")
    public static void controlledNativeFireConsumesDeclaredZeroAndHundredWood(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var fire = pos.west();
        var oldFloor = level.getBlockState(fire.below());
        boolean oldFireRule = level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(true, level.getServer());
        try {
            for (String material : List.of("lead", "tungsten", "infinity")) {
                var host = place(level, pos, entry(material), Direction.NORTH);
                level.setBlockAndUpdate(fire.below(), Blocks.NETHERRACK.defaultBlockState());
                var random = RandomSource.create(133);
                for (int tick = 0; tick < 128 && level.getBlockEntity(pos) == host; tick++) {
                    var flame = Blocks.FIRE.defaultBlockState(); level.setBlockAndUpdate(fire, flame);
                    flame.tick(level, fire, random);
                }
                require(level.getBlockEntity(pos) != host, "deterministic actual fire did not consume declared group " + material);
                clear(level, pos); clear(level, fire);
            }
        } finally { clear(level, pos); clear(level, fire); level.setBlockAndUpdate(fire.below(), oldFloor);
            level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(oldFireRule, level.getServer()); }
        com.mojang.logging.LogUtils.getLogger().info("B04_REINFORCED_WOOD_CHEST_CASE_PASSED class={} method={}", B04ReinforcedWoodChestGameTests.class.getName(), "controlledNativeFireConsumesDeclaredZeroAndHundredWood");
        helper.succeed();
    }

}
