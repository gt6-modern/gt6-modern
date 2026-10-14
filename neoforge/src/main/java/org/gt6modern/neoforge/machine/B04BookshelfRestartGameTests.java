// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04BookshelfGameTests.*;
import java.util.Comparator;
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
import org.gt6modern.core.machine.BookshelfVariant;

/** Three distinct dedicated-server processes, opt-in only; ordinary full suites never register these gates. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04BookshelfRestartGameTests {
    private static final String PROCESS_ID = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(12544, 100, 12544);
    private static final BlockPos MARKER = BASE.south(4);
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    // A radius-zero region ticket retains FULL data but does not block-tick this distant
    // chunk. A positive countdown can therefore be saved exactly without racing /stop.
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_bookshelf_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(12, 3, 5).inflate(3);

    @SubscribeEvent
    public static void registerRestartTests(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.bookshelfRestartTests")) event.register(B04BookshelfRestartGameTests.class);
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void prepareBookshelvesForRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level);
        require(level.isEmptyBlock(MARKER), "restart marker already exists; use a fresh disposable world");
        String run = UUID.randomUUID().toString();
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            BlockPos pos = pos(variant);
            require(level.isEmptyBlock(pos), "restart bookshelf fixture occupied: " + pos);
            MachineBlockEntity host = place(level, pos, variant, facing(variant));
            require(host.itemHandler(Direction.UP).insertItem(0, B04BookshelfLifecycleGameTests.writtenBook(run + variant.woodName()), false).isEmpty(), "written insertion rejected");
            require(host.itemHandler(Direction.DOWN).insertItem(27, B04BookshelfLifecycleGameTests.enchantedBook(level), false).isEmpty(), "enchanted insertion rejected");
            host.itemHandler(Direction.NORTH).insertItem(6, new ItemStack(timed(variant) ? Items.STONE_BUTTON : Items.LEVER), false);
            host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
            if (timed(variant)) for (int i = 0; i < 13; i++) host.bookshelf().tick();
            host.setChanged();
        }
        CompoundTag marker = new CompoundTag();
        marker.putString("run", run); marker.putString("prepare_process", PROCESS_ID); marker.putString("phase", "prepared");
        writeMarker(level, marker);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            verifyShelves(level, run);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_BOOKSHELF_RESTART_PREPARED process={} run={} shelves=6 contents=18 countdown=107 latch=-1; save-all flush and stop required",
                PROCESS_ID, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifyRestartAndRemoveExactlyOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level);
        CompoundTag marker = readMarker(level);
        String run = marker.getString("run"), previous = marker.getString("prepare_process");
        require(marker.getString("phase").equals("prepared") && !run.isEmpty(), "missing prepared restart phase");
        require(!previous.isEmpty() && !PROCESS_ID.equals(previous), "restart verification requires a distinct process");
        verifyShelves(level, run);
        Container recovered = container(level);
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(pos(variant));
            var stale = host.itemHandler(Direction.UP);
            level.destroyBlock(pos(variant), true);
            require(host.bookshelf().takeContentsForRemoval().isEmpty(), "replayed teardown yielded duplicate contents");
            require(stale.getStackInSlot(0).isEmpty() && stale.insertItem(0, new ItemStack(Items.BOOK), false).getCount() == 1,
                "restart removal left a live stale capability");
        }
        int slot = 1;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, AREA)) {
            require(slot < recovered.getContainerSize(), "unexpected excess drop stacks");
            recovered.setItem(slot++, entity.getItem().copy());
            entity.discard();
        }
        verifyRecovered(level, run);
        marker.putString("remove_process", PROCESS_ID); marker.putString("phase", "removed"); writeMarker(level, marker);
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "destruction replayed after 15 ticks");
            verifyRecovered(level, run);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_BOOKSHELF_RESTART_REMOVED process={} previousProcess={} run={} restoredShelves=6 recoveredContents=18 recoveredShelves=6; save-all flush and stop required",
                PROCESS_ID, previous, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifySecondRestartHasNoDuplicateDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level);
        CompoundTag marker = readMarker(level);
        String run = marker.getString("run"), previous = marker.getString("remove_process");
        require(marker.getString("phase").equals("removed") && !run.isEmpty(), "missing removed restart phase");
        require(!previous.isEmpty() && !PROCESS_ID.equals(previous)
            && !PROCESS_ID.equals(marker.getString("prepare_process")), "third gate needs a third distinct process");
        helper.startSequence().thenExecuteFor(20, () -> {
            for (BookshelfVariant variant : BookshelfVariant.values()) require(level.isEmptyBlock(pos(variant)), "removed shelf reappeared after restart");
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "saved removal replayed drops after restart");
            verifyRecovered(level, run);
        }).thenExecute(() -> {
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_BOOKSHELF_RESTART_VERIFIED process={} previousProcess={} prepareProcess={} run={} recoveredContents=18 recoveredShelves=6 duplicateDrops=false",
                PROCESS_ID, previous, marker.getString("prepare_process"), run);
        }).thenSucceed();
    }

    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart fixture must not share a ticking forced chunk");
        level.getChunkSource().addRegionTicket(TICKET, CHUNK, 0, CHUNK);
        level.getChunk(CHUNK.x, CHUNK.z);
    }
    private static BlockPos pos(BookshelfVariant variant) { return BASE.east(variant.ordinal() * 2); }
    private static boolean timed(BookshelfVariant variant) { return variant.ordinal() % 2 == 0; }
    private static Direction facing(BookshelfVariant variant) {
        return new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[variant.ordinal() % 4];
    }
    private static Container container(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof Container, "restart marker chest is missing");
        return (Container) level.getBlockEntity(MARKER);
    }
    private static void writeMarker(ServerLevel level, CompoundTag marker) {
        ItemStack stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        container(level).setItem(0, stack);
    }
    private static CompoundTag readMarker(ServerLevel level) {
        CustomData data = container(level).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "restart marker data is missing"); return data.copyTag();
    }
    private static void verifyShelves(ServerLevel level, String run) {
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            require(level.getBlockEntity(pos(variant)) instanceof MachineBlockEntity, "persisted shelf missing " + variant);
            MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(pos(variant));
            require(host.entry().id().equals(variant.id()), "restart changed wood identity");
            require(host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing(variant), "restart changed facing");
            require(host.bookshelf().redstoneDelay() == (timed(variant) ? 107 : -1), "restart changed countdown/latch " + variant);
            require(ItemStack.isSameItemSameComponents(B04BookshelfLifecycleGameTests.writtenBook(run + variant.woodName()), host.bookshelf().stackInSlot(0)), "restart lost authored pages");
            require(ItemStack.isSameItemSameComponents(B04BookshelfLifecycleGameTests.enchantedBook(level), host.bookshelf().stackInSlot(27)), "restart lost stored enchantments");
            require(host.bookshelf().stackInSlot(6).is(timed(variant) ? Items.STONE_BUTTON : Items.LEVER), "restart lost stored control");
            require(host.bookshelf().enchantPowerBonus() == 0.25F, "restart changed source book points");
        }
    }
    private static void verifyRecovered(ServerLevel level, String run) {
        Container recovered = container(level);
        int total = 0, enchanted = 0, buttons = 0, levers = 0;
        for (int slot = 1; slot < recovered.getContainerSize(); slot++) {
            ItemStack item = recovered.getItem(slot); total += item.getCount();
            if (ItemStack.isSameItemSameComponents(item, B04BookshelfLifecycleGameTests.enchantedBook(level))) enchanted += item.getCount();
            if (item.is(Items.STONE_BUTTON)) buttons += item.getCount();
            if (item.is(Items.LEVER)) levers += item.getCount();
        }
        require(total == 24 && enchanted == 6 && buttons == 3 && levers == 3, "recovered counts changed across process: " + total);
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            int written = 0, shelves = 0;
            for (int slot = 1; slot < recovered.getContainerSize(); slot++) {
                ItemStack item = recovered.getItem(slot);
                if (ItemStack.isSameItemSameComponents(item, B04BookshelfLifecycleGameTests.writtenBook(run + variant.woodName()))) written += item.getCount();
                if (item.is(org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(
                        net.minecraft.resources.ResourceLocation.parse(variant.id().toString())).get().asItem())) shelves += item.getCount();
            }
            require(written == 1 && shelves == 1, "recovered identity/components changed for " + variant);
        }
    }
}
