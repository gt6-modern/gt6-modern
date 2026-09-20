// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.rule.OtherFusionRuleDefinitions;
import org.junit.jupiter.api.Test;

class OtherFusionConsumptionTest {
    @Test
    void allEighteenDefinitionsRetainSignedEnergySelectorAndStartupEnergy() {
        var definitions = OtherFusionRuleDefinitions.all();
        assertEquals(18, definitions.size());
        assertEquals(16, definitions.stream().filter(value -> value.legacyEuPerTick() == -8192).count());
        assertEquals(2, definitions.stream().filter(value -> value.legacyEuPerTick() == 0).count());
        assertEquals(5, definitions.stream().filter(value -> value.selector() == 1).count());
        assertEquals(13, definitions.stream().filter(value -> value.selector() == 2).count());
        assertTrue(definitions.stream().allMatch(value -> !value.optimize()
            && value.specialValue() > 0 && value.flags().equals(RecipeFlags.LEGACY_DEFAULTS)));
        var first = definitions.getFirst();
        assertEquals(949, first.sourceLine());
        assertEquals(730, first.durationTicks());
        assertEquals(730L * 8192 * 16, first.specialValue());
    }

    @Test
    void materialUnitScalingAndMultiFluidSlotsStayExact() {
        var first = definition(949);
        assertEquals(2 * materialUnit("MT.D", FluidPhase.GAS), first.fluidInputs().getFirst().amountMb());
        assertEquals(List.of(materialUnit("MT.He_3", FluidPhase.GAS) / 2,
                materialUnit("MT.T", FluidPhase.GAS) / 2),
            first.fluidOutputs().stream().map(value -> value.amountMb()).toList());

        var fourOutput = definition(962);
        assertEquals(2, fourOutput.fluidInputs().size());
        assertEquals(4, fourOutput.fluidOutputs().size());

        var finalRow = definition(966);
        assertEquals(2, finalRow.fluidInputs().size());
        assertEquals(4, finalRow.fluidOutputs().size());
        assertEquals(1, finalRow.itemOutputs().size());
        assertEquals(94_956L * 8192 * 16, finalRow.specialValue());
    }

    private static OtherFusionRuleDefinitions.Definition definition(int line) {
        return OtherFusionRuleDefinitions.all().stream().filter(value -> value.sourceLine() == line)
            .findFirst().orElseThrow();
    }

    private static long materialUnit(String symbol, FluidPhase phase) {
        var material = MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
        return CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(value -> value.materialId().equals(material.toString()) && value.phase() == phase)
            .findFirst().orElseThrow().amountPerMaterialUnitMb();
    }
}
