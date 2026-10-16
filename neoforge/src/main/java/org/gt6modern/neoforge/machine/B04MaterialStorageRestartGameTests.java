// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MaterialStorageGameTests.*;
import static org.gt6modern.neoforge.machine.B04MaterialStorageLifecycleGameTests.*;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Three opt-in process gates. Start each phase with a different server process and the same disposable world. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04MaterialStorageRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(13056, 100, 13056), MARKER = BASE.south(8);
    private static final List<BlockPos> RECOVERED = List.of(BASE.south(10), BASE.south(10).east(2));
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_material_storage_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(10, 3, 6).inflate(2);
    private B04MaterialStorageRestartGameTests() { }

    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.materialStorageRestartTests")) event.register(B04MaterialStorageRestartGameTests.class);
    }
    private static BlockPos pos(int i) { return BASE.east(i % 5 * 2).south(i / 5 * 4); }
    private static Direction facing(int i) { return new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[i % 4]; }
    private static boolean timed(int i) { return i % 2 == 0; }
    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart fixture must not share a ticking forced chunk");
        // FULL only: exact107 tick countdowns are saved without an asynchronous /stop race.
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
        require(data != null, "missing persistent restart marker"); return data.copyTag();
    }
    private static void fillCrate(ServerLevel level, MachineBlockEntity host, String run) {
        for (int slot = 0; slot < 8; slot++) host.bottleCrate().setItem(slot, bottles(slot + 2, run + host.entry().materialId() + slot));
        host.bottleCrate().setItem(8, potion(run + host.entry().materialId()));
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void prepareMaterialStorageForRestart(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level);
        require(level.isEmptyBlock(MARKER), "fresh disposable restart world required");
        String run = UUID.randomUUID().toString();
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        for (var destination : RECOVERED) {
            require(level.isEmptyBlock(destination), "restart recovery container occupied"); level.setBlockAndUpdate(destination, Blocks.CHEST.defaultBlockState());
        }
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i); require(level.isEmptyBlock(pos(i)), "restart fixture occupied " + pos(i));
            var host = place(level, pos(i), entry, facing(i));
            if (entry.id().toString().equals(LEAD_SHELF) || entry.id().toString().equals(LEAD_CRATE)) host = loadOldCovers(level, pos(i), host);
            if (shelf(entry)) {
                host.itemHandler(null).insertItem(0, written(run + entry.materialId()), false);
                host.itemHandler(null).insertItem(27, enchanted(level), false);
                host.itemHandler(null).insertItem(6, new ItemStack(timed(i) ? Items.STONE_BUTTON : Items.LEVER), false);
                host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
                if (timed(i)) for (int tick = 0; tick < 13; tick++) host.bookshelf().tick();
            } else fillCrate(level, host, run);
            host.setChanged();
        }
        ItemStack oldShelf = item(LEAD_SHELF); oldShelf.setCount(64); container(level, MARKER).setItem(1, oldShelf);
        ItemStack oldCrate = item(LEAD_CRATE); oldCrate.setCount(64); container(level, MARKER).setItem(2, oldCrate);
        CompoundTag tag = new CompoundTag(); tag.putString("run", run); tag.putString("prepare_process", PROCESS); tag.putString("phase", "prepared"); prepareOpaqueCrates(level, tag); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyHosts(level, run); verifyOldStacks(level); verifyOpaqueCrates(level, tag);
            com.mojang.logging.LogUtils.getLogger().info("B04_MATERIAL_STORAGE_RESTART_PREPARED process={} run={} shelves=5 crates=5 paidCovers=4 opaqueHistoricalCrates=2 countdown=107; save-all flush and stop required", PROCESS, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifyFirstRestartAndRemoveMaterialStorageExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        String run = tag.getString("run"), previous = tag.getString("prepare_process");
        require(tag.getString("phase").equals("prepared") && !run.isEmpty(), "missing prepared phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous), "first verify requires a distinct process token");
        verifyHosts(level, run); verifyOldStacks(level); recoverOpaqueCrates(level, tag);
        for (int i = 0; i < representatives().size(); i++) {
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            // The old shelf's paid UP shutter is deliberately closed; use an uncovered
            // side to retain a live capability, then prove teardown invalidates it.
            if (host.entry().id().toString().equals(LEAD_SHELF)) {
                require(host.itemHandler(Direction.UP) == null, "restarted paid shelf shutter stopped gating its face");
            }
            var stale = host.itemHandler(Direction.DOWN);
            require(stale != null, "uncovered restart fixture face has no live handler");
            level.destroyBlock(pos(i), true);
            if (host.bookshelf() != null) require(host.bookshelf().takeContentsForRemoval().isEmpty(), "restart shelf teardown replayed content");
            else { require(host.bottleCrate().isEmpty(), "restart crate retained inventory"); host.dropBottleCrateLegacyCovers(level, pos(i)); }
            require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty(), "restart removal left stale handler active");
        }
        int slot = 0;
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, AREA)) {
            require(slot < 54, "unexpected excessive recovered drops");
            container(level, RECOVERED.get(slot / 27)).setItem(slot % 27, entity.getItem().copy()); entity.discard(); slot++;
        }
        verifyRecovered(level, run);
        tag.putString("remove_process", PROCESS); tag.putString("phase", "removed"); marker(level, tag);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "removal replayed extra drops"); verifyRecovered(level, run); verifyOpaqueRecovered(level);
            com.mojang.logging.LogUtils.getLogger().info("B04_MATERIAL_STORAGE_RESTART_REMOVED process={} previousProcess={} run={} shelves=5 carriers=5 paidCovers=4 recoveredOpaqueCarriers=2 recoveredOpaqueCovers=4; save-all flush and stop required", PROCESS, previous, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifySecondRestartKeepsRecoveredCarriersAndNeverReplaysDrops(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); var tag = marker(level);
        String run = tag.getString("run"), previous = tag.getString("remove_process");
        require(tag.getString("phase").equals("removed") && !run.isEmpty(), "missing removed phase");
        require(!previous.isEmpty() && !PROCESS.equals(previous) && !PROCESS.equals(tag.getString("prepare_process")), "second verify requires a third distinct process token");
        helper.startSequence().thenExecuteFor(20, () -> {
            for (int i = 0; i < representatives().size(); i++) require(level.isEmptyBlock(pos(i)), "removed material furniture reappeared");
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "saved removal replayed world drops"); verifyRecovered(level, run); verifyOldStacks(level); verifyOpaqueRecovered(level);
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info(
            "B04_MATERIAL_STORAGE_RESTART_VERIFIED process={} previousProcess={} prepareProcess={} run={} shelves=5 carriers=5 paidCovers=4 recoveredOpaqueCarriers=2 recoveredOpaqueCovers=4 duplicateDrops=false",
            PROCESS, previous, tag.getString("prepare_process"), run)).thenSucceed();
    }

    private static void verifyHosts(ServerLevel level, String run) {
        var entries = representatives();
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "persisted material host missing " + entry.id());
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            require(host.entry().id().equals(entry.id()) && host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing(i), "restart changed exact material/facing");
            if (shelf(entry)) {
                require(host.bookshelf().redstoneDelay() == (timed(i) ? 107 : -1), "restart changed source countdown/latch");
                require(ItemStack.matches(written(run + entry.materialId()), host.bookshelf().stackInSlot(0))
                    && ItemStack.matches(enchanted(level), host.bookshelf().stackInSlot(27)), "restart lost authored/stored enchantment components");
                require(host.bookshelf().stackInSlot(6).is(timed(i) ? Items.STONE_BUTTON : Items.LEVER), "restart lost control item");
                require(host.bookshelf().enchantPowerBonus() == magicalBonus(entry) + 0.25F, "restart changed material enchant power");
                if (entry.id().toString().equals(LEAD_SHELF)) require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").contains("covers"), "old shelf cover payload lost across process");
            } else {
                verifyCrateContents(host.bottleCrate(), entry.materialId(), run);
                if (entry.id().toString().equals(LEAD_CRATE)) assertInactiveCrateCovers(level, host);
            }
        }
    }
    private static void verifyCrateContents(CatalogBottleCrateRuntime runtime, String material, String run) {
        for (int slot = 0; slot < 8; slot++) require(ItemStack.matches(bottles(slot + 2, run + material + slot), runtime.getItem(slot)), "restart changed bottle cell/components " + material + slot);
        require(ItemStack.matches(potion(run + material), runtime.getItem(8)), "restart changed potion components");
    }
    private static void verifyOldStacks(ServerLevel level) {
        require(container(level, MARKER).getItem(1).is(item(LEAD_SHELF).getItem()) && container(level, MARKER).getItem(1).getCount() == 64, "restart trimmed old Lead shelf stack");
        require(container(level, MARKER).getItem(2).is(item(LEAD_CRATE).getItem()) && container(level, MARKER).getItem(2).getCount() == 64, "restart trimmed old Lead crate stack");
    }
    private static List<ItemStack> recovered(ServerLevel level) {
        var stacks = new java.util.ArrayList<ItemStack>();
        for (var pos : RECOVERED) for (int slot = 0; slot < 27; slot++) stacks.add(container(level, pos).getItem(slot)); return stacks;
    }
    private static void verifyRecovered(ServerLevel level, String run) {
        var stacks = recovered(level);
        require(stacks.stream().mapToInt(ItemStack::getCount).sum() == 29, "recovered outer item total must be29");
        require(stacks.stream().filter(s -> s.is(Items.STONE_BUTTON)).mapToInt(ItemStack::getCount).sum() == 3, "recovered button count changed");
        require(stacks.stream().filter(s -> s.is(Items.LEVER)).mapToInt(ItemStack::getCount).sum() == 2, "recovered lever count changed");
        require(stacks.stream().filter(s -> ItemStack.matches(s, enchanted(level))).mapToInt(ItemStack::getCount).sum() == 5, "recovered enchantment components changed");
        for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get())) require(stacks.stream().filter(s -> s.is(cover)).mapToInt(ItemStack::getCount).sum() == 2, "paid cover return was lost or duplicated");
        for (var entry : representatives()) {
            var carriers = stacks.stream().filter(s -> s.is(item(entry.id().toString()).getItem())).toList();
            require(carriers.size() == 1 && carriers.getFirst().getCount() == 1, "recovered material carrier count changed " + entry.id());
            if (shelf(entry)) {
                require(stacks.stream().filter(s -> ItemStack.matches(s, written(run + entry.materialId()))).mapToInt(ItemStack::getCount).sum() == 1, "recovered authored book changed");
                require(ItemStack.isSameItemSameComponents(carriers.getFirst(), item(entry.id().toString())), "bookshelf shell carried inventory or covers");
            } else {
                var carrier = carriers.getFirst(); require(carrier.getMaxStackSize() == 1, "restarted nonempty crate is stackable");
                var state = BottleCratePortable.read(carrier, carrier.getItem(), entry, level.registryAccess()).orElseThrow();
                var runtime = new CatalogBottleCrateRuntime(() -> {}, actor -> false, () -> false); runtime.load(state, level.registryAccess());
                verifyCrateContents(runtime, entry.materialId(), run);
            }
        }
    }
    private static final List<String> OPAQUE_IDENTITIES = List.of(LEAD_CRATE, "gt6modern:machine/storage_item/8700229");
    private static final BlockPos OPAQUE_RECOVERED = BASE.east(4).south(10);
    private static BlockPos opaquePos(int index) { return BASE.east(index * 2).south(12); }
    private static final AABB OPAQUE_AREA = new AABB(BASE.south(12)).expandTowards(3, 3, 0).inflate(1);

    private static void prepareOpaqueCrates(ServerLevel level, CompoundTag marker) {
        require(level.isEmptyBlock(OPAQUE_RECOVERED), "opaque recovery chest occupied");
        level.setBlockAndUpdate(OPAQUE_RECOVERED, Blocks.CHEST.defaultBlockState());
        for (int i = 0; i < OPAQUE_IDENTITIES.size(); i++) {
            require(level.isEmptyBlock(opaquePos(i)), "opaque restart fixture occupied");
            var host = B04StorageInserterGameTests.place(level, opaquePos(i), OPAQUE_IDENTITIES.get(i), Direction.NORTH);
            var supported = historicalCrateSnapshot(host, level, 7);
            var broken = supported.copy(); var machine = broken.getCompound("gt6modern_machine");
            if (i == 0) machine.getCompound("catalog_bottle_crate").putInt("schema_version", 91);
            else machine.putString("covers", "preserve-paid-cover-record-through-real-restart");
            host.loadAdditional(broken, level.registryAccess()); host.setChanged();
            marker.put("opaque_expected_" + i, machine.copy());
            marker.put("opaque_supported_" + i, supported.copy());
        }
        verifyOpaqueCrates(level, marker);
    }

    private static void verifyOpaqueCrates(ServerLevel level, CompoundTag marker) {
        for (int i = 0; i < OPAQUE_IDENTITIES.size(); i++) {
            require(level.getBlockEntity(opaquePos(i)) instanceof MachineBlockEntity, "opaque host missing across restart");
            var host = (MachineBlockEntity) level.getBlockEntity(opaquePos(i));
            require(host.hasUnreadableBottleCrateSnapshot(), "restart normalized unknown historical crate data");
            require(marker.getCompound("opaque_expected_" + i).equals(
                host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")), "restart changed complete opaque incoming envelope");
            var handler = host.itemHandler(Direction.UP);
            require(handler != null && handler.getStackInSlot(0).isEmpty() && handler.extractItem(0, 64, false).isEmpty()
                && handler.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 2), false).getCount() == 2,
                "restart allowed automation through opaque crate");
            host.dropBottleCrateLegacyCovers(level, opaquePos(i));
        }
        require(level.getEntitiesOfClass(ItemEntity.class, OPAQUE_AREA).isEmpty(), "opaque restart emitted a premature paid refund");
    }

    private static void recoverOpaqueCrates(ServerLevel level, CompoundTag marker) {
        verifyOpaqueCrates(level, marker);
        for (int i = 0; i < OPAQUE_IDENTITIES.size(); i++) {
            var host = (MachineBlockEntity) level.getBlockEntity(opaquePos(i));
            host.loadAdditional(marker.getCompound("opaque_supported_" + i), level.registryAccess());
            require(!host.hasUnreadableBottleCrateSnapshot()
                && ItemStack.matches(bottles(7, "incoming-paid-crate"), host.bottleCrate().getItem(0)),
                "supported restart recovery failed exact incoming inventory");
            assertInactiveCrateCovers(level, host);
            level.destroyBlock(opaquePos(i), true); host.dropBottleCrateLegacyCovers(level, opaquePos(i));
        }
        int slot = 0;
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, OPAQUE_AREA)) {
            require(slot < 27, "opaque recovery overflow"); container(level, OPAQUE_RECOVERED).setItem(slot++, drop.getItem().copy()); drop.discard();
        }
        verifyOpaqueRecovered(level);
    }

    private static void verifyOpaqueRecovered(ServerLevel level) {
        var stacks = new java.util.ArrayList<ItemStack>();
        for (int slot = 0; slot < 27; slot++) stacks.add(container(level, OPAQUE_RECOVERED).getItem(slot));
        require(stacks.stream().mapToInt(ItemStack::getCount).sum() == 6, "opaque recovery must conserve2 carriers+4 paid covers");
        for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get())) {
            require(stacks.stream().filter(s -> s.is(cover)).mapToInt(ItemStack::getCount).sum() == 2,
                "opaque restart lost or replayed paid cover refunds");
        }
        for (String identity : OPAQUE_IDENTITIES) {
            var matches = stacks.stream().filter(s -> s.is(item(identity).getItem())).toList();
            require(matches.size() == 1 && matches.getFirst().getCount() == 1, "opaque restart carrier identity/count changed");
            var carrier = matches.getFirst(); var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
                .filter(e -> e.id().toString().equals(identity)).findFirst().orElseThrow();
            var state = BottleCratePortable.read(carrier, carrier.getItem(), entry, level.registryAccess()).orElseThrow();
            var runtime = new CatalogBottleCrateRuntime(() -> {}, player -> false, () -> false); runtime.load(state, level.registryAccess());
            require(ItemStack.matches(bottles(7, "incoming-paid-crate"), runtime.getItem(0)), "opaque restart lost exact bottle components");
        }
        for (int i = 0; i < OPAQUE_IDENTITIES.size(); i++) require(level.isEmptyBlock(opaquePos(i)), "recovered opaque host reappeared");
        require(level.getEntitiesOfClass(ItemEntity.class, OPAQUE_AREA).isEmpty(), "opaque restart replayed duplicate drops");
    }

}
