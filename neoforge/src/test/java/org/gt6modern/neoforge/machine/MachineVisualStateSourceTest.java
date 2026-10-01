// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S2 acceptance (item 5): the shared {@code MachineVisualState} is wired to the solar and
 * energy runtimes, so their {@code active} (overlay_active) variants are reachable.
 *
 * <p>Both assertions observe the <em>computed</em> state through the public {@code visualState()}
 * accessor instead of merely checking that the setter exists.</p>
 */
class MachineVisualStateSourceTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(11, 64, -2);

    private static MachineBlockEntity generator() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BURNING_BOX_GENERATOR).stream()
            .filter(candidate -> !MachineBlockEntity.isElectricSolarPanel(candidate))
            .findFirst()
            .orElseThrow();
        return new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
    }

    private static MachineBlockEntity solarPanel() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BURNING_BOX_GENERATOR).stream()
            .filter(MachineBlockEntity::isElectricSolarPanel)
            .findFirst()
            .orElseThrow(() -> new AssertionError("catalog has no electric solar panel"));
        return new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
    }

    @Test
    void generatorReportsActiveFromItsRestoredRuntimeState() {
        // A heat generator never accepts an external packet, so its stored amount is driven through
        // the real persisted energy payload (same format the machine itself writes) and reloaded.
        MachineBlockEntity donor = generator();
        CompoundTag tag = new CompoundTag();
        donor.saveAdditional(tag, REGISTRIES);
        assertEquals(MachineVisualState.IDLE, donor.visualState(),
            "a generator with no stored energy is idle");

        tag.getCompound("gt6modern_machine").getCompound("energy").putLong("stored_units", 16);
        MachineBlockEntity active = generator();
        active.loadAdditional(tag, REGISTRIES);
        CompoundTag resaved = new CompoundTag();
        active.saveAdditional(resaved, REGISTRIES);
        assertTrue(resaved.getCompound("gt6modern_machine").getCompound("energy")
                .getLong("stored_units") > 0,
            "the reloaded generator must really hold the stored units");
        assertEquals(MachineVisualState.ACTIVE, active.visualState(),
            "a generator holding stored energy must report the active variant");
    }

    @Test
    void solarPanelReportsActiveFromItsRestoredRuntimeState() {
        // The panel's activity is set by a server tick that needs a Level, so drive it through the
        // real persisted payload instead: save a panel, flip the recorded active flag, and reload.
        MachineBlockEntity donor = solarPanel();
        CompoundTag tag = new CompoundTag();
        donor.saveAdditional(tag, REGISTRIES);
        CompoundTag solarTag = tag.getCompound("gt6modern_machine").getCompound("solar");
        assertEquals(MachineVisualState.IDLE, donor.visualState(),
            "an unticked solar panel is idle");

        solarTag.putBoolean("active", true);
        MachineBlockEntity active = solarPanel();
        active.loadAdditional(tag, REGISTRIES);
        assertEquals(MachineVisualState.ACTIVE, active.visualState(),
            "a solar panel whose runtime reports active must report the active variant");

        solarTag.putBoolean("active", false);
        MachineBlockEntity idle = solarPanel();
        idle.loadAdditional(tag, REGISTRIES);
        assertEquals(MachineVisualState.IDLE, idle.visualState(),
            "a solar panel whose runtime reports inactive must stay idle");
    }
}
