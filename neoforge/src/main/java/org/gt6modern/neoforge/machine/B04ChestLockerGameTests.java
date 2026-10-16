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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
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

/** Native L132/L138 actions. Embedded connections exercise server authority, not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ChestLockerGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos REL = new BlockPos(3, 2, 3);
    static final String LEAD_CHEST = "gt6modern:machine/storage_item/0177", LEAD_LOCKER = "gt6modern:machine/storage_item/7300183";
    static final List<String> MATERIALS = List.of("lead", "gold", "tungsten", "octine", "lumium", "infinity");
    private B04ChestLockerGameTests() { }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static List<MachineCatalogEntry> entries(boolean chest) {
        return MaterialChestLockerVariant.all().stream().filter(v -> chest ? v.metalChest() : v.locker()).map(MaterialChestLockerVariant::entry)
            .sorted(Comparator.comparingInt(MachineCatalogEntry::legacyId)).toList();
    }
    static MachineCatalogEntry entry(boolean chest, String material) {
        return entries(chest).stream().filter(e -> e.materialId().equals("gt6modern:" + material)).findFirst().orElseThrow();
    }
    static List<MachineCatalogEntry> representatives() {
        var result = new ArrayList<MachineCatalogEntry>();
        for (boolean chest : new boolean[] {true, false}) for (String material : MATERIALS) result.add(entry(chest, material));
        return List.copyOf(result);
    }
    static boolean chest(MachineCatalogEntry entry) { return entry.sourceLine() == 132; }
    static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing item " + id); return stack;
    }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, MachineCatalogEntry entry, Direction facing) {
        var state = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState();
        state = chest(entry) ? state.setValue(HorizontalDirectionalBlock.FACING, facing) : state.setValue(CatalogLockerBlock.FACING, facing);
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
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Chest/Locker " + role)); return stack;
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
    static Container inventory(MachineBlockEntity host) { return host.isMaterialChest() ? host.chest() : host.locker(); }
    static ItemStack named(net.minecraft.world.item.Item type, int count, String name) {
        var stack = new ItemStack(type, count); stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return stack;
    }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            if (host.chest() != null) host.chest().takeContentsForRemoval();
            if (host.locker() != null) host.locker().takeContentsForRemoval();
            for (AttachmentSide side : AttachmentSide.values()) host.attachments().remove(side);
        }
        if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_chest_locker")
    public static void allMaterialsExposeSourceShapeHarvestAndEverySideInventory(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (boolean chest : new boolean[] {true, false}) {
                require(entries(chest).size() == 60, "expected sixty source materials");
                for (var entry : entries(chest)) {
                    var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState();
                    require(host.isMaterialChest() == chest && host.isMaterialLocker() != chest, "wrong material runtime");
                    require(state.getSoundType() == SoundType.METAL && state.getLightEmission(level, pos) == 0, "source sound/light changed");
                    require(Math.abs(state.getDestroySpeed(level, pos) - Float.parseFloat(entry.hardness())) < .0001F, "source hardness changed");
                    require(Math.abs(state.getBlock().getExplosionResistance() - Float.parseFloat(entry.resistance())) < .0001F, "source resistance changed");
                    require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == (chest ? 0 : 7300) ? 64 : 16), "historical64/new16 drift");
                    var bounds = state.getShape(level, pos).bounds(); var collision = state.getCollisionShape(level, pos).bounds();
                    var expected = chest ? new AABB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 14 / 16.0, 15 / 16.0) : new AABB(0, 0, 0, 1, 1, 1);
                    require(bounds.equals(expected) && collision.equals(expected), "source selection/collision shape changed");
                    for (Direction side : Direction.values()) {
                        require(state.getFlammability(level, pos, side) == 0 && state.getFireSpreadSpeed(level, pos, side) == 0, "metal burns");
                        if (chest) require(!state.isFaceSturdy(level, pos, side), "Chest gained solid support face");
                        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                        require(handler != null && handler.getSlots() == (chest ? 54 : 4), "missing native side " + side);
                        ItemStack offered = new ItemStack(chest ? Items.DIAMOND : Items.DIAMOND_BOOTS, chest ? 64 : 1);
                        require(handler.insertItem(0, offered.copy(), false).isEmpty() && ItemStack.matches(offered, handler.extractItem(0, 64, false)), "side insertion/extraction lost contents");
                        if (!chest) require(handler.insertItem(3, new ItemStack(Items.DIAMOND_BOOTS), false).getCount() == 1, "wrong armor slot accepted");
                    }
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
                    require(state.canHarvestBlock(level, pos, actor) == chest, "pickaxe0 / wrench distinction changed");
                    if (!chest) require(state.getBlock().defaultBlockState().getValue(CatalogLockerBlock.FACING) == Direction.UP, "source Locker default facing is UP");
                    if (!chest) require(state.hasAnalogOutputSignal() == entry.id().toString().equals(LEAD_LOCKER), "new Locker inherited historical fullness comparator");
                    clear(level, pos);
                }
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_chest_locker")
    public static void horizontalChestAndSixFacingLockerWrenchesPaySourceWorkAndPreserveContents(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var entry : representatives()) {
                var host = place(level, pos, entry, Direction.NORTH);
                var kept = named(chest(entry) ? Items.DIAMOND : Items.DIAMOND_BOOTS, 1, entry.materialId()); inventory(host).setItem(0, kept.copy());
                for (Direction side : Direction.values()) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var before = actor.getMainHandItem().copy(); var facing = host.facing();
                    click(actor, pos, side);
                    boolean legal = !chest(entry) || side.getAxis().isHorizontal();
                    require(host.facing() == (legal ? side : facing), "wrench target/facing changed");
                    if (legal) assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                    else require(ItemStack.matches(before, actor.getMainHandItem()), "vertical Chest wrench wore tool");
                    require(ItemStack.matches(kept, inventory(host).getItem(0)), "rotation altered contents");
                }
                if (!chest(entry)) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
                    click(actor, pos, host.facing()); var front = AttachmentDirections.attachmentSide(host.facing());
                    require(host.attachments().attachment(front).isPresent(), "Locker front rejected cover");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); click(actor, pos, Direction.UP);
                    require(host.attachments().attachment(front).isPresent(), "Locker rotation ejected legal cover");
                }
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker")
    public static void pincersUseFiveSourceStagesPreserveComponentsAndPayOnlyActualWork(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var host = place(level, pos, entry(true, "gold"), Direction.NORTH);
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
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_chest_locker")
    public static void sixFacingLockerSwapsOnceForEmptyOrdinaryAndOffhandInteractions(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (Direction front : Direction.values()) for (int mode = 0; mode < 3; mode++) {
                var host = place(level, pos, entry(false, "gold"), front);
                ItemStack stored = named(Items.DIAMOND_BOOTS, 1, "stored-" + front + mode), worn = named(Items.IRON_BOOTS, 1, "worn");
                host.locker().setItem(0, stored.copy()); actor.setItemSlot(EquipmentSlot.FEET, worn.copy());
                actor.setItemInHand(InteractionHand.MAIN_HAND, mode == 1 ? new ItemStack(Items.STICK, 5) : ItemStack.EMPTY);
                actor.setItemInHand(InteractionHand.OFF_HAND, mode == 2 ? new ItemStack(Items.STICK, 7) : ItemStack.EMPTY);
                click(actor, pos, front.getOpposite());
                require(ItemStack.matches(worn, actor.getItemBySlot(EquipmentSlot.FEET)) && ItemStack.matches(stored, host.locker().getItem(0)), "nonfront click swapped armor");
                var result = click(actor, pos, front);
                if (result == InteractionResult.PASS) B04StorageInserterGameTests.click(actor, pos, front, InteractionHand.OFF_HAND);
                require(ItemStack.matches(stored, actor.getItemBySlot(EquipmentSlot.FEET)) && ItemStack.matches(worn, host.locker().getItem(0)), "single input swapped zero/twice");
                require(actor.getMainHandItem().getCount() == (mode == 1 ? 5 : 0) && actor.getOffhandItem().getCount() == (mode == 2 ? 7 : 0), "ordinary held stack changed");
                require(actor.containerMenu == actor.inventoryMenu, "Locker invented menu"); clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_chest_locker")
    public static void twoRealMenusCountOpenerTransitionsAndRecoverDistantOrReplacedSessions(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var host = place(level, pos, entry(true, "lead"), Direction.NORTH);
        var first = player(level, pos); var second = player(level, pos);
        cleanupWhenFinished(helper, () -> { close(first); close(second); clear(level, pos); clear(level, pos.above()); });
        level.addNewPlayer(first); level.addNewPlayer(second);
        helper.startSequence().thenExecute(() -> {
            require(click(first, pos, Direction.NORTH).consumesAction() && first.containerMenu instanceof ChestMenu, "first actual menu missing");
            require(host.materialChestOpenerCount() == 1, "first menu did not start opener");
            require(click(second, pos, Direction.NORTH).consumesAction() && second.containerMenu instanceof ChestMenu, "second actual menu missing");
            require(host.materialChestOpenerCount() == 2, "second menu did not start opener");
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
            level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState()); click(first, pos, Direction.NORTH);
            require(first.containerMenu == first.inventoryMenu, "solid underside did not block new menu");
            clear(level, pos.above()); click(first, pos, Direction.NORTH); var staleMenu = first.containerMenu;
            clear(level, pos); require(!staleMenu.stillValid(first), "removed chest kept menu authority");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_chest_locker")
    public static void fourRunningDetectorsUseSourceToolsAndRealWeakAndStrongNeighbours(GameTestHelper helper) {
        var level = helper.getLevel(); var base = helper.absolutePos(REL); var actor = player(level, base);
        List<MachineBlockEntity> hosts = new ArrayList<>(); int[] ids = {1015, 1016, 1017, 1019};
        cleanupWhenFinished(helper, () -> {
            close(actor);
            for (var host : hosts) { var pos = host.getBlockPos(); clear(level, pos); clear(level, pos.east()); clear(level, pos.east(2)); }
        });
        for (int i = 0; i < ids.length; i++) {
            var pos = base.east(i % 2 * 4).south(i / 2 * 4); var host = place(level, pos, entry(false, "gold"), Direction.UP); hosts.add(host);
            actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1)); actor.setItemInHand(InteractionHand.MAIN_HAND, item("gt6modern:standalone_multi_item_technological_" + ids[i]));
            require(click(actor, pos, Direction.EAST).consumesAction() && actor.getMainHandItem().isEmpty(), "native detector install failed " + ids[i]);
            level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_LAMP.defaultBlockState());
        }
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            for (var host : hosts) {
                require(!host.lockerRunningPossible() && !host.lockerRunningPassively() && !host.lockerRunningActively() && !host.lockerRunningSuccessfully(), "empty running contracts differ");
                require(!level.getBlockState(host.getBlockPos().east()).getValue(RedstoneLampBlock.LIT), "empty detector powers lamp");
                host.locker().setItem(0, new ItemStack(Items.DIAMOND_BOOTS));
            }
        }).thenIdle(3).thenExecute(() -> {
            for (var host : hosts) {
                var pos = host.getBlockPos(); actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
                require(host.lockerRunningPossible() && host.lockerRunningPassively() && host.lockerRunningActively() && host.lockerRunningSuccessfully(), "nonempty running contracts differ");
                require(level.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT), "weak detector did not power adjacent lamp");
                require(host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 0, "default detector invented strong power");
                // Build the consumer before the signal transition, so it needs a real neighbour update.
                level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState()); level.setBlockAndUpdate(pos.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
                actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wirecutter")); var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST);
                assertWork(before, actor.getMainHandItem(), "cutter", 1000);
            }
        }).thenIdle(3).thenExecute(() -> {
            for (var host : hosts) {
                var pos = host.getBlockPos(); actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
                require(host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 15, "cutter failed source strong mode");
                require(level.getBlockState(pos.east(2)).getValue(RedstoneLampBlock.LIT), "strong detector did not relay through stone");
                actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST);
                assertWork(before, actor.getMainHandItem(), "screwdriver", 1000);
                var configured = host.attachments().savePersistent(); actor.setItemInHand(InteractionHand.MAIN_HAND, tool("magnifying_glass")); before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST);
                assertWork(before, actor.getMainHandItem(), "magnifyingglass", 1); require(configured.equals(host.attachments().savePersistent()), "magnifier mutated detector");
            }
        }).thenIdle(6).thenExecute(() -> {
            for (var host : hosts) {
                require(!level.getBlockState(host.getBlockPos().east(2)).getValue(RedstoneLampBlock.LIT), "inversion did not turn occupied signal off");
                host.locker().clearContent();
            }
        }).thenIdle(6).thenExecute(() -> {
            for (var host : hosts) {
                var pos = host.getBlockPos(); require(level.getBlockState(pos.east(2)).getValue(RedstoneLampBlock.LIT), "inversion applied twice or empty condition stale");
                actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1)); actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
                var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST);
                assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
                require(host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "crowbar retained running detector");
            }
        }).thenIdle(6).thenExecute(() -> {
            for (var host : hosts) require(!level.getBlockState(host.getBlockPos().east(2)).getValue(RedstoneLampBlock.LIT), "removed detector left conductor consumer powered");
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, batch = "b04_chest_locker")
    public static void lockerHarvestHonoursMaterialQualityWearAndCollectWhileBadArmorStaysStored(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var steel = place(level, pos, entry(false, "steel"), Direction.NORTH);
            actor.setItemInHand(InteractionHand.MAIN_HAND, B04KeyLockedSafeGameTests.wrench("wrench", "lead"));
            require(!steel.getBlockState().canHarvestBlock(level, pos, actor), "under-quality wrench harvested steel Locker"); clear(level, pos);
            var host = place(level, pos, entry(false, "lead"), Direction.NORTH);
            host.locker().setItem(0, named(Items.DIAMOND, 1, "old invalid equipment"));
            var worn = named(Items.IRON_BOOTS, 1, "keep worn armor"); actor.setItemSlot(EquipmentSlot.FEET, worn.copy());
            actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); click(actor, pos, Direction.NORTH);
            require(ItemStack.matches(worn, actor.getItemBySlot(EquipmentSlot.FEET)) && host.locker().getItem(0).is(Items.DIAMOND), "invalid saved equipment replaced worn armor");
            actor.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); click(actor, pos, Direction.NORTH);
            require(actor.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && host.locker().getItem(3).is(Items.IRON_HELMET), "empty Locker slot did not participate in swap");
            var wrench = B04KeyLockedSafeGameTests.wrench("wrench", "steel"); actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            float hardness = host.getBlockState().getDestroySpeed(level, pos);
            require(host.getBlockState().canHarvestBlock(level, pos, actor) && actor.gameMode.destroyBlock(pos), "native survival wrench harvest failed");
            require(ToolItemStateAdapter.read(wrench).orElseThrow().damage() == (long) Math.ceil(50.0 * hardness), "Locker harvest wrong wear");
            require(actor.getInventory().countItem(item(LEAD_LOCKER).getItem()) == 1, "source wrench failed to collect shell");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            require(drops.stream().filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum() == 1
                && drops.stream().filter(e -> e.getItem().is(Items.IRON_HELMET)).mapToInt(e -> e.getItem().getCount()).sum() == 1, "harvest failed once-only loose inventory");
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_chest_locker")
    public static void nativeHopperPipeChestAndLockerTransportPreservesExactEquipment(GameTestHelper helper) {
        var level = helper.getLevel(); var base = helper.absolutePos(REL);
        var positions = List.of(base, base.south(5));
        cleanupWhenFinished(helper, () -> {
            for (var pos : positions) for (var target : List.of(pos, pos.west(), pos.west(2), pos.below(), pos.below(2))) clear(level, target);
        });
        for (int i = 0; i < 2; i++) {
            var pos = positions.get(i); place(level, pos, entry(i == 0, "tungsten"), i == 0 ? Direction.NORTH : Direction.DOWN);
            level.setBlockAndUpdate(pos.west(), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
            level.setBlockAndUpdate(pos.west(2), Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, Direction.EAST));
            var input = (Container) level.getBlockEntity(pos.west(2));
            input.setItem(0, named(Items.DIAMOND_BOOTS, 1, "transport boots")); input.setItem(1, named(Items.DIAMOND_HELMET, 1, "transport helmet"));
        }
        helper.startSequence().thenWaitUntil(() -> {
            for (var pos : positions) require(nativeCount(level, pos) == 2, "waiting native hopper→pipe→Chest/Locker");
        }).thenExecute(() -> {
            for (var pos : positions) {
                require(nativeCount(level, pos.west()) == 0 && nativeCount(level, pos.west(2)) == 0, "native pipe duplicated source");
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                if (host.isMaterialLocker()) require(host.locker().getItem(0).is(Items.DIAMOND_BOOTS) && host.locker().getItem(3).is(Items.DIAMOND_HELMET), "pipe bypassed equipment slot rules");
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
        }).thenSucceed();
    }
    private static int nativeCount(ServerLevel level, BlockPos pos) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(handler != null, "missing real consumer capability");
        int count = 0; for (int slot = 0; slot < handler.getSlots(); slot++) count += handler.getStackInSlot(slot).getCount(); return count;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_chest_locker")
    public static void reloadedStableDetectorsNotifyConductorsOnCrowbarAndCoverlessReplacement(GameTestHelper helper) {
        var level = helper.getLevel(); var base = helper.absolutePos(REL); var actor = player(level, base);
        List<MachineBlockEntity> hosts = new ArrayList<>();
        String[] names = {"possible", "passively", "actively", "successfully"};
        cleanupWhenFinished(helper, () -> {
            close(actor);
            for (int i = 0; i < names.length; i++) {
                var pos = base.east(i % 2 * 4).south(i / 2 * 4);
                clear(level, pos); clear(level, pos.east()); clear(level, pos.east(2));
            }
        });
        var sequence = helper.startSequence();
        for (int mode = 0; mode < 8; mode++) {
            final boolean inverted = (mode & 1) != 0;
            final boolean replace = (mode & 2) != 0;
            final boolean stableTick = (mode & 4) != 0;
            sequence.thenExecute(() -> {
                hosts.clear();
                for (int i = 0; i < names.length; i++) {
                    var pos = base.east(i % 2 * 4).south(i / 2 * 4);
                    clear(level, pos); clear(level, pos.east()); clear(level, pos.east(2));
                    var host = place(level, pos, entry(false, "gold"), Direction.UP); hosts.add(host);
                    if (!inverted) host.locker().setItem(0, named(Items.DIAMOND_BOOTS, 1, "stable detector"));
                    host.attachments().install(AttachmentSide.EAST, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(
                        org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_detector_running_" + names[i])).defaultAttachment());
                    host.attachments().refreshLockerRunningDetectors(!inverted);
                    // Place the real consumer before the strong-output transition. A lamp's
                    // default state is unlit; direct setBlock bypasses getStateForPlacement.
                    level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(pos.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
                    host.attachments().configureLockerRunningDetector(AttachmentSide.EAST, "cutter");
                    if (inverted) host.attachments().configureLockerRunningDetector(AttachmentSide.EAST, "screwdriver");
                }
            }).thenIdle(3).thenExecute(() -> {
                for (int i = 0; i < hosts.size(); i++) {
                    var original = hosts.get(i); var pos = original.getBlockPos();
                    require(level.getBlockState(pos.east(2)).getValue(RedstoneLampBlock.LIT), "reload fixture is not powered");
                    var saved = original.saveWithFullMetadata(level.registryAccess());
                    var decoded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos, original.getBlockState(), saved, level.registryAccess());
                    require(decoded instanceof MachineBlockEntity, "Locker native decode failed");
                    var host = (MachineBlockEntity) decoded;
                    level.removeBlockEntity(pos); level.setBlockEntity(host); hosts.set(i, host);
                    var stable = host.attachments().savePersistent();
                    // Cover removal is either the first post-load operation or follows one
                    // explicitly stable host tick; neither path may rely on a state transition.
                    if (stableTick) MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                    require(stable.equals(host.attachments().savePersistent()), "saved detector unexpectedly transitioned before removal");
                    require(host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 15, "loaded detector signal changed");
                    var rejected = saved.copy(); rejected.getCompound("gt6modern_machine").putString("catalog_locker", "invalid");
                    rejected.getCompound("gt6modern_machine").remove("covers");
                    host.loadAdditional(rejected, level.registryAccess());
                    require(host.hasUnreadableB04StorageSnapshot()
                        && rejected.get("gt6modern_machine").equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                        "rejected Locker owner was not retained whole");
                    require(host.attachments().attachment(AttachmentSide.EAST).isEmpty()
                        && host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 0,
                        "rejected Locker owner retained an active detector");
                    require(host.locker().isEmpty() == inverted, "rejected Locker owner altered retained inventory");
                    host.loadAdditional(saved, level.registryAccess());
                    require(!host.hasUnreadableB04StorageSnapshot() && stable.equals(host.attachments().savePersistent())
                        && host.getBlockState().getDirectSignal(level, pos, Direction.WEST) == 15,
                        "supported Locker owner failed complete detector recovery");
                    if (replace) {
                        var coverless = saved.copy(); coverless.getCompound("gt6modern_machine").remove("covers");
                        host.loadAdditional(coverless, level.registryAccess());
                    } else {
                        actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
                        actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
                        var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST);
                        assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
                    }
                    require(host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "loaded detector removal failed");
                    require(host.locker().isEmpty() == inverted, "cover removal altered Locker inventory");
                }
            }).thenIdle(6).thenExecute(() -> {
                for (var host : hosts) require(!level.getBlockState(host.getBlockPos().east(2)).getValue(RedstoneLampBlock.LIT),
                    "restored detector removal failed to update consumer behind conductor");
            });
        }
        sequence.thenSucceed();
    }

}
