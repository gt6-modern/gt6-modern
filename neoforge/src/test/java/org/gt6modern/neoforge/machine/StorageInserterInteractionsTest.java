// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.item.Gt6ArrowItems;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/** Uses the repository's NeoForge unit-test bootstrap; live authority belongs to GameTests. */
class StorageInserterInteractionsTest {
    private static CatalogMassStorageRuntime runtime(int capacity) {
        return new CatalogMassStorageRuntime(capacity, () -> {}, () -> true);
    }

    private static Inventory inventory() {
        Inventory inventory = new Inventory(null);
        inventory.selected = 2;
        return inventory;
    }

    private static boolean insert(Inventory inventory, boolean onlyHand, CatalogMassStorageRuntime runtime) {
        return StorageInserterInteractions.insertInventory(inventory, onlyHand, runtime,
                () -> runtime.itemHandler(Direction.NORTH));
    }

    private static ItemStack named(Item item, int count, String name) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    @Test
    void exactCatalogIdentityOnlyAndNewCoversDeniedOnAllSixSides() {
        assertFalse(StorageInserterInteractions.handles((org.gt6modern.core.machine.MachineCatalogEntry) null));
        var entries = MachineCatalog.loadDefault().entries();
        for (var entry : entries) {
            assertEquals(entry.legacyId() == 32751, StorageInserterInteractions.handles(entry), entry.id().toString());
        }
        var inserters = entries.stream().filter(StorageInserterInteractions::handles).toList();
        assertEquals(1, inserters.size());
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(inserters.getFirst().id().toString()));
        assertNotNull(supplier);
        MachineBlock block = assertInstanceOf(MachineBlock.class, supplier.get());
        MachineBlockEntity be = assertInstanceOf(MachineBlockEntity.class,
                block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
        for (AttachmentSide side : AttachmentSide.values()) assertFalse(be.canInstallAttachment(side));
        assertFalse(be.canUseStorageInserterTarget(null));
        assertFalse(be.canUseStorage(null));
    }

    @Test
    void automaticExclusionsUseApprovedArrowAndTorchFamiliesButNotAllProjectilesOrTools() {
        for (Item item : List.of(Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW,
                Items.FIRE_CHARGE, Items.TORCH, Items.SOUL_TORCH,
                Gt6ArrowItems.WOODEN_ARROW.get(), Gt6ArrowItems.PLASTIC_ARROW.get(),
                Gt6ArrowItems.POTION_ARROW.get())) {
            assertFalse(StorageInserterInteractions.automaticCandidate(new ItemStack(item), true), item.toString());
        }
        for (Item item : List.of(Items.REDSTONE_TORCH, Items.EGG, Items.SNOWBALL, Items.ENDER_PEARL,
                Items.STONE, Items.DIAMOND_PICKAXE, Items.BOW, Items.TRIDENT)) {
            assertTrue(StorageInserterInteractions.automaticCandidate(new ItemStack(item), true), item.toString());
        }
        assertFalse(StorageInserterInteractions.automaticCandidate(ItemStack.EMPTY, true));
    }

    @Test
    void allSixAuthoritativeAmmoFormsRemainExcludedWithAnExistingFilter() {
        for (String path : List.of("arrow", "arrow_gt_wood", "arrow_gt_plastic",
                "bullet_gt_small", "bullet_gt_medium", "bullet_gt_large")) {
            var supplier = Gt6Items.catalogFormItems().get(ResourceLocation.parse("gt6modern:form_" + path));
            assertNotNull(supplier, path);
            MaterialFormItem item = assertInstanceOf(MaterialFormItem.class, supplier.get());
            assertTrue(item.form().legacyTags().contains("AMMO_ALIKE"), path);
            assertFalse(StorageInserterInteractions.automaticCandidate(new ItemStack(item), true), path);
        }
    }

    @Test
    void manualInsertionBypassesAutomaticRestrictionsAndUsesOnlySelectedSlot() {
        for (Item item : List.of(Items.ARROW, Items.FIRE_CHARGE, Items.TORCH, Items.DIAMOND_PICKAXE)) {
            Inventory inventory = inventory();
            inventory.items.set(2, new ItemStack(item));
            inventory.items.set(9, new ItemStack(Items.STONE, 7));
            CatalogMassStorageRuntime runtime = runtime(10);
            assertTrue(insert(inventory, true, runtime));
            assertTrue(inventory.getSelected().isEmpty());
            assertEquals(7, inventory.items.get(9).getCount());
            assertTrue(runtime.filterStack().is(item));
            assertEquals(1, runtime.wholeCount());
        }
    }

    @Test
    void automaticInsertionUsesOnlySlotsNineThroughThirtyFiveWithoutEarlyBreak() {
        Inventory inventory = inventory();
        for (int slot = 0; slot < 9; slot++) {
            if (slot != inventory.selected) inventory.items.set(slot, new ItemStack(Items.STONE, 3));
        }
        inventory.armor.set(0, new ItemStack(Items.STONE, 4));
        inventory.offhand.set(0, new ItemStack(Items.STONE, 5));
        inventory.items.set(9, new ItemStack(Items.DIAMOND, 6));
        inventory.items.set(10, new ItemStack(Items.ARROW, 7));
        inventory.items.set(11, new ItemStack(Items.STONE, 8));
        inventory.items.set(35, new ItemStack(Items.STONE, 9));
        CatalogMassStorageRuntime runtime = runtime(100);
        runtime.insert(new ItemStack(Items.STONE), false);
        runtime.extract(1, false);
        assertTrue(insert(inventory, false, runtime));
        assertEquals(17, runtime.wholeCount());
        assertEquals(6, inventory.items.get(9).getCount());
        assertEquals(7, inventory.items.get(10).getCount());
        assertTrue(inventory.items.get(11).isEmpty());
        assertTrue(inventory.items.get(35).isEmpty());
        for (int slot = 0; slot < 9; slot++) {
            assertEquals(slot == inventory.selected ? 0 : 3, inventory.items.get(slot).getCount());
        }
        assertEquals(4, inventory.armor.getFirst().getCount());
        assertEquals(5, inventory.offhand.getFirst().getCount());
    }

    @Test
    void automaticSlotOrderChoosesTheFirstEligibleIdentity() {
        Inventory inventory = inventory();
        inventory.items.set(9, new ItemStack(Items.ARROW, 2));
        inventory.items.set(10, new ItemStack(Items.DIAMOND, 3));
        inventory.items.set(11, new ItemStack(Items.STONE, 4));
        inventory.items.set(12, new ItemStack(Items.DIAMOND, 5));
        CatalogMassStorageRuntime runtime = runtime(100);
        assertTrue(insert(inventory, false, runtime));
        assertTrue(runtime.filterStack().is(Items.DIAMOND));
        assertEquals(8, runtime.wholeCount());
        assertEquals(2, inventory.items.get(9).getCount());
        assertEquals(4, inventory.items.get(11).getCount());
    }

    @Test
    void nonstackableCannotBootstrapAutomaticallyButRetainedZeroFilterAcceptsIt() {
        Inventory inventory = inventory();
        inventory.items.set(9, named(Items.DIAMOND_PICKAXE, 1, "kept"));
        CatalogMassStorageRuntime runtime = runtime(10);
        assertFalse(insert(inventory, false, runtime));
        assertTrue(runtime.filterStack().isEmpty());
        runtime.insert(inventory.items.get(9).copy(), false);
        runtime.extract(1, false);
        assertEquals(0, runtime.wholeCount());
        assertFalse(runtime.filterStack().isEmpty());
        assertTrue(insert(inventory, false, runtime));
        assertTrue(inventory.items.get(9).isEmpty());
        assertEquals(1, runtime.wholeCount());
    }

    @Test
    void emptyFilterRestrictionIsReevaluatedAfterEachSlot() {
        Inventory inventory = inventory();
        inventory.items.set(9, new ItemStack(Items.DIAMOND_PICKAXE));
        inventory.items.set(10, new ItemStack(Items.STONE, 2));
        inventory.items.set(11, new ItemStack(Items.DIAMOND_PICKAXE));
        CatalogMassStorageRuntime runtime = runtime(10);
        AtomicInteger offers = new AtomicInteger();
        assertTrue(StorageInserterInteractions.insertInventory(inventory, false, runtime, () -> {
            offers.incrementAndGet();
            return runtime.itemHandler(Direction.NORTH);
        }));
        assertEquals(2, offers.get(), "slot 9 skipped before filter; slots 10 and 11 offered");
        assertEquals(2, runtime.wholeCount());
        assertEquals(1, inventory.items.get(9).getCount());
        assertEquals(1, inventory.items.get(11).getCount());
    }

    @Test
    void heldPartialAcceptancePreservesEveryComponentAndExactRemainder() {
        Inventory inventory = inventory();
        ItemStack original = named(Items.DIAMOND, 7, "component identity");
        inventory.items.set(2, original);
        CatalogMassStorageRuntime runtime = runtime(3);
        assertTrue(insert(inventory, true, runtime));
        assertEquals(3, runtime.wholeCount());
        assertEquals(4, inventory.getSelected().getCount());
        assertTrue(ItemStack.isSameItemSameComponents(original, inventory.getSelected()));
        assertTrue(ItemStack.isSameItemSameComponents(original, runtime.filterStack()));
        assertEquals(7, runtime.wholeCount() + inventory.getSelected().getCount());
        ItemStack remainder = inventory.getSelected();
        assertFalse(insert(inventory, true, runtime));
        assertSame(remainder, inventory.getSelected());
    }

    @Test
    void unavailableInactiveSealedAndDifferentComponentTargetsLeaveOriginalStackUntouched() {
        Inventory inventory = inventory();
        ItemStack original = named(Items.DIAMOND, 4, "original");
        inventory.items.set(2, original);
        CatalogMassStorageRuntime runtime = runtime(20);
        assertFalse(StorageInserterInteractions.insertInventory(inventory, true, runtime, () -> null));
        assertSame(original, inventory.getSelected());
        CatalogMassStorageRuntime inactive = new CatalogMassStorageRuntime(20, () -> {}, () -> false);
        assertFalse(insert(inventory, true, inactive));
        assertEquals(0, inactive.wholeCount());
        assertSame(original, inventory.getSelected());
        runtime.setMode(MassStorageState.MODE_SEALED);
        assertFalse(insert(inventory, true, runtime));
        assertSame(original, inventory.getSelected());
        runtime.setMode(0);
        runtime.insert(named(Items.DIAMOND, 1, "different"), false);
        assertFalse(insert(inventory, true, runtime));
        assertSame(original, inventory.getSelected());
        assertEquals(4, original.getCount());
        assertEquals(Component.literal("original"), original.get(DataComponents.CUSTOM_NAME));
        assertEquals(1, runtime.wholeCount());
    }

    @Test
    void eachOfferResolvesCurrentTargetInsteadOfRetainingAHandlerAcrossSlots() {
        Inventory inventory = inventory();
        inventory.items.set(9, new ItemStack(Items.STONE, 2));
        inventory.items.set(10, new ItemStack(Items.STONE, 3));
        CatalogMassStorageRuntime runtime = runtime(10);
        AtomicInteger offers = new AtomicInteger();
        assertTrue(StorageInserterInteractions.insertInventory(inventory, false, runtime,
                () -> offers.incrementAndGet() == 1 ? runtime.itemHandler(Direction.NORTH) : null));
        assertEquals(2, offers.get());
        assertEquals(2, runtime.wholeCount());
        assertTrue(inventory.items.get(9).isEmpty());
        assertEquals(3, inventory.items.get(10).getCount());
    }

    @Test
    void frontCoverResourcePolicyRejectsWithoutDebitAndAllowsLaterMatchingSlots() {
        Inventory inventory = inventory();
        ItemStack denied = named(Items.GOLD_INGOT, 4, "cover rejects");
        inventory.items.set(9, denied);
        inventory.items.set(10, named(Items.IRON_INGOT, 3, "cover accepts"));
        var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var filter = Gt6Attachments.ITEM_FILTER.interact(AttachmentSide.NORTH,
                Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                AttachmentInteraction.configure(NamespacedId.parse("minecraft:iron_ingot"), 0, 0, false))
                .attachment();
        covers.install(AttachmentSide.NORTH, filter);
        CatalogMassStorageRuntime runtime = runtime(10);
        assertTrue(StorageInserterInteractions.insertInventory(inventory, false, runtime,
                () -> new PolicyGatedItemHandler(runtime.itemHandler(Direction.NORTH), covers, AttachmentSide.NORTH)));
        assertSame(denied, inventory.items.get(9));
        assertEquals(4, denied.getCount());
        assertTrue(inventory.items.get(10).isEmpty());
        assertEquals(3, runtime.wholeCount());
        assertEquals(Component.literal("cover accepts"), runtime.filterStack().get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void compatibleMaterialFormsUseExistingRuntimeAndPreserveFractionalUnits() {
        Inventory inventory = inventory();
        var copper = MaterialId.gt6Modern("copper");
        ItemStack dust = MaterialFormStacks.create(copper, "dust", 1);
        CatalogMassStorageRuntime runtime = runtime(10);
        runtime.insert(dust, false);
        runtime.extract(1, false);
        inventory.items.set(9, MaterialFormStacks.create(copper, "dust_tiny", 10));
        assertTrue(insert(inventory, false, runtime));
        assertTrue(inventory.items.get(9).isEmpty());
        long u = MaterialAmount.UNITS_PER_WHOLE;
        assertEquals(1, runtime.wholeCount());
        assertEquals(u / 9, runtime.partialUnits());
        assertEquals(10 * (u / 9), runtime.wholeCount() * u + runtime.partialUnits());
        assertTrue(ItemStack.isSameItemSameComponents(dust, runtime.filterStack()));
    }

    @Test
    void existingOverflowConsumesOnlyAcceptedItemsAndConservesDownstreamOutput() {
        Inventory inventory = inventory();
        inventory.items.set(2, named(Items.STONE, 300, "overflow"));
        ItemStackHandler output = new ItemStackHandler(4);
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(10, () -> {}, () -> true, () -> output);
        runtime.setMode(MassStorageState.MODE_OVERFLOW | MassStorageState.MODE_AUTO_OUTPUT);
        assertTrue(insert(inventory, true, runtime));
        assertEquals(34, inventory.getSelected().getCount());
        assertEquals(10, runtime.wholeCount());
        int downstream = 0;
        for (int slot = 0; slot < output.getSlots(); slot++) {
            ItemStack stack = output.getStackInSlot(slot);
            downstream += stack.getCount();
            assertEquals(Component.literal("overflow"), stack.get(DataComponents.CUSTOM_NAME));
        }
        assertEquals(256, downstream);
        assertEquals(300, inventory.getSelected().getCount() + runtime.wholeCount() + downstream);
    }

    @Test
    void floorAndObstructionPredicatesRetainSlabsStairsAndTransparentCarpet() {
        var view = EmptyBlockGetter.INSTANCE;
        var pos = BlockPos.ZERO;
        for (var state : List.of(Blocks.STONE.defaultBlockState(),
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP),
                Blocks.STONE_STAIRS.defaultBlockState())) {
            assertTrue(StorageInserterInteractions.isFloor(state, view, pos), state.toString());
            assertTrue(StorageInserterInteractions.blocksColumn(state, view, pos), state.toString());
        }
        assertFalse(StorageInserterInteractions.isFloor(Blocks.AIR.defaultBlockState(), view, pos));
        assertFalse(StorageInserterInteractions.blocksColumn(Blocks.AIR.defaultBlockState(), view, pos));
        assertFalse(StorageInserterInteractions.blocksColumn(Blocks.SHORT_GRASS.defaultBlockState(), view, pos));
        assertFalse(StorageInserterInteractions.blocksColumn(Blocks.WHITE_CARPET.defaultBlockState(), view, pos));
    }
}
