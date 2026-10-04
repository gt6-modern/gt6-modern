// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * B00: persistence round-trip regression for the three restored GT6 energy
 * endpoint families. Each test drives real registered catalog blocks through
 * the real {@link BlockEntity#loadStatic} factory, exercising the dedicated
 * schema-v1 payload, the dedicated v0 (version-marker-stripped) path, and the
 * old generic {@code gt6modern_machine} family-id migration path.
 */
class EnergyEndpointPersistenceTest {
    private static final String OLD_ROOT = "gt6modern_machine";
    private static final String DEDICATED_BOX = "gt6modern_battery_box";
    private static final String DEDICATED_CONVERTER = "gt6modern_energy_converter";
    private static final String DEDICATED_PASSIVE = "gt6modern_passive_battery";
    private static final String BOX_REGISTRY_ID = "gt6modern:battery_box";
    private static final String CONVERTER_REGISTRY_ID = "gt6modern:energy_converter";
    private static final String PASSIVE_REGISTRY_ID = "gt6modern:passive_battery";

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static MachineCatalogEntry entry(int legacyId) {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        assertTrue(!matches.isEmpty(), "catalog entry for legacy id " + legacyId);
        return matches.get(0);
    }

    private static Block registeredBlock(int legacyId) {
        MachineCatalogEntry e = entry(legacyId);
        ResourceLocation id = ResourceLocation.parse(e.id().toString());
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertNotNull(block, "registered block for " + legacyId);
        return block;
    }

    private static BlockEntity newRaw(int legacyId, BlockPos pos) {
        Block block = registeredBlock(legacyId);
        BlockState state = block.defaultBlockState();
        BlockEntity be = ((EntityBlock) block).newBlockEntity(pos, state);
        assertNotNull(be, "newBlockEntity for " + legacyId);
        return be;
    }

    private static BlockEntity load(int legacyId, CompoundTag tag) {
        Block block = registeredBlock(legacyId);
        BlockState state = block.defaultBlockState();
        BlockEntity be = BlockEntity.loadStatic(BlockPos.ZERO, state, tag, registries());
        assertNotNull(be, "loadStatic for " + legacyId);
        return be;
    }

    private static void assertDedicatedType(BlockEntityType<?> expected, BlockEntity be) {
        assertSame(expected, be.getType(), "dedicated BlockEntityType");
    }

    private static long endpointCharge(BlockEntity be) {
        if (be instanceof BatteryBoxBlockEntity box) {
            return box.energyStored();
        }
        if (be instanceof EnergyConverterBlockEntity converter) {
            return converter.storageEnergy();
        }
        if (be instanceof PassiveBatteryBlockEntity passive) {
            return passive.energyStored();
        }
        throw new AssertionError("unexpected endpoint BE " + be.getClass());
    }

    private static long endpointCapacity(BlockEntity be) {
        if (be instanceof BatteryBoxBlockEntity box) {
            return box.bufferMax();
        }
        if (be instanceof EnergyConverterBlockEntity converter) {
            return converter.storageCapacity();
        }
        if (be instanceof PassiveBatteryBlockEntity passive) {
            return passive.capacity();
        }
        throw new AssertionError("unexpected endpoint BE " + be.getClass());
    }

    private static BlockEntityType<?> endpointType(int legacyId) {
        if (legacyId == 10040) {
            return Gt6BlockEntities.ENERGY_CONVERTER.get();
        }
        if (legacyId >= 14000) {
            return Gt6BlockEntities.PASSIVE_BATTERY.get();
        }
        return Gt6BlockEntities.BATTERY_BOX.get();
    }

    private static String endpointRegistryId(int legacyId) {
        if (legacyId == 10040) {
            return CONVERTER_REGISTRY_ID;
        }
        if (legacyId >= 14000) {
            return PASSIVE_REGISTRY_ID;
        }
        return BOX_REGISTRY_ID;
    }

    private static EnergyTypeId endpointEnergyType(int legacyId) {
        if (legacyId == 10040 || legacyId == 10080 || legacyId == 10090
            || legacyId == 14000 || legacyId == 14701) {
            return StarterEnergyTypes.ELECTRICITY;
        }
        if (legacyId == 10130 || legacyId == 14500) {
            return StarterEnergyTypes.LIGHT;
        }
        throw new AssertionError("unknown endpoint " + legacyId);
    }

    private static String dedicatedRoot(int legacyId) {
        if (legacyId == 10040) {
            return DEDICATED_CONVERTER;
        }
        if (legacyId >= 14000) {
            return DEDICATED_PASSIVE;
        }
        return DEDICATED_BOX;
    }

    private static String chargeField(int legacyId) {
        return legacyId == 10040 ? "storage" : "energy";
    }

    private static void putOuterMetadata(CompoundTag tag, String id) {
        tag.putString("id", id);
        tag.putInt("x", 0);
        tag.putInt("y", 0);
        tag.putInt("z", 0);
    }

    private static CompoundTag currentDedicatedTag(int legacyId, long charge) {
        BlockEntity be = newRaw(legacyId, BlockPos.ZERO);
        CompoundTag tag = be.saveWithFullMetadata(registries());
        CompoundTag root = tag.getCompound(dedicatedRoot(legacyId));
        root.putLong(chargeField(legacyId), charge);
        return tag;
    }

    private static void stripVersionMarkers(CompoundTag dedicated) {
        dedicated.remove("schema_version");
        dedicated.remove("machine_id");
    }

    private static CompoundTag oldGenericTag(int legacyId, int schema, long charge, EnergyTypeId type) {
        MachineCatalogEntry e = entry(legacyId);
        CompoundTag root = new CompoundTag();
        root.putInt("schema_version", schema);
        root.putString("machine_id", e.id().toString());
        root.put("energy", PacketEnergyNbt.write(new PacketEnergySnapshot(
            PacketEnergySnapshot.CURRENT_SCHEMA_VERSION, type, charge, charge == 0 ? 0 : 1)));
        CompoundTag tag = new CompoundTag();
        tag.put(OLD_ROOT, root);
        putOuterMetadata(tag, "gt6modern:machine_" + e.family().name().toLowerCase(Locale.ROOT));
        return tag;
    }

    private static ItemStack chargedStack(String name, long stored, long capacity) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14001"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    // ------------------------------------------------------------------
    // Acceptance 1: current schema-v1 dedicated round-trip via real factory.
    // ------------------------------------------------------------------
    @Test
    void currentSchemaRoundTripThroughLoadStatic() {
        for (int legacyId : List.of(10080, 10090, 10040, 14000, 14701)) {
            for (long charge : List.of(0L, 7L)) {
                CompoundTag tag = currentDedicatedTag(legacyId, charge);
                BlockEntity loaded = load(legacyId, tag);
                assertDedicatedType(endpointType(legacyId), loaded);
                assertEquals(charge, endpointCharge(loaded),
                    "stored charge for " + legacyId + " charge=" + charge);

                CompoundTag resaved = loaded.saveWithFullMetadata(registries());
                assertEquals(endpointRegistryId(legacyId), resaved.getString("id"),
                    "resaved outer id for " + legacyId);
                assertTrue(resaved.contains(dedicatedRoot(legacyId), Tag.TAG_COMPOUND),
                    "resaved dedicated root for " + legacyId);
                CompoundTag root = resaved.getCompound(dedicatedRoot(legacyId));
                assertEquals(1, root.getInt("schema_version"),
                    "resaved schema_version for " + legacyId);
                assertEquals(entry(legacyId).id().toString(), root.getString("machine_id"),
                    "resaved machine_id for " + legacyId);

                BlockEntity reloaded = load(legacyId, resaved);
                assertDedicatedType(endpointType(legacyId), reloaded);
                assertEquals(charge, endpointCharge(reloaded),
                    "second load charge for " + legacyId);
            }
        }
    }

    // ------------------------------------------------------------------
    // Acceptance 1b: dedicated v0 round-trip via real factory.
    // ------------------------------------------------------------------
    @Test
    void v0DedicatedRoundTripThroughLoadStatic() {
        for (int legacyId : List.of(10080, 10090, 10040, 14000, 14701)) {
            for (long charge : List.of(0L, 7L)) {
                CompoundTag tag = currentDedicatedTag(legacyId, charge);
                stripVersionMarkers(tag.getCompound(dedicatedRoot(legacyId)));
                BlockEntity loaded = load(legacyId, tag);
                assertDedicatedType(endpointType(legacyId), loaded);
                assertEquals(charge, endpointCharge(loaded),
                    "v0 stored charge for " + legacyId + " charge=" + charge);

                CompoundTag resaved = loaded.saveWithFullMetadata(registries());
                assertEquals(endpointRegistryId(legacyId), resaved.getString("id"),
                    "v0 resaved outer id for " + legacyId);
                CompoundTag root = resaved.getCompound(dedicatedRoot(legacyId));
                assertEquals(1, root.getInt("schema_version"),
                    "v0 resave schema_version for " + legacyId);
                assertEquals(entry(legacyId).id().toString(), root.getString("machine_id"),
                    "v0 resave machine_id for " + legacyId);
                assertEquals(charge, endpointCharge(load(legacyId, resaved)),
                    "v0 second load charge for " + legacyId);
            }
        }
    }

    // ------------------------------------------------------------------
    // Acceptance 1c: box slot contents + charge components + custom name.
    // ------------------------------------------------------------------
    @Test
    void boxInventoryAndComponentsSurviveRoundTrip() {
        for (int legacyId : List.of(10080, 10090)) {
            for (boolean v0 : List.of(false, true)) {
                BlockEntity be = newRaw(legacyId, BlockPos.ZERO);
                BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) be;
                var handler = box.itemHandler(null);
                int slots = legacyId == 10080 ? 4 : 16;
                assertEquals(slots, handler.getSlots(), "slot count for " + legacyId);

                List<ItemStack> expected = new ArrayList<>();
                for (int slot = 0; slot < slots; slot++) {
                    long stored = slot + 1;
                    ItemStack stack = chargedStack(
                        "keep-" + legacyId + "-" + slot, stored, 64000L);
                    expected.add(stack.copy());
                    ItemStack remainder = handler.insertItem(slot, stack, false);
                    assertTrue(remainder.isEmpty(),
                        "slot " + slot + " accepted for " + legacyId);
                }

                CompoundTag tag = box.saveWithFullMetadata(registries());
                CompoundTag root = tag.getCompound(DEDICATED_BOX);
                root.putLong("energy", 7L);
                if (v0) {
                    stripVersionMarkers(root);
                }

                BlockEntity loaded = load(legacyId, tag);
                assertDedicatedType(Gt6BlockEntities.BATTERY_BOX.get(), loaded);
                BatteryBoxBlockEntity reloadedBox = (BatteryBoxBlockEntity) loaded;
                var reloadedHandler = reloadedBox.itemHandler(null);
                assertStacksMatch(expected, reloadedHandler);

                CompoundTag resaved = reloadedBox.saveWithFullMetadata(registries());
                BlockEntity second = load(legacyId, resaved);
                assertDedicatedType(Gt6BlockEntities.BATTERY_BOX.get(), second);
                BatteryBoxBlockEntity secondBox = (BatteryBoxBlockEntity) second;
                var secondHandler = secondBox.itemHandler(null);
                assertStacksMatch(expected, secondHandler);
                assertEquals(7L, secondBox.energyStored(), "second charge for " + legacyId);
            }
        }
    }

    private static void assertStacksMatch(List<ItemStack> expected,
                                          net.neoforged.neoforge.items.IItemHandler handler) {
        for (int slot = 0; slot < expected.size(); slot++) {
            ItemStack want = expected.get(slot);
            ItemStack got = handler.getStackInSlot(slot);
            assertEquals(1, got.getCount(), "count slot " + slot);
            assertTrue(ItemStack.isSameItemSameComponents(want, got),
                "item+components slot " + slot);
            BatteryItemEnergy wantEnergy = want.get(Gt6DataComponents.BATTERY_ENERGY.get());
            BatteryItemEnergy gotEnergy = got.get(Gt6DataComponents.BATTERY_ENERGY.get());
            assertNotNull(gotEnergy, "energy component slot " + slot);
            assertEquals(wantEnergy.stored(), gotEnergy.stored(), "stored slot " + slot);
            assertEquals(wantEnergy.capacity(), gotEnergy.capacity(), "capacity slot " + slot);
            assertEquals(want.get(DataComponents.CUSTOM_NAME).getString(),
                got.get(DataComponents.CUSTOM_NAME).getString(), "name slot " + slot);
        }
    }

    // ------------------------------------------------------------------
    // Acceptance 2: old generic family-id migration.
    // ------------------------------------------------------------------
    @Test
    void oldGenericFamilyIdMigratesToDedicatedEndpoint() {
        for (int legacyId : List.of(10080, 10090, 10040, 14000, 14701, 10130, 14500)) {
            EnergyTypeId type = endpointEnergyType(legacyId);
            for (int schema : List.of(1, 2)) {
                for (long charge : List.of(0L, 7L)) {
                    CompoundTag tag = oldGenericTag(legacyId, schema, charge, type);
                    BlockEntity loaded = load(legacyId, tag);
                    assertDedicatedType(endpointType(legacyId), loaded);
                    assertEquals(charge, endpointCharge(loaded),
                        "migrated charge for " + legacyId + " schema=" + schema + " charge=" + charge);

                    CompoundTag resaved = loaded.saveWithFullMetadata(registries());
                    assertEquals(endpointRegistryId(legacyId), resaved.getString("id"),
                        "migrated outer id for " + legacyId);
                    assertTrue(resaved.contains(dedicatedRoot(legacyId), Tag.TAG_COMPOUND),
                        "migrated dedicated root for " + legacyId);
                    CompoundTag root = resaved.getCompound(dedicatedRoot(legacyId));
                    assertEquals(1, root.getInt("schema_version"),
                        "migrated schema_version for " + legacyId);
                    assertEquals(entry(legacyId).id().toString(), root.getString("machine_id"),
                        "migrated resave machine_id for " + legacyId);

                    BlockEntity second = load(legacyId, resaved);
                    assertDedicatedType(endpointType(legacyId), second);
                    assertEquals(charge, endpointCharge(second),
                        "migrated second load charge for " + legacyId);
                }
            }
        }
    }

    @Test
    void oldGenericOverCapacityClampsToCatalogCapacity() {
        for (int legacyId : List.of(10080, 10040, 14701)) {
            EnergyTypeId type = endpointEnergyType(legacyId);
            long capacity = endpointCapacity(newRaw(legacyId, BlockPos.ZERO));
            assertTrue(capacity > 0, "positive capacity fixture for " + legacyId);
            long over = capacity + 1000L;
            CompoundTag tag = oldGenericTag(legacyId, 1, over, type);
            BlockEntity loaded = load(legacyId, tag);
            assertEquals(capacity, endpointCharge(loaded),
                "over-capacity clamp for " + legacyId);
            assertTrue(endpointCharge(loaded) <= capacity, "no mint for " + legacyId);
        }
    }

    // ------------------------------------------------------------------
    // Acceptance 3: invalid dedicated payloads reject across all kinds.
    // ------------------------------------------------------------------
    @Test
    void invalidDedicatedPayloadsReject() {
        for (int legacyId : List.of(10080, 10040, 14701)) {
            long capacity = endpointCapacity(newRaw(legacyId, BlockPos.ZERO));
            String field = chargeField(legacyId);

            List<CompoundTag> invalids = List.of(
                dedicatedWith(legacyId, root ->
                    root.putInt("schema_version", 99)),
                dedicatedWith(legacyId, root ->
                    root.putByte("schema_version", (byte) 1)),
                dedicatedWith(legacyId, root ->
                    root.putString("schema_version", "1")),
                dedicatedWith(legacyId, root ->
                    root.putString("machine_id", "gt6modern:other")),
                dedicatedWith(legacyId, root ->
                    root.putInt("machine_id", 1)),
                dedicatedWith(legacyId, root ->
                    root.putInt(field, 1)),
                dedicatedWith(legacyId, root ->
                    root.putLong(field, -5L)),
                dedicatedWithRootType(legacyId, "not a compound"),
                dedicatedWithEmptyRoot(legacyId));

            for (CompoundTag tag : invalids) {
                BlockEntity loaded = load(legacyId, tag);
                assertDedicatedType(endpointType(legacyId), loaded);
                assertEquals(0L, endpointCharge(loaded),
                    "invalid dedicated must reject for " + legacyId);
                assertTrue(endpointCharge(loaded) < capacity,
                    "reject must not restore full charge for " + legacyId);
            }
        }
    }

    private interface RootMutation {
        void apply(CompoundTag root);
    }

    private static CompoundTag dedicatedWith(int legacyId, RootMutation mutation) {
        CompoundTag tag = currentDedicatedTag(legacyId, 7L);
        mutation.apply(tag.getCompound(dedicatedRoot(legacyId)));
        return tag;
    }

    private static CompoundTag dedicatedWithRootType(int legacyId, String rawValue) {
        CompoundTag tag = currentDedicatedTag(legacyId, 7L);
        tag.putString(dedicatedRoot(legacyId), rawValue);
        return tag;
    }

    private static CompoundTag dedicatedWithEmptyRoot(int legacyId) {
        CompoundTag tag = currentDedicatedTag(legacyId, 7L);
        tag.put(dedicatedRoot(legacyId), new CompoundTag());
        return tag;
    }

    // ------------------------------------------------------------------
    // Acceptance 4: missing dedicated payload leaves a fresh cell empty.
    // ------------------------------------------------------------------
    @Test
    void missingPayloadLeavesFreshPassiveEmpty() {
        int legacyId = 14701;
        BlockEntity fresh = newRaw(legacyId, BlockPos.ZERO);
        long capacity = endpointCapacity(fresh);
        assertTrue(capacity > 0, "positive capacity fixture");
        assertEquals(capacity, endpointCharge(fresh),
            "fresh constructed charge is full");

        CompoundTag tag = currentDedicatedTag(legacyId, 7L);
        tag.remove(dedicatedRoot(legacyId));
        BlockEntity loaded = load(legacyId, tag);
        assertDedicatedType(Gt6BlockEntities.PASSIVE_BATTERY.get(), loaded);
        assertEquals(0L, endpointCharge(loaded), "metadata-only load is empty");
    }

    // ------------------------------------------------------------------
    // Acceptance 5: dedicated (incl 0) precedes valid old generic; malformed
    // dedicated must not fall back.
    // ------------------------------------------------------------------
    @Test
    void dedicatedPayloadPrecedesOldGeneric() {
        for (int legacyId : List.of(10080, 10040, 14701)) {
            EnergyTypeId type = endpointEnergyType(legacyId);
            for (long dedicatedCharge : List.of(0L, 3L)) {
                CompoundTag tag = oldGenericTag(legacyId, 1, 7L, type);
                tag.put(dedicatedRoot(legacyId), currentDedicatedRoot(legacyId, dedicatedCharge));
                assertEquals(dedicatedCharge, endpointCharge(load(legacyId, tag)),
                    "dedicated " + dedicatedCharge + " over old 7 for " + legacyId);
            }

            CompoundTag malformed = oldGenericTag(legacyId, 1, 7L, type);
            malformed.put(dedicatedRoot(legacyId), new CompoundTag());
            assertEquals(0L, endpointCharge(load(legacyId, malformed)),
                "malformed dedicated must not fall back for " + legacyId);
        }
    }

    private static CompoundTag currentDedicatedRoot(int legacyId, long charge) {
        CompoundTag tag = currentDedicatedTag(legacyId, charge);
        return tag.getCompound(dedicatedRoot(legacyId));
    }

    // ------------------------------------------------------------------
    // Acceptance 6: generic invalid payloads yield zero across all kinds
    // and across both energy families.
    // ------------------------------------------------------------------
    @Test
    void invalidOldGenericPayloadsReject() {
        for (int legacyId : List.of(10080, 10040, 14701, 10130, 14500)) {
            EnergyTypeId type = endpointEnergyType(legacyId);

            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putInt("schema_version", 99)))),
                "schema99 for " + legacyId);
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putByte("schema_version", (byte) 1)))),
                "byte schema for " + legacyId);
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putString("schema_version", "1")))),
                "string schema for " + legacyId);
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putString("machine_id", "gt6modern:other")))),
                "foreign id for " + legacyId);
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putInt("machine_id", 1)))),
                "int machine id for " + legacyId);

            CompoundTag wrongRoot = oldGenericTag(legacyId, 1, 7L, type);
            wrongRoot.putString(OLD_ROOT, "nope");
            assertEquals(0L, endpointCharge(load(legacyId, wrongRoot)),
                "wrong root type for " + legacyId);

            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.remove("energy")))),
                "missing energy for " + legacyId);
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(
                legacyId, root -> root.putString("energy", "nope")))),
                "wrong energy type for " + legacyId);

            // energy family mismatch (LU<->EU) must refuse.
            EnergyTypeId foreign = type == StarterEnergyTypes.ELECTRICITY
                ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY;
            assertEquals(0L, endpointCharge(load(legacyId, oldGenericTag(legacyId, 1, 7L, foreign))),
                "family mismatch for " + legacyId);

            assertEquals(0L, endpointCharge(load(legacyId, oldGenericRaw(legacyId, root -> {
                CompoundTag packet = new CompoundTag();
                packet.putInt("schema_version", 99);
                packet.putString("energy_type", type.toString());
                packet.putLong("stored_units", 7L);
                packet.putInt("last_sign", 1);
                root.put("energy", packet);
            }))), "nested schema99 for " + legacyId);
        }
    }

    private static CompoundTag oldGenericRaw(int legacyId, RootMutation mutation) {
        CompoundTag tag = oldGenericTag(legacyId, 1, 7L, endpointEnergyType(legacyId));
        mutation.apply(tag.getCompound(OLD_ROOT));
        return tag;
    }

    // ------------------------------------------------------------------
    // Acceptance 7: converter dedicated parser rejects invalid mode and
    // negative counters without mutating any converter state.
    // ------------------------------------------------------------------
    private static final int CONVERTER_LEGACY_ID = 10040;

    private static CompoundTag converterDedicatedRoot(boolean v0) {
        BlockEntity be = newRaw(CONVERTER_LEGACY_ID, BlockPos.ZERO);
        CompoundTag root = be.saveWithFullMetadata(registries()).getCompound(DEDICATED_CONVERTER);
        assertNotNull(root, "converter dedicated root on save");
        if (v0) {
            stripVersionMarkers(root);
        }
        return root;
    }

    private static CompoundTag converterTag(CompoundTag dedicated) {
        CompoundTag tag = new CompoundTag();
        tag.put(DEDICATED_CONVERTER, dedicated);
        putOuterMetadata(tag, CONVERTER_REGISTRY_ID);
        return tag;
    }

    private static EnergyConverterBlockEntity newConverter() {
        BlockEntity be = newRaw(CONVERTER_LEGACY_ID, BlockPos.ZERO);
        assertTrue(be instanceof EnergyConverterBlockEntity,
            "expected EnergyConverterBlockEntity but was " + be.getClass());
        return (EnergyConverterBlockEntity) be;
    }

    private static CompoundTag converterSavedRoot(EnergyConverterBlockEntity converter) {
        CompoundTag root = converter.saveWithFullMetadata(registries()).getCompound(DEDICATED_CONVERTER);
        assertNotNull(root, "converter dedicated root on resave");
        return root;
    }

    private static void assertConverterSavedState(EnergyConverterBlockEntity converter, long storage,
                                                  int mode, boolean stopped, int overloadStrikes,
                                                  long totalEmitted) {
        CompoundTag root = converterSavedRoot(converter);
        assertEquals(storage, root.getLong("storage"), "saved storage");
        assertEquals(mode, root.getInt("mode"), "saved mode");
        assertEquals(stopped, root.getBoolean("stopped"), "saved stopped");
        assertEquals(overloadStrikes, root.getInt("overload_strikes"), "saved overload_strikes");
        assertEquals(totalEmitted, root.getLong("total_emitted"), "saved total_emitted");
        assertEquals(storage, converter.storageEnergy(), "converter storageEnergy");
        assertEquals(totalEmitted, converter.totalEmittedUnits(), "converter totalEmittedUnits");
    }

    @Test
    void converterRejectsInvalidModeAndCountersKeepingState() {
        for (boolean v0 : List.of(false, true)) {
            EnergyConverterBlockEntity converter = newConverter();

            CompoundTag seed = converterTag(converterDedicatedRoot(v0));
            CompoundTag seedRoot = seed.getCompound(DEDICATED_CONVERTER);
            seedRoot.putLong("storage", 5L);
            seedRoot.putInt("mode", 3);
            seedRoot.putBoolean("stopped", true);
            seedRoot.putInt("overload_strikes", 2);
            seedRoot.putLong("total_emitted", 9L);
            converter.loadAdditional(seed, registries());
            assertConverterSavedState(converter, 5L, 3, true, 2, 9L);
            CompoundTag populated = converterSavedRoot(converter).copy();

            List<RootMutation> invalidMutations = List.of(
                root -> {
                    root.putLong("storage", 1L);
                    root.putInt("mode", -1);
                    root.putBoolean("stopped", false);
                    root.putInt("overload_strikes", 6);
                    root.putLong("total_emitted", 7L);
                },
                root -> {
                    root.putLong("storage", 2L);
                    root.putInt("mode", 16);
                    root.putBoolean("stopped", false);
                    root.putInt("overload_strikes", 7);
                    root.putLong("total_emitted", 8L);
                },
                root -> {
                    root.putLong("storage", 3L);
                    root.putInt("mode", 4);
                    root.putBoolean("stopped", false);
                    root.putInt("overload_strikes", -1);
                    root.putLong("total_emitted", 11L);
                },
                root -> {
                    root.putLong("storage", 4L);
                    root.putInt("mode", 5);
                    root.putBoolean("stopped", false);
                    root.putInt("overload_strikes", 12);
                    root.putLong("total_emitted", -1L);
                });

            for (RootMutation mutation : invalidMutations) {
                CompoundTag bad = converterTag(converterDedicatedRoot(v0));
                mutation.apply(bad.getCompound(DEDICATED_CONVERTER));
                converter.loadAdditional(bad, registries());
                assertConverterSavedState(converter, 5L, 3, true, 2, 9L);
                CompoundTag after = converterSavedRoot(converter).copy();
                assertEquals(populated, after,
                    "invalid payload must not change dedicated save output (v0=" + v0 + ")");
            }
        }
    }

    @Test
    void converterAcceptsValidBoundaryModeAndCounters() {
        for (boolean v0 : List.of(false, true)) {
            for (int mode : List.of(0, 15)) {
                for (long totalEmitted : List.of(0L, Long.MAX_VALUE)) {
                    int overloadStrikes = totalEmitted == 0L ? 0 : Integer.MAX_VALUE;
                    CompoundTag tag = converterTag(converterDedicatedRoot(v0));
                    CompoundTag validRoot = tag.getCompound(DEDICATED_CONVERTER);
                    validRoot.putLong("storage", 4L);
                    validRoot.putInt("mode", mode);
                    validRoot.putBoolean("stopped", false);
                    validRoot.putInt("overload_strikes", overloadStrikes);
                    validRoot.putLong("total_emitted", totalEmitted);

                    EnergyConverterBlockEntity converter = newConverter();
                    converter.loadAdditional(tag, registries());
                    assertConverterSavedState(converter, 4L, mode, false, overloadStrikes, totalEmitted);

                    EnergyConverterBlockEntity reloaded = newConverter();
                    reloaded.loadAdditional(converter.saveWithFullMetadata(registries()), registries());
                    assertConverterSavedState(reloaded, 4L, mode, false, overloadStrikes, totalEmitted);
                }
            }
        }
    }
}
