// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
public final class B04CatalogChestGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String CHEST_0177 = "gt6modern:machine/storage_item/0177";
    private static final String CHEST_500178 = "gt6modern:machine/storage_item/500178";
    private static final String CHEST_32745 = "gt6modern:machine/storage_item/32745";
    private static final List<String> CHEST_IDS = List.of(CHEST_0177, CHEST_500178, CHEST_32745);

    private static MachineBlock blockFor(String id) {
        Supplier<Block> supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        require(supplier != null, "no registered block for " + id);
        Block block = supplier.get();
        require(block instanceof MachineBlock, "not a machine block: " + id);
        return (MachineBlock) block;
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER
                .interact(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                        AttachmentInteraction.configure(NamespacedId.parse(itemId), 0, 0, false))
                .attachment();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static IItemHandler handlerAt(ServerLevel level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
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

    private static MachineBlockEntity placeChest(GameTestHelper helper, BlockPos rel, String id) {
        MachineBlock block = blockFor(id);
        helper.setBlock(rel, block.defaultBlockState());
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(rel);
        var be = level.getBlockEntity(abs);
        require(be instanceof MachineBlockEntity, "no host block entity at " + abs);
        var host = (MachineBlockEntity) be;
        require(host.chest() != null, "chest runtime missing at " + abs);
        return host;
    }

    // ------------------------------------------------------------------
    // (1) registry placement + capability slot cap + cover gating
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void placedChestsExpose54SlotCapabilityOnAllSides(GameTestHelper helper) {
        var level = helper.getLevel();
        int index = 0;
        for (String id : CHEST_IDS) {
            BlockPos rel = new BlockPos(1 + index * 2, 2, 1);
            MachineBlockEntity host = placeChest(helper, rel, id);
            BlockPos abs = helper.absolutePos(rel);

            for (Direction side : Direction.values()) {
                IItemHandler handler = handlerAt(level, abs, side);
                require(handler != null, "null handler on " + side + " for " + id);
                require(handler.getSlots() == CatalogChestRuntime.SLOT_COUNT,
                        "wrong slot count on " + side + " for " + id);
                for (int i = 0; i < handler.getSlots(); i++) {
                    require(handler.getSlotLimit(i) == CatalogChestRuntime.SLOT_LIMIT,
                            "wrong slot limit at " + i + " on " + side + " for " + id);
                }
                require(handler.getStackInSlot(0).isEmpty(), "handler not empty for " + id + " on " + side);
            }

            IItemHandler raw = handlerAt(level, abs, null);
            require(raw != null, "null unsided handler for " + id);
            List<ItemStack> seeded = new ArrayList<>();
            for (int i = 0; i < 54; i++) {
                ItemStack stack = named(Items.DIAMOND, "slöt-" + i, 17);
                host.chest().setItem(i, stack);
                seeded.add(stack);
            }
            for (int i = 0; i < 54; i++) {
                ItemStack got = raw.getStackInSlot(i);
                require(got.getCount() == 17, "count mismatch at " + i + " for " + id);
                require(nameOf(got).equals("slöt-" + i), "component name not distinct at " + i + " for " + id);
            }

            ItemStack incoming = named(Items.DIAMOND, "slöt-7", 1);
            int beforeCount = raw.getStackInSlot(7).getCount();
            ItemStack simulated = raw.insertItem(7, incoming, true);
            require(simulated.isEmpty(), "simulate insert wrong for " + id);
            require(incoming.getCount() == 1, "simulate mutated caller stack for " + id);
            require(raw.getStackInSlot(7).getCount() == beforeCount,
                    "simulate mutated storage for " + id);

            ItemStack extracted = raw.extractItem(7, 3, true);
            require(extracted.getCount() == 3, "simulate extract wrong for " + id);
            require(nameOf(extracted).equals("slöt-7"), "simulate extract lost component for " + id);
            require(raw.getStackInSlot(7).getCount() == beforeCount,
                    "simulate extract mutated storage for " + id);

            if (host.isMaterialChest()) {
                require(!host.canInstallAttachment(AttachmentSide.NORTH), "source Base05 Chest must reject new cover");
                require(handlerAt(level, abs, Direction.NORTH) != null, "source Base05 Chest lost ungated side");
            } else {
            host.attachments().install(AttachmentSide.NORTH, filter("minecraft:diamond"));
            IItemHandler coveredNorth = handlerAt(level, abs, Direction.NORTH);
            require(coveredNorth != null, "north covered handler null for " + id);

            host.chest().setItem(20, ItemStack.EMPTY);
            ItemStack wrong = new ItemStack(Items.STICK, 1);
            ItemStack rejected = coveredNorth.insertItem(20, wrong, true);
            require(rejected.getCount() == 1, "north cover accepted wrong item for " + id);
            IItemHandler south = handlerAt(level, abs, Direction.SOUTH);
            require(south != null, "south handler null for " + id);
            ItemStack accepted = south.insertItem(20, new ItemStack(Items.STICK, 1), true);
            require(accepted.isEmpty(), "south accepted nothing for " + id);
            require(host.chest().getItem(20).isEmpty(), "south cover mutated storage during simulate for " + id);

            }
            index++;
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (2) menu provider / two mock players / slot conservation
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void chestMenuServesTwoMockPlayersWithConservedSlots(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos rel = new BlockPos(1, 2, 1);
        MachineBlockEntity host = placeChest(helper, rel, CHEST_0177);
        BlockPos abs = helper.absolutePos(rel);
        require(host.chestMenuProvider() != null, "null menu provider");

        ServerPlayer a = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        ServerPlayer b = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        a.setGameMode(GameType.SURVIVAL);
        b.setGameMode(GameType.SURVIVAL);
        a.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        b.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);

        Inventory invA = a.getInventory();
        Inventory invB = b.getInventory();
        for (int i = 0; i < invA.getContainerSize(); i++) invA.setItem(i, ItemStack.EMPTY);
        for (int i = 0; i < invB.getContainerSize(); i++) invB.setItem(i, ItemStack.EMPTY);

        ChestMenu menuA = (ChestMenu) host.chestMenuProvider().createMenu(1, invA, a);
        ChestMenu menuB = (ChestMenu) host.chestMenuProvider().createMenu(2, invB, b);
        require(menuA != null, "menu A null");
        require(menuB != null, "menu B null");
        require(menuA.getRowCount() == 6, "menu A not six rows");
        require(menuA.slots.size() == 54 + 36, "menu A slot count wrong");
        require(menuB.slots.size() == 54 + 36, "menu B slot count wrong");

        host.chest().setItem(0, new ItemStack(Items.DIAMOND, 10));
        require(menuA.getSlot(0).getItem().getCount() == 10, "menu A did not read backing");
        require(menuB.getSlot(0).getItem().getCount() == 10, "menu B did not read same backing");
        require(menuA.getSlot(0).getItem().getItem() == menuB.getSlot(0).getItem().getItem(),
                "menus read different backing items");

        ItemStack movedA = menuA.quickMoveStack(a, 0);
        require(movedA.getCount() == 10, "quickMoveStack(A) moved wrong count");
        require(host.chest().getItem(0).isEmpty(), "chest slot not emptied by A");
        require(menuB.getSlot(0).getItem().isEmpty(), "menu B stale after A move");
        int movedIntoA = 0;
        for (int i = 0; i < invA.getContainerSize(); i++) movedIntoA += invA.getItem(i).getCount();
        require(movedIntoA == 10, "player A inventory total wrong");

        host.chest().setItem(3, new ItemStack(Items.GOLD_INGOT, 5));
        ItemStack movedB = menuB.quickMoveStack(b, 3);
        require(movedB.getCount() == 5, "quickMoveStack(B) moved wrong count");
        require(host.chest().getItem(3).isEmpty(), "chest slot not emptied by B");
        int movedIntoB = 0;
        for (int i = 0; i < invB.getContainerSize(); i++) movedIntoB += invB.getItem(i).getCount();
        require(movedIntoB == 5, "player B inventory total wrong");
        int conservedTotal = movedIntoA + movedIntoB + host.chest().getItem(0).getCount()
                + host.chest().getItem(3).getCount();
        require(conservedTotal == 15, "total items not conserved across menus: " + conservedTotal);
        require(AbstractContainerMenu.getRedstoneSignalFromContainer((Container) host.chest()) == 0,
                "chest should read empty after moves");

        // Covered sturdy face above blocks opening.
        BlockPos above = rel.above();
        helper.setBlock(above, Blocks.STONE.defaultBlockState());
        require(!host.canOpenChest(a), "sturdy cover above should block opening");
        require(host.chestMenuProvider().createMenu(3, invA, a) == null,
                "provider should refuse menu with blocked opening");
        helper.setBlock(above, Blocks.AIR.defaultBlockState());
        require(host.canOpenChest(a), "opening should be free again");

        // Replacing the block entity invalidates the old stillValid.
        helper.setBlock(rel, Blocks.AIR.defaultBlockState());
        require(!host.chestStillValid(a), "removed host should not be stillValid");
        require(!host.chestStillValid(b), "removed host should not be stillValid for B");

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (3) vanilla hopper extraction on production ticks
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void hopperBelowChestExtractsNamedDiamonds(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos chestRel = new BlockPos(1, 3, 1);
        BlockPos hopperRel = new BlockPos(1, 2, 1);
        BlockPos lowRel = new BlockPos(1, 1, 1);
        MachineBlockEntity host = placeChest(helper, chestRel, CHEST_500178);
        BlockPos chestAbs = helper.absolutePos(chestRel);

        IItemHandler raw = handlerAt(level, chestAbs, null);
        require(raw != null, "no raw handler for hopper test");
        ItemStack seeded = raw.insertItem(0, named(Items.DIAMOND, "hoppéd", 8), false);
        require(seeded.isEmpty(), "seed insert failed");
        require(host.chest().getItem(0).getCount() == 8, "seed count wrong");

        helper.setBlock(hopperRel, Blocks.HOPPER.defaultBlockState()
                .setValue(HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(lowRel, Blocks.CHEST.defaultBlockState());
        BlockPos lowAbs = helper.absolutePos(lowRel);

        helper.startSequence()
                .thenWaitUntil(() -> require(countNamedChestItems(level, lowAbs, Items.DIAMOND, "hoppéd") > 0,
                        "hopper did not transfer within 80 ticks"))
                .thenExecute(() -> {
                    int remainingChest = countNamed(host.chest(), Items.DIAMOND, "hoppéd");
                    int inHopper = countNamedContainerAt(level, helper.absolutePos(hopperRel), Items.DIAMOND, "hoppéd");
                    int inLow = countNamedChestItems(level, lowAbs, Items.DIAMOND, "hoppéd");
                    require(remainingChest + inHopper + inLow == 8,
                            "hopper transfer was not conserved");
                })
                .thenSucceed();
    }

    private static int countNamed(Container container, net.minecraft.world.item.Item item, String name) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == item && nameOf(stack).equals(name)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int countNamedContainerAt(ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item, String name) {
        var be = level.getBlockEntity(pos);
        if (be instanceof Container container) {
            return countNamed(container, item, name);
        }
        return 0;
    }

    private static int countNamedChestItems(ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item, String name) {
        return countNamedContainerAt(level, pos, item, name);
    }

    // ------------------------------------------------------------------
    // (4) real block replacement drop semantics + idempotent removal
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void blockReplacementDropsExactlyOnceAndRejectsStaleHandlers(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        MachineBlockEntity host = placeChest(helper, rel, CHEST_32745);
        BlockPos abs = helper.absolutePos(rel);

        IItemHandler staleRaw = handlerAt(level, abs, null);
        require(staleRaw != null, "no raw handler before replacement");
        staleRaw.insertItem(0, named(Items.DIAMOND, "alüfa", 3), false);
        staleRaw.insertItem(1, named(Items.DIAMOND, "béta", 4), false);

        host.attachments().install(AttachmentSide.NORTH, filter("minecraft:diamond"));
        IItemHandler staleCovered = handlerAt(level, abs, Direction.NORTH);
        require(staleCovered != null, "no covered handler before replacement");

        // Real replacement through the world.
        BlockState originalState = level.getBlockState(abs);
        MachineBlock block = blockFor(CHEST_32745);
        BlockState replacement = Blocks.STONE.defaultBlockState();
        block.onRemove(originalState, level, abs, replacement, false);
        level.setBlock(abs, replacement, Block.UPDATE_ALL);
        require(level.getBlockState(abs).is(Blocks.STONE), "replacement did not apply");

        // Cached stale capabilities must reject everything without resurrecting the old host.
        require(staleRaw.getStackInSlot(0).isEmpty(), "stale raw returned content");
        require(staleRaw.extractItem(0, 3, true).isEmpty(), "stale raw extracted");
        require(staleRaw.extractItem(0, 3, false).isEmpty(), "stale raw executed extract");
        require(staleRaw.insertItem(0, named(Items.DIAMOND, "gámma", 1), false).getCount() == 1,
                "stale raw accepted insert");
        require(staleCovered.insertItem(0, named(Items.DIAMOND, "délta", 1), false).getCount() == 1,
                "stale covered accepted insert");
        require(staleCovered.extractItem(0, 3, false).isEmpty(), "stale covered extracted");

        // Count dropped item entities by item + custom name.
        AABB box = new AABB(abs).inflate(3.0);
        int alpha = 0;
        int beta = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack s = e.getItem();
            if (s.getItem() == Items.DIAMOND && nameOf(s).equals("alüfa")) alpha += s.getCount();
            if (s.getItem() == Items.DIAMOND && nameOf(s).equals("béta")) beta += s.getCount();
        }
        require(alpha == 3, "alpha drop count wrong: " + alpha);
        require(beta == 4, "beta drop count wrong: " + beta);

        // Direct onRemove retry from the same package must not duplicate drops.
        block.onRemove(originalState, level, abs, replacement, false);
        int alphaAfter = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack s = e.getItem();
            if (s.getItem() == Items.DIAMOND && nameOf(s).equals("alüfa")) alphaAfter += s.getCount();
        }
        require(alphaAfter == 3, "retry duplicated drops: " + alphaAfter);

        // Same-block facing state update keeps inventory and drops nothing.
        MachineBlockEntity other = placeChest(helper, new BlockPos(6, 2, 2), CHEST_32745);
        BlockPos otherAbs = helper.absolutePos(new BlockPos(6, 2, 2));
        other.chest().setItem(0, named(Items.EMERALD, "kéep", 6));
        BlockState updated = level.getBlockState(otherAbs)
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.EAST);
        level.setBlock(otherAbs, updated, Block.UPDATE_ALL);
        var keptBe = level.getBlockEntity(otherAbs);
        require(keptBe == other, "same-block state update replaced the block entity");
        require(other.chest().getItem(0).getCount() == 6, "state update lost inventory");
        require(nameOf(other.chest().getItem(0)).equals("kéep"), "state update lost component");
        int emeraldDrops = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(otherAbs).inflate(2.0))) {
            if (e.getItem().getItem() == Items.EMERALD) emeraldDrops += e.getItem().getCount();
        }
        require(emeraldDrops == 0, "state update dropped items: " + emeraldDrops);

        helper.succeed();
    }

}
