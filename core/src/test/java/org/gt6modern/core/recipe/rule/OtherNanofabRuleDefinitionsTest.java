// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link OtherNanofabRuleDefinitions} (zero test references): the Other
 * L818-894 Nanofab family, a fixed 60-row table. */
class OtherNanofabRuleDefinitionsTest {
    private static List<UniversalProcessingRecipe> all() {
        return OtherNanofabRuleDefinitions.all();
    }

    private static UniversalProcessingRecipe at(String lineSuffix) {
        return all().stream()
                .filter(recipe -> recipe.id().value().path().endsWith(lineSuffix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing nanofab row " + lineSuffix));
    }

    @Test
    void tableHasSixtyRows() {
        assertEquals(60, all().size());
    }

    @Test
    void everyRowIsASingleInputSingleOutputNanofabRecipe() {
        for (UniversalProcessingRecipe recipe : all()) {
            assertEquals(StarterRecipeMaps.NANOFAB, recipe.recipeMapId());
            assertTrue(recipe.id().value().path().startsWith("f04/other/nanofab/source_"),
                    recipe.id().value().path());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(List.of(10000), recipe.outputChances());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.selector() >= 0 && recipe.selector() <= 17,
                    "unexpected selector " + recipe.selector());
        }
    }

    @Test
    void firstAndLastRowsKeepTheirSelectorAndDuration() {
        UniversalProcessingRecipe first = at("source_0818");
        assertEquals(0, first.selector());
        assertEquals(64L, first.durationTicks());

        UniversalProcessingRecipe last = at("source_0894");
        assertEquals(17, last.selector());
        assertEquals(3072L, last.durationTicks());
        assertEquals(1L, last.itemOutputs().get(0).itemCount());
    }

    @Test
    void ruleIdsAreUniqueAndTheListIsImmutable() {
        Set<String> ids = new HashSet<>();
        for (UniversalProcessingRecipe recipe : all()) {
            assertTrue(ids.add(recipe.id().value().path()),
                    "duplicate recipe id: " + recipe.id().value().path());
        }
        assertFalse(ids.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }

    /** path|selector|ticks|input item|input count|output item|output count, one row per legacy
     * Handlers line 818-894; the selectors and tick values are the legacy per-recipe tiers. */
    private static final List<String> EXPECTED = List.of(
        "0818|0|64|gt6modern:form_dust_div72|18|gt6modern:form_foil|1",
        "0819|0|256|gt6modern:form_dust_tiny|9|gt6modern:form_foil|4",
        "0820|0|64|gt6modern:form_dust_small|1|gt6modern:form_foil|1",
        "0821|0|256|gt6modern:form_dust|1|gt6modern:form_foil|4",
        "0823|1|256|gt6modern:form_dust_tiny|9|gt6modern:form_plate|1",
        "0824|1|256|gt6modern:form_dust_small|4|gt6modern:form_plate|1",
        "0825|1|256|gt6modern:form_dust|1|gt6modern:form_plate|1",
        "0827|2|256|gt6modern:form_dust_tiny|9|gt6modern:form_plate_curved|1",
        "0828|2|256|gt6modern:form_dust_small|4|gt6modern:form_plate_curved|1",
        "0829|2|256|gt6modern:form_dust|1|gt6modern:form_plate_curved|1",
        "0831|3|128|gt6modern:form_dust_div72|36|gt6modern:form_casing_small|1",
        "0832|3|256|gt6modern:form_dust_tiny|9|gt6modern:form_casing_small|2",
        "0833|3|128|gt6modern:form_dust_small|2|gt6modern:form_casing_small|1",
        "0834|3|256|gt6modern:form_dust|1|gt6modern:form_casing_small|2",
        "0836|4|32|gt6modern:form_dust_div72|9|gt6modern:form_wire_fine|1",
        "0837|4|256|gt6modern:form_dust_tiny|9|gt6modern:form_wire_fine|8",
        "0838|4|64|gt6modern:form_dust_small|1|gt6modern:form_wire_fine|2",
        "0839|4|256|gt6modern:form_dust|1|gt6modern:form_wire_fine|8",
        "0841|5|128|gt6modern:form_dust_div72|36|gt6modern:transport/electric_wire/29800|1",
        "0842|5|256|gt6modern:form_dust_tiny|9|gt6modern:transport/electric_wire/29800|2",
        "0843|5|128|gt6modern:form_dust_small|2|gt6modern:transport/electric_wire/29800|1",
        "0844|5|256|gt6modern:form_dust|1|gt6modern:transport/electric_wire/29800|2",
        "0846|6|32|gt6modern:form_dust_div72|9|gt6modern:form_bolt|1",
        "0847|6|256|gt6modern:form_dust_tiny|9|gt6modern:form_bolt|8",
        "0848|6|64|gt6modern:form_dust_small|1|gt6modern:form_bolt|2",
        "0849|6|256|gt6modern:form_dust|1|gt6modern:form_bolt|8",
        "0851|7|128|gt6modern:form_dust_div72|36|gt6modern:form_stick|1",
        "0852|7|256|gt6modern:form_dust_tiny|9|gt6modern:form_stick|2",
        "0853|7|128|gt6modern:form_dust_small|2|gt6modern:form_stick|1",
        "0854|7|256|gt6modern:form_dust|1|gt6modern:form_stick|2",
        "0856|8|256|gt6modern:form_dust_tiny|9|gt6modern:form_stick_long|1",
        "0857|8|256|gt6modern:form_dust_small|4|gt6modern:form_stick_long|1",
        "0858|8|256|gt6modern:form_dust|1|gt6modern:form_stick_long|1",
        "0860|9|64|gt6modern:form_dust_div72|18|gt6modern:form_ring|1",
        "0861|9|256|gt6modern:form_dust_tiny|9|gt6modern:form_ring|4",
        "0862|9|64|gt6modern:form_dust_small|1|gt6modern:form_ring|1",
        "0863|9|256|gt6modern:form_dust|1|gt6modern:form_ring|4",
        "0865|10|256|gt6modern:form_dust_tiny|9|gt6modern:form_gear_gt_small|1",
        "0866|10|256|gt6modern:form_dust_small|4|gt6modern:form_gear_gt_small|1",
        "0867|10|256|gt6modern:form_dust|1|gt6modern:form_gear_gt_small|1",
        "0869|11|1024|gt6modern:form_dust_tiny|36|gt6modern:form_gear_gt|1",
        "0870|11|1024|gt6modern:form_dust_small|16|gt6modern:form_gear_gt|1",
        "0871|11|1024|gt6modern:form_dust|4|gt6modern:form_gear_gt|1",
        "0873|12|1088|gt6modern:form_dust_small|17|gt6modern:form_rotor|1",
        "0874|12|4352|gt6modern:form_dust|17|gt6modern:form_rotor|4",
        "0876|13|128|gt6modern:form_dust_div72|36|gt6modern:transport/fluid_pipe/26500|1",
        "0877|13|256|gt6modern:form_dust_tiny|9|gt6modern:transport/fluid_pipe/26500|2",
        "0878|13|128|gt6modern:form_dust_small|2|gt6modern:transport/fluid_pipe/26500|1",
        "0879|13|256|gt6modern:form_dust|1|gt6modern:transport/fluid_pipe/26500|2",
        "0881|14|256|gt6modern:form_dust_tiny|9|gt6modern:transport/fluid_pipe/26501|1",
        "0882|14|256|gt6modern:form_dust_small|4|gt6modern:transport/fluid_pipe/26501|1",
        "0883|14|256|gt6modern:form_dust|1|gt6modern:transport/fluid_pipe/26501|1",
        "0885|15|768|gt6modern:form_dust_tiny|27|gt6modern:transport/fluid_pipe/26502|1",
        "0886|15|768|gt6modern:form_dust_small|12|gt6modern:transport/fluid_pipe/26502|1",
        "0887|15|768|gt6modern:form_dust|3|gt6modern:transport/fluid_pipe/26502|1",
        "0889|16|1536|gt6modern:form_dust_tiny|54|gt6modern:transport/fluid_pipe/26503|1",
        "0890|16|1536|gt6modern:form_dust_small|24|gt6modern:transport/fluid_pipe/26503|1",
        "0891|16|1536|gt6modern:form_dust|6|gt6modern:transport/fluid_pipe/26503|1",
        "0893|17|3072|gt6modern:form_dust_small|48|gt6modern:transport/fluid_pipe/26504|1",
        "0894|17|3072|gt6modern:form_dust|12|gt6modern:transport/fluid_pipe/26504|1"
        );

    @Test
    void everyRowPinsItsTierDurationAndExactItemPair() {
        var byPath = new java.util.TreeMap<String, UniversalProcessingRecipe>();
        for (UniversalProcessingRecipe recipe : all()) {
            byPath.put(recipe.id().value().path().replace("f04/other/nanofab/source_", ""), recipe);
        }
        assertEquals(EXPECTED.size(), byPath.size(), "golden table and catalog differ in size");
        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            UniversalProcessingRecipe recipe = byPath.get(cells[0]);
            String where = "line " + cells[0];
            assertTrue(recipe != null, "missing nanofab row " + where);
            assertEquals(Integer.parseInt(cells[1]), recipe.selector(), "tier at " + where);
            assertEquals(Long.parseLong(cells[2]), recipe.durationTicks(), "duration at " + where);
            assertTrue(recipe.itemInputs().get(0).selector() instanceof RecipeItemSelector.Item,
                "input selector at " + where);
            var inputSelector = (RecipeItemSelector.Item) recipe.itemInputs().get(0).selector();
            assertEquals(NamespacedId.parse(cells[3]), inputSelector.itemId(), "input item at " + where);
            assertEquals(Long.parseLong(cells[4]), recipe.itemInputs().get(0).itemCount(),
                "input count at " + where);
            assertEquals(NamespacedId.parse(cells[5]), recipe.itemOutputs().get(0).itemId(),
                "output item at " + where);
            assertEquals(Long.parseLong(cells[6]), recipe.itemOutputs().get(0).itemCount(),
                "output count at " + where);
        }
    }

    @Test
    void everyInputIsCarbonAndEveryRecipeIsNanofabAtSixteenPerTick() {
        NamespacedId carbon = NamespacedId.parse("gt6modern:material_id");
        for (UniversalProcessingRecipe recipe : all()) {
            String where = recipe.id().value().path();
            assertEquals(StarterRecipeMaps.NANOFAB, recipe.recipeMapId(), where);
            var inputSelector = (RecipeItemSelector.Item) recipe.itemInputs().get(0).selector();
            assertEquals(Map.of(carbon, "\"gt6modern:carbon\""), inputSelector.components(),
                "input material at " + where);
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType(), where);
            assertEquals(16L, recipe.energy().unitsPerTick(), where);
            assertEquals(List.of(10000), recipe.outputChances(), where);
        }
    }
}
