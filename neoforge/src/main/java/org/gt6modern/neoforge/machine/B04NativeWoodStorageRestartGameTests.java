// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04NativeWoodStorageGameTests.*;
import static org.gt6modern.neoforge.machine.B04NativeWoodStorageLifecycleGameTests.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Opt-in three-process contract. Each phase requires a distinct server process and the same disposable world. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04NativeWoodStorageRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(13440, 100, 13440);
    private static final BlockPos MARKER = BASE.south(14), FOREIGN = BASE.east(14).south(14);
    private static final List<BlockPos> RECOVERED = List.of(BASE.east(2).south(12), BASE.east(4).south(12),
        BASE.east(6).south(12), BASE.east(8).south(12));
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_native_wood_storage_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(15, 6, 15).inflate(1);
    private B04NativeWoodStorageRestartGameTests() { }

    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.nativeWoodStorageRestartTests")) event.register(B04NativeWoodStorageRestartGameTests.class);
    }
    private static BlockPos pos(int index) { return BASE.east(index % 8 * 2).south(index / 8 * 2); }
    private static BlockPos replaced(int index) { return pos(index).above(3); }
    private static Direction facing(int index) { return new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[index % 4]; }
    private static boolean timed(int index) { return index % 2 == 0; }
    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart fixture must not share a ticking forced chunk");
        // A FULL-only ticket persists exact107 countdowns without a racing asynchronous /stop.
        level.getChunkSource().addRegionTicket(TICKET, CHUNK, 0, CHUNK); level.getChunk(CHUNK.x, CHUNK.z);
    }
    private static Container container(ServerLevel level, BlockPos pos) {
        require(level.getBlockEntity(pos) instanceof Container, "missing restart container " + pos); return (Container) level.getBlockEntity(pos);
    }
    private static void marker(ServerLevel level, CompoundTag tag) {
        ItemStack stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); container(level, MARKER).setItem(0, stack);
    }
    private static CompoundTag marker(ServerLevel level) {
        var data = container(level, MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "missing persistent native wood restart marker"); return data.copyTag();
    }
    private static void fillCrate(MachineBlockEntity host, String run) {
        for (int slot = 0; slot < 8; slot++) host.bottleCrate().setItem(slot, bottles(slot + 2, run + host.entry().id() + slot));
        host.bottleCrate().setItem(8, potion(run + host.entry().id()));
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void prepareAllNativeWoodStorageForRestart(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); retain(level);
        require(level.isEmptyBlock(MARKER), "fresh disposable restart world required");
        require(allEntries().size() == 34, "restart requires all34 native wood products");
        String run = UUID.randomUUID().toString();
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        for (var destination : RECOVERED) {
            require(level.isEmptyBlock(destination), "restart recovery container occupied"); level.setBlockAndUpdate(destination, Blocks.CHEST.defaultBlockState());
        }
        var entries = allEntries();
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index); require(level.isEmptyBlock(pos(index)), "native restart fixture occupied " + pos(index));
            var host = place(level, pos(index), entry, facing(index));
            if (entry.id().toString().equals(DEAD_SHELF)) host = loadOldCovers(level, pos(index), host);
            if (shelf(entry)) {
                require(host.itemHandler(null).insertItem(0, written(run + entry.id()), false).isEmpty()
                    && host.itemHandler(null).insertItem(27, enchanted(level), false).isEmpty()
                    && host.itemHandler(null).insertItem(6, new ItemStack(timed(index) ? Items.STONE_BUTTON : Items.LEVER), false).isEmpty(), "restart shelf content fixture rejected");
                host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
                if (timed(index)) for (int tick = 0; tick < 13; tick++) host.bookshelf().tick();
            } else fillCrate(host, run);
            host.setChanged();
        }
        require(level.isEmptyBlock(FOREIGN), "foreign generic compatibility fixture occupied");
        loadOldCovers(level, FOREIGN, B04StorageInserterGameTests.place(level, FOREIGN, FOREIGN_SHELF, Direction.WEST));
        for (int index = 0; index < 2; index++) {
            ItemStack oldStack = item(index == 0 ? DEAD_SHELF : FOREIGN_SHELF); oldStack.setCount(64); container(level, MARKER).setItem(index + 1, oldStack);
        }
        CompoundTag tag = new CompoundTag(); tag.putString("run", run); tag.putString("prepare_process", PROCESS); tag.putString("phase", "prepared"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyHosts(level, run); verifyOldStacks(level);
            com.mojang.logging.LogUtils.getLogger().info("B04_NATIVE_WOOD_STORAGE_RESTART_PREPARED process={} run={} shelves=17 crates=17 oldForeign=1 paidCovers=4 countdown=107; save-all flush and stop required", PROCESS, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void verifyFirstRestartRemoveAllAndNativelyReplacePortableCrates(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        String run = tag.getString("run"), previous = tag.getString("prepare_process");
        require(tag.getString("phase").equals("prepared") && !run.isEmpty(), "missing prepared native wood phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous), "first verification needs a distinct server process token");
        verifyHosts(level, run); verifyOldStacks(level);
        for (int index = 0; index < allEntries().size(); index++) {
            var host = (MachineBlockEntity) level.getBlockEntity(pos(index));
            if (host.entry().id().toString().equals(DEAD_SHELF)) require(host.itemHandler(Direction.UP) == null, "paid Dead shutter stopped gating its old face");
            var stale = host.itemHandler(Direction.DOWN); require(stale != null, "uncovered restart face has no native handler");
            level.destroyBlock(pos(index), true);
            if (host.bookshelf() != null) require(host.bookshelf().takeContentsForRemoval().isEmpty(), "restart shelf removal replayed contents");
            else require(host.bottleCrate().isEmpty(), "restart crate removal retained contents");
            require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty(), "removed restart host retained capability authority");
        }
        level.destroyBlock(FOREIGN, true);
        int slot = 0;
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, AREA)) {
            require(slot < RECOVERED.size() * 27, "unexpected excess recovered native wood drops");
            container(level, RECOVERED.get(slot / 27)).setItem(slot % 27, entity.getItem().copy()); entity.discard(); slot++;
        }
        verifyRecovered(level, run, false);
        var actor = player(level, BASE);
        try {
            var entries = allEntries();
            for (int index = 0; index < entries.size(); index++) {
                var entry = entries.get(index); if (shelf(entry)) continue;
                ItemStack carrier = takeRecoveredCarrier(level, entry);
                require(carrier.getCount() == 1 && carrier.getMaxStackSize() == 1, "restarted nonempty carrier lost count/limit1");
                require(BottleCratePortable.read(carrier, carrier.getItem(), entry, level.registryAccess()).isPresent(), "restarted carrier has no valid native envelope");
                var target = replaced(index); require(level.isEmptyBlock(target), "portable replacement target occupied");
                level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                actor.getInventory().clearContent(); actor.setPos(Vec3.atCenterOf(target).add(0, 0, 2));
                actor.setYRot(facing(index).getOpposite().toYRot()); actor.setXRot(0); actor.setItemInHand(InteractionHand.MAIN_HAND, carrier);
                require(click(actor, target.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "restarted portable carrier failed actual survival placement");
                require(level.getBlockEntity(target) instanceof MachineBlockEntity, "portable restart placement omitted BE");
                var restored = (MachineBlockEntity) level.getBlockEntity(target);
                require(restored.entry().id().equals(entry.id()) && restored.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing(index), "portable native placement changed exact ID/facing");
                verifyCrate(restored.bottleCrate(), entry, run);
            }
        } finally { close(actor); }
        verifyRecovered(level, run, true); verifyRemovedAndReplaced(level, run);
        tag.putString("remove_process", PROCESS); tag.putString("phase", "replaced"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyRemovedAndReplaced(level, run); verifyRecovered(level, run, true);
            com.mojang.logging.LogUtils.getLogger().info("B04_NATIVE_WOOD_STORAGE_RESTART_REPLACED process={} previousProcess={} run={} removed=34 replacedCrates=17 paidCovers=4; save-all flush and stop required", PROCESS, previous, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void verifySecondRestartConservesReplacedCratesAndDeletedObjectsStayGone(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        String run = tag.getString("run"), previous = tag.getString("remove_process");
        require(tag.getString("phase").equals("replaced") && !run.isEmpty(), "missing portable-replaced native wood phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous) && !PROCESS.equals(tag.getString("prepare_process")), "second verification needs a third distinct server process token");
        helper.startSequence().thenExecuteFor(20, () -> {
            verifyRemovedAndReplaced(level, run); verifyRecovered(level, run, true); verifyOldStacks(level);
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info(
            "B04_NATIVE_WOOD_STORAGE_RESTART_VERIFIED process={} previousProcess={} prepareProcess={} run={} removed=34 replacedCrates=17 paidCovers=4 duplicateDrops=false",
            PROCESS, previous, tag.getString("prepare_process"), run)).thenSucceed();
    }

    private static void verifyHosts(ServerLevel level, String run) {
        var entries = allEntries();
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            require(level.getBlockEntity(pos(index)) instanceof MachineBlockEntity, "persisted native wood host missing " + entry.id());
            var host = (MachineBlockEntity) level.getBlockEntity(pos(index));
            require(host.entry().id().equals(entry.id()) && host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing(index), "restart changed exact native wood ID/facing");
            if (shelf(entry)) {
                require(host.bookshelf().redstoneDelay() == (timed(index) ? 107 : -1), "restart changed source countdown/latch");
                require(ItemStack.matches(written(run + entry.id()), host.bookshelf().stackInSlot(0))
                    && ItemStack.matches(enchanted(level), host.bookshelf().stackInSlot(27)), "restart lost authored/stored enchantment components");
                require(host.bookshelf().stackInSlot(6).is(timed(index) ? Items.STONE_BUTTON : Items.LEVER)
                    && host.bookshelf().enchantPowerBonus() == 0.25F, "restart lost control or invented MAGICAL wood bonus");
                if (entry.id().toString().equals(DEAD_SHELF)) verifyPaidCovers(level, host);
            } else verifyCrate(host.bottleCrate(), entry, run);
        }
        require(level.getBlockEntity(FOREIGN) instanceof MachineBlockEntity, "old foreign host lost across restart");
        var foreign = (MachineBlockEntity) level.getBlockEntity(FOREIGN);
        require(foreign.entry().id().toString().equals(FOREIGN_SHELF) && foreign.bookshelf() == null && foreign.bottleCrate() == null,
            "restart reinterpreted foreign index200 as Blue Spruce"); verifyPaidCovers(level, foreign);
    }
    private static void verifyPaidCovers(ServerLevel level, MachineBlockEntity host) {
        require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(paidCovers()),
            "restart lost old paid covers or their configuration");
    }
    private static void verifyCrate(CatalogBottleCrateRuntime runtime, MachineCatalogEntry entry, String run) {
        require(runtime != null, "native crate runtime missing after restart");
        for (int slot = 0; slot < 8; slot++) require(ItemStack.matches(bottles(slot + 2, run + entry.id() + slot), runtime.getItem(slot)), "restart changed bottle cell/components " + entry.id() + slot);
        require(ItemStack.matches(potion(run + entry.id()), runtime.getItem(8)), "restart changed native potion components");
    }
    private static void verifyOldStacks(ServerLevel level) {
        for (int index = 0; index < 2; index++) {
            var stack = container(level, MARKER).getItem(index + 1);
            require(stack.is(item(index == 0 ? DEAD_SHELF : FOREIGN_SHELF).getItem()) && stack.getCount() == 64 && stack.getMaxStackSize() == 64,
                "restart trimmed shipped Dead/foreign64 stack");
        }
    }
    private static List<ItemStack> recovered(ServerLevel level) {
        var stacks = new ArrayList<ItemStack>();
        for (var pos : RECOVERED) for (int slot = 0; slot < 27; slot++) stacks.add(container(level, pos).getItem(slot)); return stacks;
    }
    private static ItemStack takeRecoveredCarrier(ServerLevel level, MachineCatalogEntry entry) {
        for (var pos : RECOVERED) for (int slot = 0; slot < 27; slot++) {
            var container = container(level, pos);
            if (container.getItem(slot).is(item(entry.id().toString()).getItem())) return container.removeItem(slot, 1);
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("missing recovered native carrier " + entry.id());
    }
    private static void verifyRecovered(ServerLevel level, String run, boolean placed) {
        var stacks = recovered(level);
        // 17 x (shelf shell + authored + enchanted + control), 17 portable crates,
        // one foreign shell and four paid covers. Placing consumes exactly17 carriers.
        require(stacks.stream().mapToInt(ItemStack::getCount).sum() == (placed ? 73 : 90), "recovered outer count changed");
        require(stacks.stream().filter(s -> s.is(Items.STONE_BUTTON)).mapToInt(ItemStack::getCount).sum() == 9, "recovered button count changed");
        require(stacks.stream().filter(s -> s.is(Items.LEVER)).mapToInt(ItemStack::getCount).sum() == 8, "recovered lever count changed");
        require(stacks.stream().filter(s -> ItemStack.matches(s, enchanted(level))).mapToInt(ItemStack::getCount).sum() == 17, "recovered stored enchantments changed");
        for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get())) require(stacks.stream()
            .filter(s -> s.is(cover)).mapToInt(ItemStack::getCount).sum() == 2, "paid native/foreign cover return lost or duplicated");
        require(stacks.stream().filter(s -> s.is(item(FOREIGN_SHELF).getItem())).mapToInt(ItemStack::getCount).sum() == 1, "old foreign shell lost or duplicated");
        for (var entry : allEntries()) {
            var carriers = stacks.stream().filter(s -> s.is(item(entry.id().toString()).getItem())).toList();
            if (!shelf(entry) && placed) { require(carriers.isEmpty(), "placed native carrier survived in recovery chest"); continue; }
            require(carriers.size() == 1 && carriers.getFirst().getCount() == 1, "recovered exact native carrier count changed " + entry.id());
            if (shelf(entry)) {
                require(stacks.stream().filter(s -> ItemStack.matches(s, written(run + entry.id()))).mapToInt(ItemStack::getCount).sum() == 1, "recovered authored book changed");
                require(ItemStack.isSameItemSameComponents(carriers.getFirst(), item(entry.id().toString())), "native shelf shell carried scattered inventory/covers");
            } else {
                var carrier = carriers.getFirst(); require(carrier.getMaxStackSize() == 1, "restarted nonempty native crate is stackable");
                var state = BottleCratePortable.read(carrier, carrier.getItem(), entry, level.registryAccess()).orElseThrow();
                var runtime = new CatalogBottleCrateRuntime(() -> {}, actor -> false, () -> false); runtime.load(state, level.registryAccess());
                verifyCrate(runtime, entry, run);
            }
        }
    }
    private static void verifyRemovedAndReplaced(ServerLevel level, String run) {
        var entries = allEntries();
        for (int index = 0; index < entries.size(); index++) {
            require(level.isEmptyBlock(pos(index)), "deleted native wood host reappeared");
            var entry = entries.get(index); if (shelf(entry)) continue;
            require(level.getBlockEntity(replaced(index)) instanceof MachineBlockEntity, "replaced portable native crate vanished");
            var host = (MachineBlockEntity) level.getBlockEntity(replaced(index));
            require(host.entry().id().equals(entry.id()) && host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing(index), "replaced crate ID/facing changed after second restart");
            verifyCrate(host.bottleCrate(), entry, run);
        }
        require(level.isEmptyBlock(FOREIGN), "deleted foreign generic host reappeared");
        require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "saved removal replayed loose drops");
    }
}
