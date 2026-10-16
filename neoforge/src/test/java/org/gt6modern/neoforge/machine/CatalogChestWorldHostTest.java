// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CatalogChestWorldHostTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final String ITEM_PIPELINE_ID = "gt6modern:machine/storage_item/10060";

    private static final Set<String> HISTORICAL_IDS = Set.of(
            "gt6modern:machine/storage_item/0177",
            "gt6modern:machine/storage_item/500178",
            "gt6modern:machine/storage_item/32745");
    private static final Set<String> EXPECTED_IDS = java.util.stream.Stream.concat(HISTORICAL_IDS.stream(),
        java.util.stream.IntStream.range(1, 60).boxed().flatMap(id -> java.util.stream.Stream.of(
            "gt6modern:machine/storage_item/" + id, "gt6modern:machine/storage_item/" + (500 + id))))
        .collect(java.util.stream.Collectors.toUnmodifiableSet());

    private MachineBlock blockFor(String id) {
        Supplier<Block> supplier = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse(id));
        assertNotNull(supplier, "no registered block for " + id);
        return (MachineBlock) supplier.get();
    }

    private MachineBlockEntity newHost(String id) {
        MachineBlock block = blockFor(id);
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER
                .interact(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                        AttachmentInteraction.configure(
                                NamespacedId.parse(itemId), 0, 0, false))
                .attachment();
    }

    @Test
    void exactClassSelectsSixtyMetalsSixtyReinforcedWoodAndUnchangedLootId() {
        List<MachineCatalogEntry> chests = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM)
                .stream()
                .filter(CatalogChestRuntime::handles)
                .toList();
        assertEquals(121, chests.size());
        Set<String> ids = new HashSet<>();
        for (MachineCatalogEntry e : chests) {
            ids.add(e.id().toString());
            assertEquals("gt6modern", e.id().namespace());
            assertEquals("MultiTileEntityChest", e.legacyClass());
            assertTrue(CatalogChestRuntime.handles(e));
        }
        assertEquals(EXPECTED_IDS, ids);
        assertFalse(CatalogChestRuntime.handles(null));
    }

    @Test
    void allWorldBlocksConstructActual54InventoryHost() {
        for (String id : EXPECTED_IDS) {
            MachineBlockEntity be = newHost(id);
            assertNotNull(be.chest());
            CatalogChestRuntime runtime = be.chest();
            assertEquals(54, runtime.itemHandler().getSlots());
            IItemHandler raw = be.itemHandler(null);
            assertNotNull(raw);
            for (Direction side : Direction.values()) {
                IItemHandler sideHandler = be.itemHandler(side);
                assertNotNull(sideHandler);
                assertSame(raw, sideHandler);
            }
            assertSame(raw, be.itemHandler(null));
        }
    }

    @Test
    void nonChestStorageHostYieldsNullRuntimeHandlerProvider() {
        // Registered LootCrate32110 is dormant; do not use either implemented safe family as the negative control.
        MachineCatalogEntry nonChest = MachineCatalog.loadDefault()
                .get(NamespacedId.parse("gt6modern:machine/storage_item/32110")).orElseThrow();
        assertEquals(MachineFamily.STORAGE_ITEM, nonChest.family());
        assertEquals(32110, nonChest.legacyId());
        assertEquals("MultiTileEntityLootCrate", nonChest.legacyClass());
        assertFalse(CatalogChestRuntime.handles(nonChest));
        Block registered = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(nonChest.id().toString())).get();
        assertEquals(MachineBlock.class, registered.getClass());
        MachineBlock block = assertInstanceOf(MachineBlock.class, registered);
        BlockEntity entity = block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(entity);
        assertEquals(MachineBlockEntity.class, entity.getClass());
        MachineBlockEntity be = assertInstanceOf(MachineBlockEntity.class, entity);
        assertNull(be.chest());
        assertNull(be.mechanicalSafe());
        assertNull(be.itemHandler(null));
        assertNull(be.itemHandler(Direction.NORTH));
        assertNull(be.chestMenuProvider());
        assertFalse(block.defaultBlockState().hasAnalogOutputSignal());
    }

    @Test
    void mechanicalSafeHasDedicatedHostWithoutChestRuntimeOrAutomation() {
        // The old safe representative is a real15-slot runtime, still never a chest or automation host.
        MachineCatalogEntry nonChest = MachineCatalog.loadDefault()
                .get(NamespacedId.parse("gt6modern:machine/storage_item/2000179")).orElseThrow();
        assertEquals(MachineFamily.STORAGE_ITEM, nonChest.family());
        assertEquals(2000, nonChest.legacyId());
        assertEquals("MultiTileEntitySafeMechanical", nonChest.legacyClass());
        assertFalse(CatalogChestRuntime.handles(nonChest));
        Block registered = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(nonChest.id().toString())).get();
        assertEquals(MechanicalSafeBlock.class, registered.getClass());
        MechanicalSafeBlock block = assertInstanceOf(MechanicalSafeBlock.class, registered);
        BlockEntity entity = block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(entity);
        assertEquals(MachineBlockEntity.class, entity.getClass());
        MachineBlockEntity be = assertInstanceOf(MachineBlockEntity.class, entity);
        assertNull(be.chest());
        assertNotNull(be.mechanicalSafe());
        assertEquals(15, be.mechanicalSafe().getContainerSize());
        assertNull(be.itemHandler(null));
        assertNull(be.itemHandler(Direction.NORTH));
        assertNull(be.chestMenuProvider());
        assertFalse(block.defaultBlockState().hasAnalogOutputSignal());
    }

    @Test
    void chestItemsKeepPreviousStack64UntilSafeLegacyMigrationIsAvailable() {
        for (String id : HISTORICAL_IDS) {
            MachineBlock block = blockFor(id);
            assertEquals(64, block.asItem().getDefaultInstance().getMaxStackSize());
        }
        List<MachineCatalogEntry> others = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM)
                .stream()
                .filter(e -> !CatalogChestRuntime.handles(e))
                .toList();
        assertFalse(others.isEmpty());
        for (MachineCatalogEntry e : others) {
            Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(e.id().toString())).get();
            int expectedStackSize = org.gt6modern.core.machine.BookshelfVariant.forEntry(e)
                .map(org.gt6modern.core.machine.BookshelfVariant::maxItemStack)
                .orElse(CatalogMechanicalSafeRuntime.handles(e) ? CatalogMechanicalSafeRuntime.maxItemStack(e)
                    : CatalogKeyLockedSafeRuntime.handles(e) ? CatalogKeyLockedSafeRuntime.maxItemStack(e)
                    : org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(e).isPresent()
                        ? org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(e).orElseThrow().maxItemStack()
                    : org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(e).isPresent()
                        ? org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(e).orElseThrow().maxItemStack()
                    : org.gt6modern.core.machine.MaterialHopperVariant.forEntry(e).isPresent()
                        ? org.gt6modern.core.machine.MaterialHopperVariant.forEntry(e).orElseThrow().maxItemStack()
                    : org.gt6modern.core.machine.MaterialStorageVariant.forEntry(e).isPresent()
                        ? org.gt6modern.core.machine.MaterialStorageVariant.forEntry(e).orElseThrow().maxItemStack()
                    : org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(e).isPresent()
                        ? org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(e).orElseThrow()
                            .maxItemStack(e.legacyClass().equals("MultiTileEntityBookShelf"))
                    : (ITEM_PIPELINE_ID.equals(e.id().toString()) || e.legacyId() == 32709
                    || CatalogBottleCrateRuntime.handles(e) && e.legacyId() != 8700) ? 16 : 64);
            assertEquals(expectedStackSize, block.asItem().getDefaultInstance().getMaxStackSize(), e.id().toString());
        }
    }

    @Test
    void dedicated10060KeepsSourceStack16WithoutChestMenuOrLocalInventory() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().get(NamespacedId.parse(ITEM_PIPELINE_ID)).orElseThrow();
        assertEquals(MachineFamily.STORAGE_ITEM, entry.family());
        assertEquals(10060, entry.legacyId());
        assertEquals("MultiTileEntityLongDistancePipelineItem", entry.legacyClass());
        assertFalse(CatalogChestRuntime.handles(entry));
        Block registered = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(ITEM_PIPELINE_ID)).get();
        assertEquals(LongDistanceItemPipelineBlock.class, registered.getClass());
        LongDistanceItemPipelineBlock block = assertInstanceOf(LongDistanceItemPipelineBlock.class, registered);
        assertEquals(16, block.asItem().getDefaultInstance().getMaxStackSize());
        BlockEntity entity = block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(entity);
        assertEquals(LongDistanceItemPipelineBlockEntity.class, entity.getClass());
        assertFalse(entity instanceof MachineBlockEntity);
        assertFalse(entity instanceof Container);
        assertFalse(entity instanceof MenuProvider);
        LongDistanceItemPipelineBlockEntity endpoint = assertInstanceOf(LongDistanceItemPipelineBlockEntity.class, entity);
        assertFalse(block.defaultBlockState().hasAnalogOutputSignal());
        CompoundTag before = endpoint.saveWithoutMetadata(REGISTRIES);
        for (IItemHandler handler : List.of(endpoint.itemHandler(null), endpoint.itemHandler(Direction.NORTH))) {
            assertEquals(0, handler.getSlots());
            assertEquals(0, handler.getSlotLimit(0));
            assertTrue(handler.getStackInSlot(0).isEmpty());
            assertFalse(handler.isItemValid(0, new ItemStack(Items.DIAMOND)));
            for (boolean simulate : List.of(true, false)) {
                ItemStack input = new ItemStack(Items.DIAMOND, 5);
                ItemStack unchanged = input.copy();
                assertTrue(ItemStack.matches(unchanged, handler.insertItem(0, input, simulate)));
                assertTrue(ItemStack.matches(unchanged, input));
                assertTrue(handler.extractItem(0, 5, simulate).isEmpty());
            }
        }
        assertEquals(before, endpoint.saveWithoutMetadata(REGISTRIES), "unattached proxy cannot retain offered items");
    }

    @Test
    void unattachedChestHandlerRejectsAutomationWithoutChangingRuntime() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/32745");
        be.chest().setItem(0, new ItemStack(Items.DIAMOND, 19));

        IItemHandler raw = be.itemHandler(null);
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:diamond"));
        IItemHandler covered = be.itemHandler(Direction.NORTH);

        for (IItemHandler handler : List.of(raw, covered)) {
            assertEquals(54, handler.getSlots());
            for (int i = 0; i < 54; i++) {
                assertEquals(64, handler.getSlotLimit(i));
            }
            assertTrue(handler.getStackInSlot(0).isEmpty());
            assertFalse(handler.isItemValid(0, new ItemStack(Items.DIAMOND, 1)));

            for (boolean sim : List.of(true, false)) {
                assertTrue(handler.extractItem(0, 19, sim).isEmpty());

                ItemStack input = new ItemStack(Items.DIAMOND, 5);
                ItemStack remainder = handler.insertItem(1, input, sim);
                assertEquals(5, remainder.getCount());
                assertEquals(5, input.getCount());
            }
        }

        assertEquals(19, be.chest().getItem(0).getCount());
        assertTrue(be.chest().getItem(1).isEmpty());
    }

    @Test
    void saveRoundtripPreservesSparseCustomNameAndCustomData() {
        MachineBlockEntity source = newHost("gt6modern:machine/storage_item/500178");
        CatalogChestRuntime rt = source.chest();
        ItemStack edge0 = new ItemStack(Items.EMERALD, 3);
        edge0.set(DataComponents.CUSTOM_NAME, Component.literal("edge-zero"));
        CompoundTag custom = new CompoundTag();
        custom.putString("note", "hello");
        edge0.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));

        ItemStack edge53 = new ItemStack(Items.GOLD_INGOT, 11);
        edge53.set(DataComponents.CUSTOM_NAME, Component.literal("edge-53"));

        rt.setItem(0, edge0);
        rt.setItem(53, edge53);

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost("gt6modern:machine/storage_item/500178");
        restored.loadAdditional(saved, REGISTRIES);

        CatalogChestRuntime rt2 = restored.chest();
        ItemStack r0 = rt2.getItem(0);
        assertEquals(3, r0.getCount());
        assertEquals(Items.EMERALD, r0.getItem());
        assertEquals(Component.literal("edge-zero"), r0.get(DataComponents.CUSTOM_NAME));
        assertEquals("hello", r0.get(DataComponents.CUSTOM_DATA).copyTag().getString("note"));

        ItemStack r53 = rt2.getItem(53);
        assertEquals(11, r53.getCount());
        assertEquals(Items.GOLD_INGOT, r53.getItem());
        assertEquals(Component.literal("edge-53"), r53.get(DataComponents.CUSTOM_NAME));
        assertTrue(rt2.getItem(1).isEmpty());
    }

    @Test
    void unsupportedOuterSchemaPreservesLiveItems() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/0177");
        CatalogChestRuntime rt = be.chest();
        rt.setItem(5, new ItemStack(Items.DIAMOND, 9));

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/0177");
        donor.chest().setItem(5, new ItemStack(Items.COAL, 3));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putInt("schema_version", 99);
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(9, be.chest().getItem(5).getCount());
        assertEquals(Items.DIAMOND, be.chest().getItem(5).getItem());
    }

    @Test
    void foreignMachineIdPreservesLiveItems() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/500178");
        be.chest().setItem(10, new ItemStack(Items.IRON_INGOT, 4));

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/32745");
        donor.chest().setItem(10, new ItemStack(Items.GOLD_INGOT, 7));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putString("machine_id", "gt6modern:machine/storage_item/999999");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(4, be.chest().getItem(10).getCount());
        assertEquals(Items.IRON_INGOT, be.chest().getItem(10).getItem());
    }

    @Test
    void missingMachineIdPreservesLiveItems() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/32745");
        be.chest().setItem(20, new ItemStack(Items.REDSTONE, 13));

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/32745");
        donor.chest().setItem(20, new ItemStack(Items.LAPIS_LAZULI, 5));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.remove("machine_id");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(13, be.chest().getItem(20).getCount());
        assertEquals(Items.REDSTONE, be.chest().getItem(20).getItem());
    }

    @Test
    void wrongTypedMachineIdPreservesLiveItems() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/0177");
        be.chest().setItem(21, new ItemStack(Items.REDSTONE, 11));

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/0177");
        donor.chest().setItem(21, new ItemStack(Items.LAPIS_LAZULI, 2));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putInt("machine_id", 42);
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(11, be.chest().getItem(21).getCount());
        assertEquals(Items.REDSTONE, be.chest().getItem(21).getItem());
    }

    @Test
    void corruptNestedInvalidSchemaPreservesItemsAndCovers() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/0177");
        be.chest().setItem(7, new ItemStack(Items.COAL, 6));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> before = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(before.isPresent());

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/0177");
        donor.chest().setItem(7, new ItemStack(Items.DIAMOND, 2));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:iron_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        CompoundTag nested = new CompoundTag();
        nested.putInt("schema_version", 7);
        nested.putInt("size", 999);
        machine.put("catalog_chest", nested);
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(6, be.chest().getItem(7).getCount());
        assertEquals(Items.COAL, be.chest().getItem(7).getItem());
        Optional<SideAttachment> after = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(after.isPresent());
        assertEquals(before.get(), after.get());
        assertSame(before.get(), after.get());
    }

    @Test
    void corruptNestedWrongTypedPayloadPreservesItemsAndCovers() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/500178");
        be.chest().setItem(11, new ItemStack(Items.EMERALD, 4));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> before = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(before.isPresent());

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/500178");
        donor.chest().setItem(11, new ItemStack(Items.DIAMOND, 9));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:iron_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putString("catalog_chest", "nope");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(4, be.chest().getItem(11).getCount());
        assertEquals(Items.EMERALD, be.chest().getItem(11).getItem());
        Optional<SideAttachment> after = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(after.isPresent());
        assertEquals(before.get(), after.get());
        assertSame(before.get(), after.get());
    }

    @Test
    void absentNestedLegacyRestoresIncomingCoversAndRetainsLiveItems() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/32745");
        be.chest().setItem(30, new ItemStack(Items.LAPIS_LAZULI, 8));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> beforeTarget = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(beforeTarget.isPresent());

        MachineBlockEntity donor = newHost("gt6modern:machine/storage_item/32745");
        donor.chest().setItem(30, new ItemStack(Items.COAL, 1));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:iron_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.remove("catalog_chest");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(8, be.chest().getItem(30).getCount());
        assertEquals(Items.LAPIS_LAZULI, be.chest().getItem(30).getItem());
        Optional<SideAttachment> after = be.attachments().attachment(AttachmentSide.NORTH);
        assertTrue(after.isPresent());
        SideAttachment donorAttachment = filter("minecraft:iron_ingot");
        assertEquals(donorAttachment, after.get());
    }

    @Test
    void noLevelProviderCannotCreateMenuAndStillValidFalse() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/0177");
        CatalogChestRuntime rt = be.chest();
        assertNotNull(be.chestMenuProvider());
        assertNull(be.chestMenuProvider().createMenu(0, new Inventory(null), null));
        assertFalse(rt.stillValid(null));
        assertFalse(be.chestStillValid(null));
        assertFalse(be.canOpenChest(null));
    }

    @Test
    void comparatorSignalArithmetic() {
        MachineBlockEntity be = newHost("gt6modern:machine/storage_item/0177");
        CatalogChestRuntime rt = be.chest();
        assertEquals(0, AbstractContainerMenu.getRedstoneSignalFromContainer(rt));

        rt.setItem(0, new ItemStack(Items.DIAMOND, 1));
        assertEquals(1, AbstractContainerMenu.getRedstoneSignalFromContainer(rt));

        for (int i = 0; i < 54; i++) {
            rt.setItem(i, new ItemStack(Items.DIAMOND, 64));
        }
        assertEquals(15, AbstractContainerMenu.getRedstoneSignalFromContainer(rt));

        BlockState state = blockFor("gt6modern:machine/storage_item/0177").defaultBlockState();
        assertTrue(blockFor("gt6modern:machine/storage_item/0177").hasAnalogOutputSignal(state));
    }

    @Test void paidChestCoversArePrivateResavedAndRecoveredExactlyOnce() {
        for (String id : List.of("0177", "500178")) {
        var host = newHost("gt6modern:machine/storage_item/" + id);
        CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
        var old = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var expected = filter("minecraft:diamond");
        old.install(AttachmentSide.NORTH, expected);
        saved.getCompound("gt6modern_machine").put("covers", old.savePersistent());
        host.loadAdditional(saved, REGISTRIES);
        assertTrue(host.hasChestLegacyCover(AttachmentSide.NORTH));
        assertTrue(host.attachments().attachment(AttachmentSide.NORTH).isEmpty());
        assertFalse(host.canInstallAttachment(AttachmentSide.NORTH));
        assertFalse(host.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.ANY_TICKING));
        assertSame(host.itemHandler(null), host.itemHandler(Direction.NORTH));
        var restored = newHost("gt6modern:machine/storage_item/" + id);
        restored.loadAdditional(host.saveWithoutMetadata(REGISTRIES), REGISTRIES);
        assertEquals(expected, restored.removeChestLegacyCover(AttachmentSide.NORTH).orElseThrow());
        assertTrue(restored.removeChestLegacyCover(AttachmentSide.NORTH).isEmpty());
        var third = newHost("gt6modern:machine/storage_item/" + id);
        third.loadAdditional(restored.saveWithoutMetadata(REGISTRIES), REGISTRIES);
        assertFalse(third.hasChestLegacyCover(AttachmentSide.NORTH));
        }
    }

    @Test void wrongMaterialPayloadCannotReplaceInventoryOrRecoverableCover() {
        var first = newHost("gt6modern:machine/storage_item/1");
        var second = newHost("gt6modern:machine/storage_item/2");
        first.chest().setItem(0, new ItemStack(Items.DIAMOND, 7));
        second.chest().setItem(0, new ItemStack(Items.COAL, 3));
        second.loadAdditional(first.saveWithoutMetadata(REGISTRIES), REGISTRIES);
        assertEquals(3, second.chest().getItem(0).getCount());
        assertTrue(second.chest().getItem(0).is(Items.COAL));
    }

    @Test void rejectedPaidChestSnapshotStaysWholeAndInertUntilCompleteRecovery() {
        for (int mode = 0; mode < 12; mode++) {
            var host = newHost("gt6modern:machine/storage_item/0177");
            host.chest().setItem(0, new ItemStack(Items.COAL, 3));
            var old = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            old.install(AttachmentSide.NORTH, filter("minecraft:diamond"));
            CompoundTag good = host.saveWithoutMetadata(REGISTRIES);
            good.getCompound("gt6modern_machine").put("covers", old.savePersistent());
            host.loadAdditional(good, REGISTRIES);
            var donor = newHost("gt6modern:machine/storage_item/0177");
            donor.chest().setItem(0, new ItemStack(Items.DIAMOND, 7));
            CompoundTag incoming = donor.saveWithoutMetadata(REGISTRIES);
            incoming.getCompound("gt6modern_machine").put("covers", old.savePersistent());
            CompoundTag supported = incoming.copy();
            CompoundTag machine = incoming.getCompound("gt6modern_machine");
            CompoundTag covers = machine.getCompound("covers");
            switch (mode) {
                case 0 -> covers.putInt("schema_version", 99);
                case 1 -> covers.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putString("id", "missing:paid_cover");
                case 2 -> machine.putString("covers", "opaque paid record");
                case 3 -> covers.putString("sides", "not a list");
                case 4 -> { var malformed = new net.minecraft.nbt.ListTag(); malformed.add(net.minecraft.nbt.StringTag.valueOf("paid")); covers.put("sides", malformed); }
                case 5 -> covers.putString("host_state", "opaque state");
                case 6 -> machine.putString("catalog_chest", "opaque inventory");
                case 7 -> machine.putInt("schema_version", 99);
                case 8 -> machine.putString("machine_id", "missing:chest");
                case 9 -> incoming.putString("gt6modern_machine", "opaque whole owner");
                case 10 -> covers.getList("sides", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0).putInt("state", 1);
                case 11 -> { var malformed = new net.minecraft.nbt.ListTag(); malformed.add(net.minecraft.nbt.StringTag.valueOf("paid")); machine.put("covers", malformed); }
                default -> throw new AssertionError(mode);
            }
            var expected = incoming.get("gt6modern_machine").copy();
            host.loadAdditional(incoming, REGISTRIES);
            assertTrue(host.hasUnreadableChestSnapshot(), "mode " + mode);
            assertEquals(3, host.chest().getItem(0).getCount());
            assertTrue(host.chest().getItem(0).is(Items.COAL));
            assertFalse(host.hasChestLegacyCover(AttachmentSide.NORTH));
            assertTrue(host.removeChestLegacyCover(AttachmentSide.NORTH).isEmpty());
            var pool = new EnderGarbageItemPool();
            host.applyChestLockerExplosion(net.minecraft.util.RandomSource.create(42), pool);
            assertEquals(3, host.chest().getItem(0).getCount());
            // A metadata/client-style partial update must not reinterpret the opaque owner.
            host.loadAdditional(new CompoundTag(), REGISTRIES);
            assertEquals(expected, host.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
            incoming.putString("gt6modern_machine", "caller mutation");
            assertEquals(expected, host.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
            var reloaded = newHost("gt6modern:machine/storage_item/0177");
            reloaded.loadAdditional(host.saveWithoutMetadata(REGISTRIES), REGISTRIES);
            assertTrue(reloaded.hasUnreadableChestSnapshot());
            assertTrue(reloaded.chest().isEmpty());
            assertEquals(expected, reloaded.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
            host.loadAdditional(supported, REGISTRIES);
            assertFalse(host.hasUnreadableChestSnapshot());
            assertTrue(host.chest().getItem(0).is(Items.DIAMOND));
            assertEquals(7, host.chest().getItem(0).getCount());
            assertEquals(filter("minecraft:diamond"), host.removeChestLegacyCover(AttachmentSide.NORTH).orElseThrow());
            assertTrue(host.removeChestLegacyCover(AttachmentSide.NORTH).isEmpty());
        }
    }

    @Test void supportedCoverlessChestSnapshotResetsOldRecoveryAndGenericShellIsEmpty() {
        for (int schema : new int[]{1, 2}) for (boolean genericShell : new boolean[]{false, true}) {
            var host = newHost("gt6modern:machine/storage_item/0177");
            host.chest().setItem(0, new ItemStack(Items.DIAMOND, 7));
            var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            covers.install(AttachmentSide.NORTH, filter("minecraft:diamond"));
            var saved = host.saveWithoutMetadata(REGISTRIES);
            saved.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
            host.loadAdditional(saved, REGISTRIES);
            var broken = saved.copy(); broken.getCompound("gt6modern_machine").putString("covers", "opaque");
            host.loadAdditional(broken, REGISTRIES);
            var replacement = newHost("gt6modern:machine/storage_item/0177").saveWithoutMetadata(REGISTRIES);
            replacement.getCompound("gt6modern_machine").putInt("schema_version", schema);
            if (genericShell) replacement.getCompound("gt6modern_machine").remove("catalog_chest");
            host.loadAdditional(replacement, REGISTRIES);
            assertFalse(host.hasUnreadableChestSnapshot());
            assertTrue(host.chest().isEmpty());
            assertFalse(host.hasChestLegacyCover(AttachmentSide.NORTH));
            host.loadAdditional(host.saveWithoutMetadata(REGISTRIES), REGISTRIES);
            assertTrue(host.removeChestLegacyCover(AttachmentSide.NORTH).isEmpty());
        }
    }

    @Test void opaqueChestTransitionNotifiesAfterItsComparatorGateChanges() {
        var host = newHost("gt6modern:machine/storage_item/0177");
        host.chest().setItem(0, new ItemStack(Items.DIAMOND, 64));
        var supported = host.saveWithoutMetadata(REGISTRIES);
        var rejected = supported.copy(); rejected.getCompound("gt6modern_machine").putString("covers", "opaque paid cover");
        var observed = new java.util.ArrayList<Boolean>();
        host.observeChangedForTest(() -> observed.add(host.hasUnreadableChestSnapshot()));
        host.loadAdditional(rejected, REGISTRIES);
        assertFalse(observed.isEmpty());
        assertTrue(observed.getLast(), "entry notification must see opaque comparator gate");
        assertEquals(rejected.get("gt6modern_machine"), host.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
        observed.clear(); host.loadAdditional(new CompoundTag(), REGISTRIES);
        assertTrue(observed.isEmpty(), "missing-root partial update must not toggle the gate");
        host.loadAdditional(supported, REGISTRIES);
        assertFalse(observed.isEmpty());
        assertFalse(observed.getLast(), "restoration must notify after clearing the opaque comparator gate");
        assertEquals(64, host.chest().getItem(0).getCount());
        assertTrue(host.chest().getItem(0).is(Items.DIAMOND));
    }

}
