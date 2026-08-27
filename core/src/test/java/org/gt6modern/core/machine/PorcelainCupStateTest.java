// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class PorcelainCupStateTest {
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");

    @Test
    void preservesExactLegacyDefinitionAndProofBoundary() {
        PorcelainCupDefinition cup = PorcelainCupDefinition.PORCELAIN_CUP;
        assertEquals(32739, cup.legacyId());
        assertEquals(250, cup.capacityMb());
        assertEquals(1_800, cup.maximumTemperatureKelvin());
        assertTrue(cup.liquidProof());
        assertFalse(cup.gasProof());
        assertFalse(cup.acidProof());
        assertFalse(cup.plasmaProof());
        assertTrue(cup.magicProof());
        assertTrue(cup.allowsTapFillFromTop(true));
        assertFalse(cup.allowsTapFillFromTop(false));
        assertTrue(cup.canFillWithRain());
        assertTrue(cup.canDrinkFromSide(false));

        assertTrue(cup.allows(properties(FluidPhase.LIQUID, false, false, false, false, 1_800)));
        assertTrue(cup.allows(properties(FluidPhase.LIQUID, false, false, false, true, 300)));
        assertFalse(cup.allows(properties(FluidPhase.GAS, false, false, false, false, 300)));
        assertFalse(cup.allows(properties(FluidPhase.PLASMA, false, false, false, false, 300)));
        assertFalse(cup.allows(properties(FluidPhase.LIQUID, true, false, false, false, 300)));
        assertFalse(cup.allows(properties(FluidPhase.LIQUID, false, true, false, false, 300)));
        assertFalse(cup.allows(properties(FluidPhase.LIQUID, false, false, false, false, 1_801)));
    }

    @Test
    void simulationExecuteMixingOverflowAndDrinkAreConservative() {
        PorcelainCupState cup = new PorcelainCupState();
        assertEquals(250, cup.insert(new FluidVolume(WATER, 400), true));
        assertEquals(0, cup.amountMb());
        assertEquals(250, cup.insert(new FluidVolume(WATER, 400), false));
        assertEquals(250, cup.amountMb());
        assertEquals(0, cup.insert(new FluidVolume(LAVA, 1), true));
        assertEquals(0, cup.insert(new FluidVolume(WATER, 1), false));
        assertFalse(cup.drink(WATER, false, false));
        assertTrue(cup.drink(WATER, true, true));
        assertEquals(250, cup.amountMb());
        assertTrue(cup.drink(WATER, true, false));
        assertEquals(0, cup.amountMb());
        assertEquals(16, cup.maxStackSize(16));
        cup.insert(new FluidVolume(WATER, 1), false);
        assertEquals(1, cup.maxStackSize(16));
    }

    @Test
    void malformedAndFutureSnapshotsDoNotMutateLiveContents() {
        PorcelainCupState cup = new PorcelainCupState();
        cup.insert(new FluidVolume(WATER, 250), false);
        assertThrows(IllegalArgumentException.class, () -> cup.restore(
            new PorcelainCupSnapshot(2, java.util.Optional.empty())
        ));
        assertThrows(IllegalArgumentException.class, () -> cup.restore(
            new PorcelainCupSnapshot(1, java.util.Optional.of(new FluidVolume(LAVA, 251)))
        ));
        assertEquals(new FluidVolume(WATER, 250), cup.contents().orElseThrow());
    }

    @Test
    void blockToItemStateMoveCannotDuplicateOrOverwriteExistingItemFluid() {
        PorcelainCupState block = new PorcelainCupState();
        PorcelainCupState item = new PorcelainCupState();
        block.insert(new FluidVolume(WATER, 250), false);
        PorcelainCupStateTransfer.move(block, item);
        assertTrue(block.contents().isEmpty());
        assertEquals(new FluidVolume(WATER, 250), item.contents().orElseThrow());

        block.insert(new FluidVolume(WATER, 100), false);
        assertThrows(IllegalStateException.class, () -> PorcelainCupStateTransfer.move(block, item));
        assertEquals(new FluidVolume(WATER, 100), block.contents().orElseThrow());
        assertEquals(new FluidVolume(WATER, 250), item.contents().orElseThrow());
    }

    private static PorcelainCupDefinition.FluidProperties properties(
        FluidPhase phase, boolean power, boolean acid, boolean plasma, boolean magic, long temperature
    ) {
        return new PorcelainCupDefinition.FluidProperties(phase, power, acid, plasma, magic, temperature);
    }
}
