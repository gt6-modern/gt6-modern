// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Host persistence and routing tests for the real registered Drawer 4000185 and
 * Locker 7300183 catalog machines. Instantiation follows the existing chest
 * host tests: a real registered storage block creates an MBE at zero with a null
 * level (hosted-active predicates deny null level).
 */
class CatalogDrawerLockerWorldHostTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final String DRAWER = "gt6modern:machine/storage_item/4000185";
    private static final String LOCKER = "gt6modern:machine/storage_item/7300183";

    private static net.minecraft.world.level.block.BaseEntityBlock blockFor(String id) {
        Supplier<Block> supplier = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse(id));
        assertNotNull(supplier, "no registered block for " + id);
        return (net.minecraft.world.level.block.BaseEntityBlock) supplier.get();
    }

    private static MachineBlockEntity newHost(String id) {
        net.minecraft.world.level.block.BaseEntityBlock block = blockFor(id);
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER
                .interact(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                        AttachmentInteraction.configure(
                                NamespacedId.parse(itemId), 0, 0, false))
                .attachment();
    }

    private static Optional<SideAttachment> attachment(MachineBlockEntity be, AttachmentSide side) {
        return be.attachments().attachment(side);
    }

    @Test
    void registeredMachinesRouteToOwnRuntimeWithoutCrossRouting() {
        MachineBlockEntity drawer = newHost(DRAWER);
        MachineBlockEntity locker = newHost(LOCKER);

        CatalogDrawerRuntime drawerRt = drawer.drawer();
        CatalogLockerRuntime lockerRt = locker.locker();

        assertNotNull(drawerRt);
        assertNotNull(lockerRt);
        assertSame(drawerRt, drawer.drawer());
        assertSame(lockerRt, locker.locker());

        // Reaching for the other machine's runtime must not return an object.
        assertNull(drawer.locker());
        assertNull(locker.drawer());
        assertNull(locker.chest());
        assertNull(drawer.chest());
    }

    @Test
    void sparseCompleteCustomNameAndDataRoundtripAcrossHost() {
        MachineBlockEntity source = newHost(DRAWER);
        CatalogDrawerRuntime rt = source.drawer();

        ItemStack edge0 = new ItemStack(Items.EMERALD, 3);
        edge0.set(DataComponents.CUSTOM_NAME, Component.literal("drawer-zero"));
        CompoundTag custom = new CompoundTag();
        custom.putString("note", "drawer-data");
        edge0.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));

        ItemStack edge143 = new ItemStack(Items.GOLD_INGOT, 11);
        edge143.set(DataComponents.CUSTOM_NAME, Component.literal("drawer-143"));

        rt.setItem(0, edge0);
        rt.setItem(143, edge143);

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost(DRAWER);
        restored.loadAdditional(saved, REGISTRIES);
        CatalogDrawerRuntime rt2 = restored.drawer();

        ItemStack r0 = rt2.getItem(0);
        assertEquals(3, r0.getCount());
        assertEquals(Items.EMERALD, r0.getItem());
        assertEquals(Component.literal("drawer-zero"), r0.get(DataComponents.CUSTOM_NAME));
        assertEquals("drawer-data",
                r0.get(DataComponents.CUSTOM_DATA).copyTag().getString("note"));

        ItemStack r143 = rt2.getItem(143);
        assertEquals(11, r143.getCount());
        assertEquals(Items.GOLD_INGOT, r143.getItem());
        assertEquals(Component.literal("drawer-143"), r143.get(DataComponents.CUSTOM_NAME));

        assertTrue(rt2.getItem(1).isEmpty());
    }

    @Test
    void lockerSparseCompleteRoundtrip() {
        MachineBlockEntity source = newHost(LOCKER);
        CatalogLockerRuntime rt = source.locker();

        ItemStack slot0 = new ItemStack(Items.DIAMOND, 5);
        slot0.set(DataComponents.CUSTOM_NAME, Component.literal("locker-zero"));
        ItemStack slot3 = new ItemStack(Items.IRON_INGOT, 2);

        rt.setItem(0, slot0);
        rt.setItem(3, slot3);

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost(LOCKER);
        restored.loadAdditional(saved, REGISTRIES);
        CatalogLockerRuntime rt2 = restored.locker();

        assertEquals(5, rt2.getItem(0).getCount());
        assertEquals(Items.DIAMOND, rt2.getItem(0).getItem());
        assertEquals(Component.literal("locker-zero"),
                rt2.getItem(0).get(DataComponents.CUSTOM_NAME));

        assertEquals(2, rt2.getItem(3).getCount());
        assertEquals(Items.IRON_INGOT, rt2.getItem(3).getItem());
        assertTrue(rt2.getItem(1).isEmpty());
    }

    @Test
    void drawerSidedAccessFlagRoundtrips() {
        MachineBlockEntity source = newHost(DRAWER);
        boolean before = source.drawer().isSidedAccess();
        source.drawer().setSidedAccess(!before);
        boolean flipped = source.drawer().isSidedAccess();
        assertNotEquals(before, flipped);

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost(DRAWER);
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(flipped, restored.drawer().isSidedAccess());
    }

    @Test
    void foreignEnvelopeMachineIdRejectsWithoutMutation() {
        MachineBlockEntity be = newHost(DRAWER);
        be.drawer().setItem(5, new ItemStack(Items.EMERALD, 7));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> before = attachment(be, AttachmentSide.NORTH);
        assertTrue(before.isPresent());

        MachineBlockEntity donor = newHost(LOCKER);
        donor.locker().setItem(3, new ItemStack(Items.DIAMOND, 1));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);

        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putString("machine_id", LOCKER);
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(7, be.drawer().getItem(5).getCount());
        assertEquals(Items.EMERALD, be.drawer().getItem(5).getItem());
        Optional<SideAttachment> after = attachment(be, AttachmentSide.NORTH);
        assertTrue(after.isEmpty(), "previous cached cover cannot execute/refund under an opaque owner");
        assertTrue(be.hasUnreadableB04StorageSnapshot());
        assertEquals(root.get("gt6modern_machine"), be.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"),
            "incoming inventory and paid-cover record must remain authoritative together");
    }

    @Test
    void wrongTypedNestedPayloadKeepsInventoryAndQuarantinesWholeCoverOwner() {
        MachineBlockEntity be = newHost(DRAWER);
        be.drawer().setItem(9, new ItemStack(Items.EMERALD, 6));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> before = attachment(be, AttachmentSide.NORTH);
        assertTrue(before.isPresent());

        MachineBlockEntity donor = newHost(DRAWER);
        donor.drawer().setItem(9, new ItemStack(Items.DIAMOND, 9));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:iron_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.putString("catalog_drawer", "nope");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(6, be.drawer().getItem(9).getCount());
        assertEquals(Items.EMERALD, be.drawer().getItem(9).getItem());
        Optional<SideAttachment> after = attachment(be, AttachmentSide.NORTH);
        assertTrue(after.isEmpty(), "previous cached cover cannot execute/refund under an opaque owner");
        assertTrue(be.hasUnreadableB04StorageSnapshot());
        assertEquals(root.get("gt6modern_machine"), be.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"),
            "incoming inventory and paid-cover record must remain authoritative together");
    }

    @Test
    void invalidSchemaNestedPayloadKeepsInventoryAndQuarantinesWholeCoverOwner() {
        MachineBlockEntity be = newHost(LOCKER);
        be.locker().setItem(2, new ItemStack(Items.COAL, 4));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> before = attachment(be, AttachmentSide.NORTH);
        assertTrue(before.isPresent());

        MachineBlockEntity donor = newHost(LOCKER);
        donor.locker().setItem(2, new ItemStack(Items.DIAMOND, 3));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:iron_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        var supported = root.copy();
        CompoundTag machine = root.getCompound("gt6modern_machine");
        CompoundTag nested = new CompoundTag();
        nested.putInt("schema_version", 7);
        nested.putInt("size", 999);
        machine.put("catalog_locker", nested);
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(4, be.locker().getItem(2).getCount());
        assertEquals(Items.COAL, be.locker().getItem(2).getItem());
        Optional<SideAttachment> after = attachment(be, AttachmentSide.NORTH);
        assertTrue(after.isEmpty(), "previous cached cover cannot execute/refund under an opaque owner");
        assertTrue(be.hasUnreadableB04StorageSnapshot());
        assertEquals(root.get("gt6modern_machine"), be.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"),
            "incoming inventory and paid-cover record must remain authoritative together");
        var fresh = newHost(LOCKER);
        fresh.loadAdditional(be.saveWithoutMetadata(REGISTRIES), REGISTRIES);
        assertTrue(fresh.hasUnreadableB04StorageSnapshot());
        assertTrue(fresh.locker().isEmpty(), "rejected inventory must not enter a fresh live host");
        assertEquals(root.get("gt6modern_machine"), fresh.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
        for (var target : java.util.List.of(be, fresh)) {
            target.loadAdditional(new CompoundTag(), REGISTRIES);
            var partial = supported.copy(); partial.getCompound("gt6modern_machine").remove("catalog_locker");
            target.loadAdditional(partial, REGISTRIES);
            assertTrue(target.hasUnreadableB04StorageSnapshot());
            assertEquals(root.get("gt6modern_machine"), target.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
            target.loadAdditional(supported, REGISTRIES);
            assertFalse(target.hasUnreadableB04StorageSnapshot());
            assertEquals(supported.get("gt6modern_machine"), target.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"),
                "complete supported recovery must restore incoming inventory and cover together");
            assertEquals(donor.locker().save(REGISTRIES), target.locker().save(REGISTRIES));
            assertEquals(attachment(donor, AttachmentSide.NORTH), attachment(target, AttachmentSide.NORTH));
        }
    }

    @Test
    void absentNestedKeyIsCompatibleWithOldShellAndRetainsLiveItems() {
        MachineBlockEntity be = newHost(DRAWER);
        be.drawer().setItem(40, new ItemStack(Items.LAPIS_LAZULI, 8));
        be.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));

        MachineBlockEntity donor = newHost(DRAWER);
        donor.drawer().setItem(40, new ItemStack(Items.COAL, 1));
        donor.attachments().install(AttachmentSide.NORTH, filter("minecraft:gold_ingot"));
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.remove("catalog_drawer");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(8, be.drawer().getItem(40).getCount());
        assertEquals(Items.LAPIS_LAZULI, be.drawer().getItem(40).getItem());
        assertTrue(attachment(be, AttachmentSide.NORTH).isPresent());
    }

    @Test
    void canInstallAttachmentRejectsDrawerCurrentFrontOnlyAndFollowsRotation() {
        MachineBlockEntity be = newHost(DRAWER);
        assertTrue(be.getBlockState().getBlock() instanceof CatalogDrawerBlock);
        assertEquals(Direction.UP, be.facing(), "source default front");
        BlockState state = be.getBlockState();
        for (Direction facing : Direction.values()) {
            be.setBlockState(state.setValue(CatalogDrawerBlock.FACING, facing));
            assertEquals(facing, be.facing());
            AttachmentSide front = AttachmentDirections.attachmentSide(facing);
            for (AttachmentSide side : AttachmentSide.values()) {
                assertEquals(side != front, be.canInstallAttachment(side), facing + "/" + side);
            }
        }
    }

    @Test
    void canInstallAttachmentAllowsAllLockerSides() {
        MachineBlockEntity be = newHost(LOCKER);
        for (AttachmentSide side : AttachmentSide.values()) {
            assertTrue(be.canInstallAttachment(side), "locker should accept " + side);
        }
    }

    @Test
    void retainedOldFrontCoverRoundtripsDespiteCurrentInstallVeto() {
        MachineBlockEntity be = newHost(DRAWER);
        Direction facing = be.facing();
        AttachmentSide front = AttachmentDirections.attachmentSide(facing);

        // Seed data directly through the runtime to bypass the install veto.
        be.attachments().install(front, filter("minecraft:gold_ingot"));
        Optional<SideAttachment> seeded = attachment(be, front);
        assertTrue(seeded.isPresent());

        CompoundTag saved = new CompoundTag();
        be.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost(DRAWER);
        restored.loadAdditional(saved, REGISTRIES);

        Optional<SideAttachment> after = attachment(restored, front);
        assertTrue(after.isPresent());
        assertEquals(seeded, after);
        assertFalse(restored.canInstallAttachment(front));
    }

    @Test
    void noLevelStaleHandlersRejectInsertExtractAndLeakNoContents() {
        MachineBlockEntity drawerHost = newHost(DRAWER);
        drawerHost.drawer().setItem(0, new ItemStack(Items.EMERALD, 4));
        var drawerHandler = drawerHost.itemHandler(Direction.NORTH);
        assertEquals(144, drawerHandler.getSlots());

        assertTrue(drawerHandler.getStackInSlot(0).isEmpty());
        var drawerInsert = drawerHandler.insertItem(0, new ItemStack(Items.DIAMOND, 1), false);
        assertEquals(1, drawerInsert.getCount());
        assertTrue(drawerHandler.extractItem(0, 1, false).isEmpty());
        assertTrue(drawerHandler.getStackInSlot(0).isEmpty());
        assertEquals(4, drawerHost.drawer().getItem(0).getCount());

        MachineBlockEntity lockerHost = newHost(LOCKER);
        lockerHost.locker().setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        var lockerHandler = lockerHost.itemHandler(Direction.NORTH);
        assertEquals(4, lockerHandler.getSlots());

        assertTrue(lockerHandler.getStackInSlot(0).isEmpty());
        var lockerInsert = lockerHandler.insertItem(0, new ItemStack(Items.DIAMOND, 1), false);
        assertEquals(1, lockerInsert.getCount());
        assertTrue(lockerHandler.extractItem(0, 1, false).isEmpty());
        assertEquals(2, lockerHost.locker().getItem(0).getCount());
    }

    @Test void sixtyOrdinaryLockersHaveSixFacingSourceDefaultAndOnlyOldOneKeepsComparator() {
        for (var variant : org.gt6modern.core.machine.MaterialChestLockerVariant.all()) {
            if (!variant.locker()) continue;
            var block = blockFor(variant.entry().id().toString());
            assertTrue(block instanceof CatalogLockerBlock);
            assertEquals(Direction.UP, block.defaultBlockState().getValue(CatalogLockerBlock.FACING));
            for (Direction facing : Direction.values()) {
                var state = block.defaultBlockState().setValue(CatalogLockerBlock.FACING, facing);
                var host = (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, state);
                assertEquals(facing, host.facing());
                assertFalse(host.lockerRunning());
                host.locker().setItem(0, new ItemStack(Items.IRON_BOOTS));
                assertTrue(host.lockerRunningPossible()); assertTrue(host.lockerRunningActively());
                assertTrue(host.lockerRunningPassively()); assertTrue(host.lockerRunningSuccessfully());
                assertEquals(variant.entry().legacyId() == 7300, state.hasAnalogOutputSignal());
                assertFalse(host.supportsMachineControl());
                for (AttachmentSide side : AttachmentSide.values()) assertTrue(host.canInstallAttachment(side));
            }
        }
    }

    @Test void fourDetectorsKeepRawStateInvertOnceAndDoNotEnableOtherCatalogCovers() {
        var component = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var sides = new AttachmentSide[] {AttachmentSide.NORTH, AttachmentSide.SOUTH, AttachmentSide.WEST, AttachmentSide.EAST};
        var names = new String[] {"possible", "passively", "actively", "successfully"};
        for (int i = 0; i < names.length; i++) component.install(sides[i], Gt6Attachments.REGISTRY.require(
            org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_detector_running_" + names[i])).defaultAttachment());
        for (boolean occupied : new boolean[] {false, true, false}) {
            component.refreshLockerRunningDetectors(occupied);
            for (AttachmentSide side : sides) {
                var attachment = component.attachment(side).orElseThrow();
                var behavior = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(attachment.id());
                assertEquals(occupied ? 15 : 0, behavior.progressScaleWeakSignal(attachment));
                assertEquals(0, behavior.progressScaleStrongSignal(attachment));
                assertTrue(component.configureLockerRunningDetector(side, "cutter"));
                assertTrue(component.configureLockerRunningDetector(side, "screwdriver"));
                attachment = component.attachment(side).orElseThrow();
                assertEquals(occupied ? 0 : 15, behavior.progressScaleWeakSignal(attachment));
                assertEquals(occupied ? 0 : 15, behavior.progressScaleStrongSignal(attachment));
                component.refreshLockerRunningDetectors(occupied);
                assertEquals(occupied ? 0 : 15, behavior.progressScaleWeakSignal(component.attachment(side).orElseThrow()));
                assertTrue(component.configureLockerRunningDetector(side, "magnifyingglass"));
                component.configureLockerRunningDetector(side, "cutter");
                component.configureLockerRunningDetector(side, "screwdriver");
            }
        }
    }

    @Test void restoredDetectorFacesExistBeforeLevelAndRejectedSnapshotsDoNotHalfCommit() throws Exception {
        var mask = MachineBlockEntity.class.getDeclaredField("lockerRunningDetectorFaces");
        mask.setAccessible(true);
        for (String name : new String[]{"possible", "passively", "actively", "successfully"}) {
            for (AttachmentSide side : AttachmentSide.values()) {
                var source = newHost(LOCKER);
                source.locker().setItem(0, new ItemStack(Items.DIAMOND_BOOTS));
                source.attachments().install(side, Gt6Attachments.REGISTRY.require(
                    org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_detector_running_" + name)).defaultAttachment());
                source.attachments().refreshLockerRunningDetectors(true);
                source.attachments().configureLockerRunningDetector(side, "cutter");
                var saved = source.saveWithoutMetadata(REGISTRIES);
                var loaded = newHost(LOCKER); loaded.loadAdditional(saved, REGISTRIES);
                assertEquals(1 << side.ordinal(), mask.getInt(loaded));
                var baseline = loaded.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine").copy();
                for (int mode = 0; mode < 10; mode++) {
                    var bad = saved.copy(); var machine = bad.getCompound("gt6modern_machine");
                    switch (mode) {
                        case 0 -> machine.putString("covers", "bad cover");
                        case 1 -> machine.getCompound("covers").putInt("schema_version", 99);
                        case 2 -> machine.putString("catalog_locker", "bad inventory");
                        case 3 -> machine.getCompound("catalog_locker").putInt("schema_version", 99);
                        case 4 -> bad.putString("gt6modern_machine", "opaque owner");
                        case 5 -> machine.putInt("schema_version", 99);
                        case 6 -> machine.remove("machine_id");
                        case 7 -> machine.putInt("machine_id", 7300183);
                        case 8 -> machine.putString("machine_id", DRAWER);
                        case 9 -> machine.remove("schema_version");
                        default -> throw new AssertionError(mode);
                    }
                    var cachedInventory = loaded.locker().save(REGISTRIES);
                    loaded.loadAdditional(bad, REGISTRIES);
                    assertEquals(bad.get("gt6modern_machine"), loaded.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"),
                        "rejected owner must retain the complete incoming raw snapshot");
                    assertTrue(loaded.hasUnreadableB04StorageSnapshot());
                    assertEquals(0, mask.getInt(loaded), "cached detector faces must be inactive under an opaque owner");
                    for (AttachmentSide face : AttachmentSide.values()) assertTrue(loaded.attachments().attachment(face).isEmpty());
                    assertEquals(cachedInventory, loaded.locker().save(REGISTRIES), "rejected inventory must not half-commit");
                    var fresh = newHost(LOCKER);
                    fresh.loadAdditional(loaded.saveWithoutMetadata(REGISTRIES), REGISTRIES);
                    assertTrue(fresh.hasUnreadableB04StorageSnapshot());
                    assertEquals(bad.get("gt6modern_machine"), fresh.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
                    assertEquals(0, mask.getInt(fresh));
                    fresh.loadAdditional(saved, REGISTRIES);
                    assertFalse(fresh.hasUnreadableB04StorageSnapshot());
                    assertEquals(baseline, fresh.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
                    assertEquals(1 << side.ordinal(), mask.getInt(fresh));
                    loaded.loadAdditional(saved, REGISTRIES);
                    assertFalse(loaded.hasUnreadableB04StorageSnapshot());
                    assertEquals(baseline, loaded.saveWithoutMetadata(REGISTRIES).get("gt6modern_machine"));
                    assertEquals(1 << side.ordinal(), mask.getInt(loaded), "supported recovery must restore the original detector face");
                }
                var coverless = saved.copy(); coverless.getCompound("gt6modern_machine").remove("covers");
                loaded.loadAdditional(coverless, REGISTRIES);
                assertEquals(0, mask.getInt(loaded));
                assertTrue(loaded.attachments().attachment(side).isEmpty());
                assertTrue(loaded.locker().getItem(0).is(Items.DIAMOND_BOOTS));
            }
        }
    }

}
