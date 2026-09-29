// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.junit.jupiter.api.Test;

/**
 * Issue #317: PorcelainCupFluidPolicy fed one string (full id) into two name
 * lists with opposite dialects, so the bare-legacy-path lists
 * (POWER_CONDUCTING_NAMES, ACID_NAMES) could never match. The fix keeps the
 * dual basis — power/acid compare the bare path, vanilla liquids compare the
 * full id — because a single-basis rewrite (id.getPath() everywhere) would
 * reject water and lava. These assertions pin that contract down.
 */
class PorcelainCupFluidPolicyBasisTest {
    @Test
    @SuppressWarnings("unchecked")
    void powerListHoldsBareLegacyPathsAndVanillaListHoldsFullIds() throws Exception {
        Set<String> power = (Set<String>) privateSet("POWER_CONDUCTING_NAMES");
        assertTrue(power.contains("hotheavywater"),
            "power list must hold bare legacy paths, not full ids");
        assertFalse(power.contains("gt6modern:hotheavywater"),
            "a full id in the power list would be a dialect regression");

        Set<String> vanilla = (Set<String>) privateSet("VANILLA_LIQUIDS");
        assertTrue(vanilla.contains("minecraft:water"),
            "vanilla list must hold full ids — the policy compares the full id here");
        assertFalse(vanilla.contains("water"),
            "a bare path in the vanilla list would break the #317 fix");
    }

    @Test
    @SuppressWarnings("unchecked")
    void acidListHoldsBareLegacyNames() throws Exception {
        Field acidNames = LegacyTapFluidClassification.class.getDeclaredField("ACID_NAMES");
        acidNames.setAccessible(true);
        Set<String> acid = (Set<String>) acidNames.get(null);
        assertFalse(acid.isEmpty(), "acid list must stay populated");
        for (String name : acid) {
            assertFalse(name.contains(":"),
                () -> "acid list must hold bare legacy names, got full id " + name);
        }
    }

    @Test
    void vanillaBasisStillAdmitsWaterAndRejectsLavaTemperature() {
        // Regression guard for the #317 warning: merging both dialects into
        // id.getPath() would fail the full-id vanilla lookup here and reject
        // the two explicit vanilla inputs.
        assertTrue(PorcelainCupFluidPolicy.allows(new FluidStack(Fluids.WATER, 250)));
        assertFalse(PorcelainCupFluidPolicy.allows(new FluidStack(Fluids.LAVA, 250)),
            "lava is above the cup's temperature proof");
        assertFalse(PorcelainCupFluidPolicy.allows(null));
        assertFalse(PorcelainCupFluidPolicy.allows(FluidStack.EMPTY));
    }

    @Test
    void powerConductingLiquidIsRejectedThroughThePathBasis() {
        // hotheavywater is a LIQUID power conductor; the cup must reject it. The
        // catalog legacyNames fallback currently also matches, so this pins the
        // behavior while the path basis (fixed in #317) is what keeps it
        // correct if the generated fallback ever loses the name.
        FluidStack powerLiquid = new FluidStack(
            org.gt6modern.neoforge.fluid.Gt6Fluids.source(
                org.gt6modern.core.fluid.FluidId.parse("gt6modern:hotheavywater")).get(), 250);
        assertFalse(PorcelainCupFluidPolicy.allows(powerLiquid),
            "power-conducting LIQUID must stay rejected");
    }

    private static Set<String> privateSet(String name) throws Exception {
        Field field = PorcelainCupFluidPolicy.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Set<String>) field.get(null);
    }
}
