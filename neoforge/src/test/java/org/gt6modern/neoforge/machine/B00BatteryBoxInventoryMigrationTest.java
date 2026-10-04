// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * B00 defect 2 migration: a real registered passive battery stack carrying a
 * genuinely unversioned charge component survives ItemStack serialize/parse and
 * a battery-box save/load round trip with its charge, custom name and family
 * authority intact, then resaves under schema 1. The box payloads are read and
 * reloaded through factory metadata (id present) with the nested item charge
 * marker genuinely stripped, so an old component is proven loadable.
 */
class B00BatteryBoxInventoryMigrationTest {
    private static final int BOX_ID = 10080;
    private static final String DATA = "gt6modern_battery_box";
    private static final String CHARGE_KEY = "gt6modern:battery_energy";

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static BlockState boxState() {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(BOX_ID);
        assertFalse(matches.isEmpty(), "box catalog entry for legacy id " + BOX_ID);
        ResourceLocation id = ResourceLocation.parse(matches.get(0).id().toString());
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertNotNull(block, "registered box block");
        assertSame(Gt6BlockEntities.BATTERY_BOX.get(),
            ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState()).getType());
        return block.defaultBlockState();
    }

    private static ItemStack registeredCell() {
        return new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14001")).get());
    }

    /** Serializes a real stack, strips the schema marker from the nested charge, re-parses. */
    private static ItemStack unversionedSerializedStack() {
        ItemStack cell = registeredCell();
        cell.set(DataComponents.CUSTOM_NAME, Component.literal("legacy-cell"));
        cell.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(4_321, 32_000));

        RegistryAccess registries = registries();
        HolderLookup.Provider provider = registries;
        Tag encoded = cell.save(provider);
        CompoundTag tag = (CompoundTag) encoded;
        CompoundTag components = tag.getCompound("components");
        assertTrue(components.contains(CHARGE_KEY), "component key present before stripping");
        CompoundTag charge = components.getCompound(CHARGE_KEY);
        charge.remove("schema_version");
        assertFalse(charge.contains("schema_version"), "marker must be absent before decode");
        components.put(CHARGE_KEY, charge);
        tag.put("components", components);

        return ItemStack.parse(provider, tag).orElseThrow();
    }

    /**
     * Builds a full-metadata box payload with a real charged cell, then strips
     * the charge marker in the nested slot 0 component so the raw payload
     * carries a genuinely unversioned component. When {@code v0} the box-level
     * schema/machine_id keys are removed too.
     */
    private static CompoundTag rawOldBoxPayload(BlockState state, boolean v0) {
        BlockEntity be = ((EntityBlock) state.getBlock()).newBlockEntity(BlockPos.ZERO, state);
        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) be;
        ItemStack cell = registeredCell();
        cell.set(DataComponents.CUSTOM_NAME, Component.literal("legacy-cell"));
        cell.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(4_321, 32_000));
        assertTrue(box.itemHandler(null).insertItem(0, cell, false).isEmpty());

        CompoundTag outer = box.saveWithFullMetadata(registries());
        CompoundTag root = outer.getCompound(DATA);
        ListTag slots = root.getList("slots", Tag.TAG_COMPOUND);
        CompoundTag slot0 = slots.getCompound(0);
        CompoundTag components = slot0.getCompound("components");
        assertTrue(components.contains(CHARGE_KEY), "charge component present before stripping");
        CompoundTag charge = components.getCompound(CHARGE_KEY);
        charge.remove("schema_version");
        assertFalse(charge.contains("schema_version"), "charge marker must be absent before decode");
        components.put(CHARGE_KEY, charge);
        slot0.put("components", components);
        slots.set(0, slot0);
        root.put("slots", slots);
        if (v0) {
            root.remove("schema_version");
            root.remove("machine_id");
            assertFalse(root.contains("schema_version"), "box marker stripped for v0");
        }
        outer.put(DATA, root);
        return outer;
    }

    @Test
    void legacyUnversionedCellChargeSurvivesItemStackRoundTrip() {
        ItemStack restored = unversionedSerializedStack();
        BatteryItemEnergy charge = restored.get(Gt6DataComponents.BATTERY_ENERGY.get());
        assertNotNull(charge, "legacy unversioned charge must decode");
        assertEquals(4_321, charge.stored(), "legacy item charge must not silently reset");
        assertEquals(32_000, charge.capacity());
        assertEquals("legacy-cell", restored.get(DataComponents.CUSTOM_NAME).getString());
    }

    @Test
    void rawOldUnversionedComponentSurvivesBoxRoundTripAndResavesV1() {
        for (boolean v0 : new boolean[] {false, true}) {
            BlockState state = boxState();
            CompoundTag raw = rawOldBoxPayload(state, v0);

            BatteryBoxBlockEntity reloaded = (BatteryBoxBlockEntity) BlockEntity.loadStatic(
                BlockPos.ZERO, state, raw, registries());
            ItemStack restored = reloaded.itemHandler(null).getStackInSlot(0);
            BatteryItemEnergy charge = restored.get(Gt6DataComponents.BATTERY_ENERGY.get());
            assertNotNull(charge, "charge must survive box round trip v0=" + v0);
            assertEquals(4_321, charge.stored(), "legacy item charge must not silently reset v0=" + v0);
            assertEquals(32_000, charge.capacity());
            assertEquals("legacy-cell", restored.get(DataComponents.CUSTOM_NAME).getString());

            PortableBatteryItem battery = PortableBatteryItem.of(restored);
            assertNotNull(battery, "family authority must remain resolvable from the registered item");
            assertTrue(battery.acceptsFamily(StarterEnergyTypes.ELECTRICITY), "EU family must be accepted");
            assertFalse(battery.acceptsFamily(StarterEnergyTypes.LIGHT), "LU family must be rejected");

            CompoundTag resaved = (CompoundTag) restored.save(registries());
            CompoundTag resavedCharge = resaved.getCompound("components").getCompound(CHARGE_KEY);
            assertTrue(resavedCharge.contains("schema_version", Tag.TAG_INT), "resave must upgrade to schema 1");
            assertEquals(BatteryItemEnergy.SCHEMA_VERSION, resavedCharge.getInt("schema_version"));
            assertEquals(4_321L, resavedCharge.getLong("stored"));
        }
    }
}
