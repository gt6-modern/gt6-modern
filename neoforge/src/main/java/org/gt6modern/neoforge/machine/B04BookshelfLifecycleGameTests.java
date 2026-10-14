// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04BookshelfGameTests.*;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.machine.BookshelfVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Item components, current-owner capability gates, real physical chunk reload and one-shot drops. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BookshelfLifecycleGameTests {
    private B04BookshelfLifecycleGameTests() {}

    static ItemStack writtenBook(String run) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("B04 Shelf"),
            "GT6 source", 1, List.of(Filterable.passThrough(Component.literal("Persisted page " + run))), true));
        return book;
    }
    static ItemStack enchantedBook(ServerLevel level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(
            level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING), 3));
    }

    @GameTest(template = TEMPLATE)
    public static void allSixHostsRoundTripBooksFacingCountdownAndLatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            MachineBlockEntity host = place(level, pos, variant, Direction.EAST);
            ItemStack authored = writtenBook(variant.woodName()), enchanted = enchantedBook(level);
            host.itemHandler(Direction.UP).insertItem(0, authored, false);
            host.itemHandler(Direction.DOWN).insertItem(27, enchanted, false);
            host.itemHandler(Direction.EAST).insertItem(6, new ItemStack(Items.OAK_BUTTON), false);
            host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
            for (int i = 0; i < 13; i++) host.bookshelf().tick();
            require(host.bookshelf().redstoneDelay() == 107, "countdown setup failed");
            CompoundTag saved = host.saveWithFullMetadata(level.registryAccess());
            MachineBlockEntity restored = new MachineBlockEntity(pos, host.getBlockState());
            restored.loadWithComponents(saved, level.registryAccess());
            require(restored.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "facing changed");
            require(restored.bookshelf().redstoneDelay() == 107, "countdown did not persist");
            require(ItemStack.isSameItemSameComponents(authored, restored.bookshelf().stackInSlot(0)), "written book contents lost");
            require(ItemStack.isSameItemSameComponents(enchanted, restored.bookshelf().stackInSlot(27)), "stored enchantments lost");
            require(restored.bookshelf().enchantPowerBonus() == 0.25F, "roundtrip changed enchant membership");
            host.itemHandler(null).insertItem(5, new ItemStack(Items.LEVER), false);
            host.bookshelf().click(5, false, ItemStack.EMPTY, new Inventory(null));
            host.bookshelf().click(5, false, ItemStack.EMPTY, new Inventory(null));
            require(host.bookshelf().redstoneDelay() == -1, "server latch setup failed");
            CompoundTag beforeProjection = restored.bookshelf().save(level.registryAccess());
            restored.handleUpdateTag(host.getUpdateTag(level.registryAccess()), level.registryAccess());
            require(restored.bookshelf().redstoneDelay() == 107, "visual packet overwrote restored countdown");
            require(beforeProjection.equals(restored.bookshelf().save(level.registryAccess())), "visual packet overwrote persistent inventory or signal state");
            require(ItemStack.isSameItemSameComponents(authored, restored.bookshelf().stackInSlot(0)), "visual projection lost restored authored pages");
            require(restored.bookshelf().stackInSlot(5).isEmpty(), "visual projection copied server lever inventory");
            for (int slot = 0; slot < 28; slot++) {
                require(restored.bookshelf().displayTier(slot) == host.bookshelf().displayTier(slot), "visual projection omitted server display tier");
            }
            MachineBlockEntity latched = new MachineBlockEntity(pos, host.getBlockState());
            latched.loadWithComponents(host.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            require(latched.bookshelf().redstoneDelay() == -1 && latched.bookshelf().stackInSlot(5).is(Items.LEVER), "full persistence lost server latch or lever");
            clear(level, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void realDestructionDropsContentsExactlyOnceAndInvalidatesCachedHandlers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            MachineBlockEntity host = place(level, pos, variant, Direction.NORTH);
            for (int slot = 0; slot < 28; slot++) host.itemHandler(Direction.UP).insertItem(slot,
                slot == 27 ? writtenBook(variant.woodName()) : new ItemStack(Items.BOOK), false);
            var stale = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
            require(stale != null, "native bookshelf capability absent");
            level.destroyBlock(pos, true);
            int books = 0, shelves = 0;
            for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2))) {
                if (entity.getItem().is(Items.BOOK) || entity.getItem().is(Items.WRITTEN_BOOK)) books += entity.getItem().getCount();
                if (entity.getItem().is(host.getBlockState().getBlock().asItem())) shelves += entity.getItem().getCount();
                entity.discard();
            }
            require(books == 28 && shelves == 1, "destruction must drop 28 contents + one shelf: " + books + "/" + shelves);
            require(host.bookshelf().takeContentsForRemoval().isEmpty(), "second teardown duplicated contents");
            require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 1, false).isEmpty(), "removed cached capability remained live");
            require(stale.insertItem(0, new ItemStack(Items.BOOK), false).getCount() == 1, "removed cached capability accepted input");
            MachineBlockEntity replacement = place(level, pos, variant, Direction.NORTH);
            host.clearRemoved();
            require(stale.insertItem(0, new ItemStack(Items.BOOK), false).getCount() == 1, "detached prior owner regained authority");
            require(replacement.bookshelf().stackInSlot(0).isEmpty(), "stale handler mutated replacement");
            host.setRemoved(); clear(level, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void shippedOakStacksOfSixtyFourSurviveEnderChestAndItemHandlerRoundTrips(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack oak = new ItemStack(Gt6Blocks.machineBlocks().get(ResourceLocation.parse(BookshelfVariant.OAK.id().toString())).get(), 64);
        require(oak.getMaxStackSize() == 64, "historical Oak stack limit changed");
        PlayerEnderChestContainer original = new PlayerEnderChestContainer(), restored = new PlayerEnderChestContainer();
        original.setItem(0, oak.copy());
        restored.fromTag(original.createTag(level.registryAccess()), level.registryAccess());
        require(restored.getItem(0).getCount() == 64, "EnderChest trimmed shipped Oak stack");
        ItemStackHandler handler = new ItemStackHandler(1), loaded = new ItemStackHandler(1);
        require(handler.insertItem(0, restored.getItem(0), false).isEmpty(), "item handler rejected old Oak stack");
        loaded.deserializeNBT(level.registryAccess(), handler.serializeNBT(level.registryAccess()));
        require(loaded.extractItem(0, 64, false).getCount() == 64, "item-handler roundtrip trimmed Oak stack");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_bookshelf_lifecycle", timeoutTicks = 700)
    public static void physicalChunkUnloadReloadKeepsContentsAndRejectsOldCapabilities(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(923000, 200, 923000);
        ChunkPos chunk = new ChunkPos(pos);
        TicketType<ChunkPos> ticket = TicketType.create("b04_bookshelf_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] ticketOwned = {true};
        level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
        level.getChunk(chunk.x, chunk.z);
        require(level.isEmptyBlock(pos), "physical lifecycle fixture occupied");
        MachineBlockEntity old = place(level, pos, BookshelfVariant.DARK_OAK, Direction.SOUTH);
        LevelChunk oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        old.itemHandler(Direction.UP).insertItem(0, writtenBook("physical-reload"), false);
        old.itemHandler(Direction.DOWN).insertItem(27, enchantedBook(level), false);
        old.itemHandler(Direction.NORTH).insertItem(6, new ItemStack(Items.REDSTONE_TORCH), false);
        old.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
        CompoundTag expected = old.bookshelf().save(level.registryAccess());
        var stale = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        require(stale != null, "missing cached lifecycle capability");
        Runnable cleanup = () -> {
            level.getChunk(chunk.x, chunk.z);
            clear(level, pos);
            if (ticketOwned[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
            ticketOwned[0] = false;
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.getChunkSource().save(true);
        level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); ticketOwned[0] = false;
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.isRemoved(), "waiting for genuine physical chunk unload");
        }).thenExecuteFor(30, () -> {
            require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 1, false).isEmpty(), "unloaded capability remained live");
            require(stale.insertItem(0, new ItemStack(Items.BOOK), false).getCount() == 1, "unloaded capability accepted input");
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "cached access force-loaded shelf chunk");
            require(old.bookshelf().save(level.registryAccess()).equals(expected), "unload changed persisted latch or contents");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); ticketOwned[0] = true;
            level.getChunk(chunk.x, chunk.z);
        }).thenWaitUntil(() -> {
            LevelChunk fresh = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(fresh != null && fresh != oldChunk, "physical reload needs a new LevelChunk");
            require(fresh.getBlockEntities().get(pos) instanceof MachineBlockEntity host && host != old, "physical reload needs new block entity");
        }).thenExecute(() -> {
            MachineBlockEntity fresh = (MachineBlockEntity) level.getBlockEntity(pos);
            require(expected.equals(fresh.bookshelf().save(level.registryAccess())), "physical reload lost actual components or latch");
            require(fresh.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.SOUTH, "chunk reload lost facing");
            old.clearRemoved();
            require(stale.insertItem(1, new ItemStack(Items.BOOK), false).getCount() == 1, "old owner passed current-BE identity gate");
            old.setRemoved();
            require(fresh.itemHandler(Direction.UP).insertItem(1, new ItemStack(Items.BOOK), false).isEmpty(), "new capability did not recover");
            require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "chunk unload caused destruction drops");
        }).thenSucceed();
    }
}
