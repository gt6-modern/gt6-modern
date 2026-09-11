// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineEnergySides;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-178 regression: catalog rows that declare an {@code energyAcceptedSides}
 * mask expose {@code nativeEnergyHandler} only on the masked sides (rotated by
 * the machine facing, verbatim legacy {@code FACING_ROTATIONS}); rows without a
 * mask keep the six-sided placeholder; the context-free probe (null side) is
 * unaffected.
 */
class MachineEnergyFacingTest {
    private static BlockState facing(BlockState state, net.minecraft.core.Direction direction) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }

    private static MachineBlockEntity entity(MachineCatalogEntry entry, net.minecraft.core.Direction facing) {
        return new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            facing(Blocks.FURNACE.defaultBlockState(), facing),
            entry
        );
    }

    private static MachineCatalogEntry basicProcessingRow(int legacyId) {
        return MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
    }

    @Test
    void catalogRowWithDownMaskExposesOnlyTheBottomSideWhenFacingNorth() {
        // Legacy 20001: SBIT_D — with facing north the bottom is always bottom.
        MachineBlockEntity entity = entity(basicProcessingRow(20001),
            net.minecraft.core.Direction.NORTH);
        assertNotNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.DOWN));
        assertNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.UP));
        assertNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.NORTH));
        assertNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.SOUTH));
        assertNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.WEST));
        assertNull(entity.nativeEnergyHandler(net.minecraft.core.Direction.EAST));
    }

    @Test
    void backMaskRotatesWithTheMachineFacing() {
        // A SBIT_B row (legacy 20021, KU back input) exposes the
        // side opposite the facing: north-facing → south is the back.
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        assertEquals(32, MachineEnergySides.parseLegacyMask(entry.energyAcceptedSides()) & 32,
            "expected a SBIT_B row for this regression");
        MachineBlockEntity northFacing = entity(entry, net.minecraft.core.Direction.NORTH);
        assertNotNull(northFacing.nativeEnergyHandler(net.minecraft.core.Direction.SOUTH));
        assertNull(northFacing.nativeEnergyHandler(net.minecraft.core.Direction.NORTH));

        // Same block facing south: the back moves to north.
        MachineBlockEntity southFacing = entity(entry, net.minecraft.core.Direction.SOUTH);
        assertNotNull(southFacing.nativeEnergyHandler(net.minecraft.core.Direction.NORTH));
        assertNull(southFacing.nativeEnergyHandler(net.minecraft.core.Direction.SOUTH));
    }

    @Test
    void contextFreeProbeIgnoresTheFacingMask() {
        // The persisted-state and coverage suites query without a side context.
        MachineBlockEntity entity = entity(basicProcessingRow(20001),
            net.minecraft.core.Direction.NORTH);
        assertNotNull(entity.nativeEnergyHandler(null));
    }

    @Test
    void rowsWithoutAMaskKeepTheSixSidedPlaceholder() {
        // Burning-box shells declare no energyAcceptedSides: all six sides stay
        // exposed (unchanged placeholder semantics). Solar rows are excluded —
        // they never expose a receive handler at all.
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
            .ofFamily(org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR).stream()
            .filter(candidate -> !MachineBlockEntity.isElectricSolarPanel(candidate))
            .findFirst()
            .orElseThrow();
        MachineBlockEntity entity = entity(entry, net.minecraft.core.Direction.NORTH);
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            assertNotNull(entity.nativeEnergyHandler(side),
                entry.id() + " lost its six-sided placeholder on " + side);
        }
    }

    @Test
    void maskParsingCoversEveryCatalogToken() {
        assertEquals(-1, MachineEnergySides.parseLegacyMask(null));
        assertEquals(-1, MachineEnergySides.parseLegacyMask("  "));
        assertEquals(1, MachineEnergySides.parseLegacyMask("SBIT_D"));
        assertEquals(2, MachineEnergySides.parseLegacyMask("SBIT_U"));
        assertEquals(4, MachineEnergySides.parseLegacyMask("SBIT_L"));
        assertEquals(16, MachineEnergySides.parseLegacyMask("SBIT_R"));
        assertEquals(32, MachineEnergySides.parseLegacyMask("SBIT_B"));
        assertEquals(20, MachineEnergySides.parseLegacyMask("SBIT_L|SBIT_R"));
        assertEquals(63, MachineEnergySides.parseLegacyMask("63"));
        assertTrue(MachineEnergySides.sideAllowed(63, 0, 0));
        assertTrue(MachineEnergySides.sideAllowed(63, 5, 5));
    }
}
