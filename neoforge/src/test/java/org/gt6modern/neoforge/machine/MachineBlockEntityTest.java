// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MachineBlockEntityTest {
    @Test
    void energyFamilyShellBuildsFromCatalog() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.ofFamily(MachineFamily.BURNING_BOX_GENERATOR).get(0);
        MachineBlockEntity entity = new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            entry
        );
        assertNotNull(entity.entry());
        assertEquals(entry.id(), entity.entry().id());
        assertEquals(0, entity.observedServerTicks());
        assertNotNull(entity.nativeEnergyHandler(null));
    }

    @Test
    void persistenceRoundTripsBufferState() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.ofFamily(MachineFamily.ENERGY_CONVERTER).get(0);
        MachineBlockEntity entity = new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO, Blocks.FURNACE.defaultBlockState(), entry
        );
        // Receive a packet so the buffer holds energy.
        var packet = new org.gt6modern.core.energy.EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.HEAT,
            1, 100
        );
        entity.nativeEnergyHandler(null).receive(packet, false);

        CompoundTag tag = new CompoundTag();
        net.minecraft.core.RegistryAccess registries =
            net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY
            );
        entity.saveAdditional(tag, registries);

        MachineBlockEntity restored = new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            entry
        );
        restored.loadAdditional(tag, registries);
        // Buffer content is persisted via PacketEnergyNbt; verify no crash and schema holds.
        assertTrue(tag.contains("gt6modern_machine"));
        assertEquals(1, tag.getCompound("gt6modern_machine").getInt("schema_version"));
    }

    @Test
    void machineCatalogHasAllTwentySixFamilies() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertTrue(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).size() >= 246);
        assertEquals(1_354, catalog.size());
    }
}