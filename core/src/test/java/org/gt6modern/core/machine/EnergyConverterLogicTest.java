// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.EnergyConverterLogic.ConversionResult;
import org.junit.jupiter.api.Test;

/**
 * P12-E06 S2 locks: the legacy energy converter family-conversion semantics —
 * ratio conversion, mode capping, output-minimum gate, overload/limit paths,
 * multiplier scaling and waste drain.
 */
class EnergyConverterLogicTest {
    @Test
    void ratioConversionUsesFloorDivision() {
        // EU (rec 32) → KU (rec 16): storage 96 EU = 96 * 16 / 32 = 48 KU.
        EnergyConverterLogic euToKu = new EnergyConverterLogic(32, 16, 1, 512, 1, false, false);
        ConversionResult result = euToKu.convert(96, 0, 1);
        assertEquals(48, result.outputUnits());
        assertEquals(96, result.storageEnergy());
        assertTrue(result.canEmit());
        assertFalse(result.overloaded());
    }

    @Test
    void outputBelowTheMinimumCannotEmit() {
        EnergyConverterLogic kuToEu = new EnergyConverterLogic(16, 32, 32, 512, 1, false, false);
        // 16 KU → 32 EU = outMin 32: exactly at the minimum, can emit.
        ConversionResult atMin = kuToEu.convert(16, 0, 1);
        assertEquals(32, atMin.outputUnits());
        assertTrue(atMin.canEmit());
        // 8 KU → 16 EU < outMin 32: cannot emit, outputUnits is zeroed.
        ConversionResult underMin = kuToEu.convert(8, 0, 1);
        assertEquals(0, underMin.outputUnits());
        assertFalse(underMin.canEmit());
        assertEquals(8, underMin.storageEnergy());
    }

    @Test
    void modeCapsThePerTickOutput() {
        // EU → HU with mode 8: cap = units(512, 16, 16-8) = 512 * 8 / 16 = 256.
        EnergyConverterLogic converter = new EnergyConverterLogic(32, 16, 1, 512, 1, false, false);
        ConversionResult capped = converter.convert(4096, 8, 1);
        assertEquals(256, capped.outputUnits());
        ConversionResult uncapped = converter.convert(4096, 0, 1);
        assertEquals(2048, uncapped.outputUnits());
    }

    @Test
    void limitConsumptionClampsExcessInsteadOfOverloading() {
        EnergyConverterLogic limiting = new EnergyConverterLogic(32, 16, 1, 512, 1, true, false);
        ConversionResult result = limiting.convert(4096, 0, 1);
        assertEquals(512, result.outputUnits());
        assertEquals(4096, result.storageEnergy());
        assertTrue(result.canEmit());
        assertFalse(result.overloaded());
    }

    @Test
    void nonLimitingExcessOverloadsOnChunkLoad() {
        EnergyConverterLogic dumping = new EnergyConverterLogic(32, 16, 1, 512, 1, false, false);
        ConversionResult overload = dumping.convert(4096, 0, 5);
        assertTrue(overload.overloaded());
        // Legacy: the converter does NOT zero storage on overload; the caller
        // (TileEntityBase10EnergyConverter.doConversion) does.
        assertEquals(4096, overload.storageEnergy());
        // Before timer 2 the explosion prevention zeroes the storage.
        ConversionResult prevention = dumping.convert(4096, 0, 1);
        assertFalse(prevention.overloaded());
        assertEquals(0, prevention.storageEnergy());
    }

    @Test
    void multiplierScalesTheEmittedUnits() {
        EnergyConverterLogic x4 = new EnergyConverterLogic(32, 16, 1, 512, 4, false, false);
        ConversionResult result = x4.convert(96, 0, 1);
        assertEquals(48, result.outputUnits());
    }

    @Test
    void storageDeductionUsesTheInverseRatioTimesMultiplier() {
        // KU→EU x1: 32 EU emitted deducts units(1*32, 32*1, 16) = 32*16/32 = 16 KU.
        EnergyConverterLogic x1 = new EnergyConverterLogic(16, 32, 1, 512, 1, false, false);
        assertEquals(16, x1.storageDeduction(1, 32));
        // With multiplier 4: units(1 * 32, 32*4, 16) = 32*16/128 = 4 KU.
        EnergyConverterLogic x4 = new EnergyConverterLogic(16, 32, 1, 512, 4, false, false);
        assertEquals(4, x4.storageDeduction(1, 32));
    }

    @Test
    void wasteEnergyModeDrainsTheInputMaximumPerPass() {
        // inRec=16, outRec=32, max=4096: waste drain per pass =
        // units(inMax = 32, 16, 16-mode 0) = 32*16/16 = 32.
        EnergyConverterLogic waster = new EnergyConverterLogic(16, 32, 1, 4096, 1, false, true);
        ConversionResult pass1 = waster.convert(2000, 0, 1);
        assertEquals(2000 - 32, pass1.storageEnergy());
        ConversionResult pass2 = waster.convert(pass1.storageEnergy(), 0, 1);
        assertEquals(2000 - 64, pass2.storageEnergy());
    }

    @Test
    void belowOutputMinimumStillAppliesTheWasteDrain() {
        EnergyConverterLogic waster = new EnergyConverterLogic(32, 16, 1, 512, 1, false, true);
        ConversionResult result = waster.convert(0, 0, 1);
        // Storage starts at 0, waste drain leaves 0.
        assertEquals(0, result.storageEnergy());
        assertFalse(result.canEmit());
    }

    @Test
    void storageDeductionUsesCeilWhenNonIntegral() {
        // inRec=3, outRec=2, mult=1: deduction(1, 1) = ceil(1*1*2/3) = ceil(2/3) = 1.
        // Floor would give 0; ceil rounds up per the legacy T flag.
        EnergyConverterLogic nonIntegral = new EnergyConverterLogic(3, 2, 1, 512, 1, false, false);
        assertEquals(2, nonIntegral.storageDeduction(1, 1));
    }

    @Test
    void wasteDrainUsesCeilWhenNonIntegral() {
        // inRec=5, inMax=10, mode=8: waste = ceil(10*8/16) = ceil(5) = 5.
        // Use mode=4: ceil(10*12/16) = ceil(7.5) = 8. Floor would be 7.
        EnergyConverterLogic waster = new EnergyConverterLogic(5, 2, 1, 512, 1, false, true);
        ConversionResult result = waster.convert(100, 4, 1);
        assertEquals(100 - 8, result.storageEnergy());
    }
}
