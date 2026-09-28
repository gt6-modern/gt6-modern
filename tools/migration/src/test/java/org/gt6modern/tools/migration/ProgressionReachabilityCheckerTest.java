// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * T127F batch F: locks the offline progression-chain reachability checker.
 *
 * <p>Synthetic small graphs verify the closure, dead-end, cycle and
 * blocking-reason semantics; the real-data tests pin the current migrated
 * set, including the reviewed F05 fluid, material and universal batches, and
 * the determinism of the tracked report.</p>
 */
class ProgressionReachabilityCheckerTest {

    // ------------------------------------------------------------------ //
    // Small-graph semantics                                              //
    // ------------------------------------------------------------------ //

    @Test
    void closurePropagatesThroughChainsAndReportsDeadEnds() {
        ProgressionReachabilityChecker.GraphRecipe crush = recipe("crusher/ore",
            List.of(item("item:copper/ore", 1)), List.of(),
            List.of(output("item:copper/crushed", 2, 10000)), List.of());
        ProgressionReachabilityChecker.GraphRecipe wash = recipe("bath/crushed",
            List.of(item("item:copper/crushed", 1)), List.of(),
            List.of(output("item:copper/purified", 1, 10000)), List.of());
        // purified is produced but consumed by nothing: a dead end.
        ProgressionReachabilityChecker.Analysis analysis =
            ProgressionReachabilityChecker.compute(
                List.of(crush, wash), Map.of("item:copper/ore", "worldgen"));

        assertTrue(verdict(analysis, "crusher/ore").reachable());
        assertTrue(verdict(analysis, "bath/crushed").reachable());
        assertTrue(analysis.nodeObtainable().containsKey("item:copper/purified"));
        assertEquals(List.of("item:copper/purified"), analysis.deadEnds());
        assertTrue(analysis.cycles().isEmpty());
    }

    @Test
    void missingInputsAreClassifiedAsNoProducerVersusUnreachableProducers() {
        ProgressionReachabilityChecker.GraphRecipe blockedProducer = recipe("smelter/dust",
            List.of(item("item:copper/dust", 1)), List.of(),
            List.of(output("item:copper/ingot", 1, 10000)), List.of());
        // Consumes an output of an unreachable recipe ...
        ProgressionReachabilityChecker.GraphRecipe consumer = recipe("presser/ingot",
            List.of(item("item:copper/ingot", 1)), List.of(),
            List.of(output("item:copper/plate", 1, 10000)), List.of());
        // ... and a fluid nothing produces at all.
        ProgressionReachabilityChecker.GraphRecipe quencher = recipe("bath/quench",
            List.of(item("item:copper/ingot", 1)),
            List.of(fluid("fluid:gt6modern:steam", 100)),
            List.of(output("item:copper/annealed_ingot", 1, 10000)), List.of());
        ProgressionReachabilityChecker.Analysis analysis =
            ProgressionReachabilityChecker.compute(
                List.of(blockedProducer, consumer, quencher), Map.of());

        assertFalse(verdict(analysis, "smelter/dust").reachable());
        assertFalse(verdict(analysis, "presser/ingot").reachable());
        assertFalse(verdict(analysis, "bath/quench").reachable());

        ProgressionReachabilityChecker.Blocking smelterBlock =
            verdict(analysis, "smelter/dust").blocking().get(0);
        assertEquals("item:copper/dust", smelterBlock.node());
        assertEquals("no-producer", smelterBlock.status());

        ProgressionReachabilityChecker.Blocking presserBlock =
            verdict(analysis, "presser/ingot").blocking().get(0);
        assertEquals("unreachable-producers", presserBlock.status());
        assertEquals(List.of("smelter/dust"), presserBlock.producerRecipes());

        // The quencher reports BOTH blockers in stable order.
        List<ProgressionReachabilityChecker.Blocking> quenchBlocks =
            verdict(analysis, "bath/quench").blocking();
        assertEquals(2, quenchBlocks.size());
        assertEquals("item:copper/ingot", quenchBlocks.get(0).node());
        assertEquals("unreachable-producers", quenchBlocks.get(0).status());
        assertEquals("fluid:gt6modern:steam", quenchBlocks.get(1).node());
        assertEquals("no-producer", quenchBlocks.get(1).status());
    }

    @Test
    void mutuallyDependentRecipesFormAnUnreachableCycle() {
        ProgressionReachabilityChecker.GraphRecipe a = recipe("mixer/a",
            List.of(item("item:x/a", 1)), List.of(),
            List.of(output("item:x/b", 1, 10000)), List.of());
        ProgressionReachabilityChecker.GraphRecipe b = recipe("mixer/b",
            List.of(item("item:x/b", 1)), List.of(),
            List.of(output("item:x/a", 1, 10000)), List.of());
        ProgressionReachabilityChecker.Analysis analysis =
            ProgressionReachabilityChecker.compute(List.of(a, b), Map.of());

        assertFalse(verdict(analysis, "mixer/a").reachable());
        assertFalse(verdict(analysis, "mixer/b").reachable());
        assertEquals(1, analysis.cycles().size());
        List<String> members = analysis.cycles().get(0).recipeIds();
        assertEquals(List.of("mixer/a", "mixer/b"), members);
        assertFalse(analysis.cycles().get(0).reachable());
        assertEquals("unreachable-producers", verdict(analysis, "mixer/a").blocking().get(0).status());
    }

    @Test
    void selfConsumingRecipeIsACycleAndChanceZeroOutputsNeverUnlock() {
        ProgressionReachabilityChecker.GraphRecipe selfFeeder = recipe("centrifuge/self",
            List.of(item("item:x/mid", 1)), List.of(),
            List.of(output("item:x/mid", 1, 10000), output("item:x/never", 1, 0)), List.of());
        ProgressionReachabilityChecker.GraphRecipe depending = recipe("mixer/never",
            List.of(item("item:x/never", 1)), List.of(),
            List.of(output("item:x/out", 1, 10000)), List.of());
        ProgressionReachabilityChecker.Analysis analysis =
            ProgressionReachabilityChecker.compute(List.of(selfFeeder, depending), Map.of());

        assertEquals(1, analysis.cycles().size());
        assertEquals(List.of("centrifuge/self"), analysis.cycles().get(0).recipeIds());
        // Chance-0 output cannot unlock anything, not even its own consumer.
        assertFalse(analysis.nodeObtainable().containsKey("item:x/never"));
        assertFalse(verdict(analysis, "mixer/never").reachable());
        assertEquals("no-producer", verdict(analysis, "mixer/never").blocking().get(0).status());
    }

    @Test
    void templateInputsAndPositiveChancesFollowTheDeclaredPolicy() {
        // count 0 = D082 template input: not required.
        ProgressionReachabilityChecker.GraphRecipe templated = recipe("autoclave/template",
            List.of(item("item:x/catalyst", 0), item("item:copper/ore", 1)), List.of(),
            List.of(output("item:x/product", 1, 5000)), List.of());
        ProgressionReachabilityChecker.Analysis analysis = ProgressionReachabilityChecker.compute(
            List.of(templated), Map.of("item:copper/ore", "worldgen"));
        assertTrue(verdict(analysis, "autoclave/template").reachable());
        // Positive chance contributes to the closure.
        assertTrue(analysis.nodeObtainable().containsKey("item:x/product"));
        // The template input is not a required node, so it is not a blocker.
        assertTrue(verdict(analysis, "autoclave/template").blocking().isEmpty());
    }

    // ------------------------------------------------------------------ //
    // Real-data locks                                                     //
    // ------------------------------------------------------------------ //

    @Test
    void currentMigratedSetHasExactShapeAndReachability() throws IOException {
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        ProgressionReachabilityChecker.RecipeSet set =
            ProgressionReachabilityChecker.load(repoRoot);
        assertEquals(1419, set.recipes().size());
        assertEquals(4, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-002-ore-processing")).count());
        assertEquals(23, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-003-chem-fluids")).count());
        assertEquals(12, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-004-autoclave-bauxite")).count());
        // T127G (D087): the fifteen CokeOven rows of batch-005.
        assertEquals(15, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-005-coke-oven")).count());
        assertEquals(1, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-007-food-fluids")).count());
        assertEquals(12, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals(
                "batch-018-food-crops-potions-materials")).count());
        assertEquals(123, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-018-food-fluids")).count());
        assertEquals(374, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("batch-018-potions-universal")).count());
        JsonObject universalBatch = JsonParser.parseString(Files.readString(repoRoot.resolve(
            "migration/reviewed/batch-018-potions-universal.json"), StandardCharsets.UTF_8
        )).getAsJsonObject();
        var universalRows = universalBatch.getAsJsonArray("universalRecipes");
        assertEquals(374, universalRows.size());
        universalRows.forEach(element -> assertEquals(0,
            element.getAsJsonObject().getAsJsonArray("outputs").size(),
            element.getAsJsonObject().get("modernId").getAsString()));
        assertEquals(1, set.recipes().stream()
            .filter(recipe -> recipe.batchId().equals("core-starter")).count());

        ProgressionReachabilityChecker.Analysis analysis =
            ProgressionReachabilityChecker.compute(set.recipes(), set.initialItems());
        // Only the four Crusher rows run from the worldgen ore veins.
        analysis.verdicts().forEach(verdict -> {
            assertEquals(verdict.recipe().modernId().startsWith("crusher/"), verdict.reachable(),
                "unexpected reachability for " + verdict.recipe().modernId());
        });
        // The chemistry slice has internal producer/consumer overlap
        // (hydrogen, heavy/semiheavy water, NO2, glyceryl, nitric acid are
        // both produced and consumed inside batch-003), so unreachable rows
        // legitimately report both blocker kinds — never an invented one.
        int noProducer = 0;
        int unreachableProducers = 0;
        for (ProgressionReachabilityChecker.RecipeVerdict verdict : analysis.verdicts()) {
            for (ProgressionReachabilityChecker.Blocking blocking : verdict.blocking()) {
                if (blocking.status().equals("no-producer")) {
                    noProducer++;
                } else if (blocking.status().equals("unreachable-producers")) {
                    unreachableProducers++;
                } else {
                    throw new AssertionError("unknown blocker status " + blocking.status());
                }
            }
        }
        assertTrue(noProducer > 0);
        assertTrue(unreachableProducers > 0);
        // The four crushed products and Gold's reviewed Cinnabar gem byproduct have no modeled
        // consumer yet: dead ends. The CokeOven
        // outputs are not dead ends because their rows are unreachable (coal is not an
        // initial item), so the products never enter the obtainable closure.
        assertEquals(5, analysis.deadEnds().size());
        assertTrue(analysis.deadEnds().contains("item:copper/crushed"));
        assertTrue(analysis.deadEnds().contains("item:hematite/crushed"));
        assertTrue(analysis.deadEnds().contains("item:cinnabar/gem"));
        // Merged set: the two Food cycles plus the batch-004 Autoclave/Mixer
        // double-batch cycle and five F05 redstone-empower potion cycles.
        var cycles = analysis.cycles().stream().map(
            ProgressionReachabilityChecker.Cycle::recipeIds
        ).toList();
        assertEquals(42, cycles.size());
        assertTrue(cycles.contains(List.of("distillery/f05_food_l573")));
        assertTrue(cycles.contains(List.of("distillery/f05_food_l574")));
        assertTrue(analysis.cycles().stream().noneMatch(
            ProgressionReachabilityChecker.Cycle::reachable
        ));
        // T128 Food L742 is registered in the graph, but both fluid inputs have no
        // producer in the current migrated set, so it remains honestly unreachable.
        ProgressionReachabilityChecker.RecipeVerdict coffee =
            verdict(analysis, "mixer/coffee_with_milk");
        assertFalse(coffee.reachable());
        assertEquals(List.of(
            "fluid:gt6modern:potion_darkcoffee",
            "fluid:gt6modern:milk"
        ), coffee.blocking().stream().map(
            ProgressionReachabilityChecker.Blocking::node
        ).toList());
        assertTrue(coffee.blocking().stream().allMatch(
            blocking -> blocking.status().equals("no-producer")
        ));
    }

    @Test
    void fluidRecipesContributeTheirItemOutputs() throws IOException {
        // Codex review on PR #258 (2026-09-27, #2): the fluid-processing path must parse
        // item_outputs/item_output_chances, otherwise the two batch-009 sluice-juice
        // byproducts stay invisible to the progression graph.
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        ProgressionReachabilityChecker.RecipeSet set =
            ProgressionReachabilityChecker.load(repoRoot);
        ProgressionReachabilityChecker.GraphRecipe drying = set.recipes().stream()
            .filter(recipe -> recipe.modernId().equals("drying/sluice_juice"))
            .findFirst().orElseThrow();
        assertEquals(List.of("item:sluice_sand/tiny_dust"), drying.itemOutputs().stream()
            .map(ProgressionReachabilityChecker.ItemOutput::node).toList());
        assertEquals(List.of(10000L), drying.itemOutputs().stream()
            .map(ProgressionReachabilityChecker.ItemOutput::chanceBp).toList());
        ProgressionReachabilityChecker.GraphRecipe centrifuge = set.recipes().stream()
            .filter(recipe -> recipe.modernId().equals("centrifuge/sluice_juice"))
            .findFirst().orElseThrow();
        assertEquals(List.of(
            "item:stone/tiny_dust", "item:copper/tiny_dust", "item:tin/tiny_dust",
            "item:zinc/tiny_dust", "item:antimony/tiny_dust", "item:chromium/tiny_dust"
        ), centrifuge.itemOutputs().stream()
            .map(ProgressionReachabilityChecker.ItemOutput::node).toList());
        assertEquals(List.of(100L, 100L, 100L, 100L, 100L, 100L), centrifuge.itemOutputs().stream()
            .map(ProgressionReachabilityChecker.ItemOutput::chanceBp).toList());
    }

    @Test
    void reportGenerationIsDeterministicAndTrackedFileMatches() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        String first = ProgressionReachabilityChecker.render(
            ProgressionReachabilityChecker.load(root), root);
        String second = ProgressionReachabilityChecker.render(
            ProgressionReachabilityChecker.load(root), root);
        assertEquals(first, second);
        // Regression guard (PR #6 review warning 1): tracked reports are LF-only
        // regardless of OS defaults (CONVENTIONS 8.5, .gitattributes *.json eol=lf),
        // so a render must never embed the platform line separator.
        assertFalse(first.contains("\r"),
            "rendered report must use LF only, found CR (System.lineSeparator leak)");
        Path tracked = root.resolve("migration/generated/progression-report.json");
        assertTrue(Files.exists(tracked), "missing tracked report; run generateProgressionReport");
        assertEquals(first, Files.readString(tracked, StandardCharsets.UTF_8),
            "stale tracked progression report; rerun generateProgressionReport");

        JsonObject report = JsonParser.parseString(first).getAsJsonObject();
        assertEquals(1, report.get("schemaVersion").getAsInt());
        assertEquals("ProgressionReachabilityChecker", report.get("generatedBy").getAsString());
        assertEquals(1464, report.get("migratedRecipeTotal").getAsInt());
        assertEquals(1419, report.get("progressionModeledRecipeTotal").getAsInt());
        assertEquals(1, report.get("runtimeCarrierCount").getAsInt());
        assertEquals(45, report.get("runtimeRuleCount").getAsInt());
        assertEquals(45, report.get("progressionUnmodeledRuntimeRuleCount").getAsInt());
        assertEquals(4, report.get("reachableRecipeCount").getAsInt());
        assertEquals(1415, report.get("unreachableRecipeCount").getAsInt());
        assertEquals(report.get("progressionModeledRecipeTotal").getAsInt(),
            report.getAsJsonObject("recipes").size());
        JsonObject carrierReport = report.getAsJsonObject("runtimeCarriers")
            .getAsJsonObject("gt6modern:handler_material_conversion");
        assertEquals("batch-014-handler-rules", carrierReport.get("batch").getAsString());
        assertEquals("handler-rules", carrierReport.get("kind").getAsString());
        assertEquals(45, carrierReport.get("ruleCount").getAsInt());
        assertEquals("UNMODELED_DYNAMIC_MATERIAL_SET", carrierReport.get("progressionMode").getAsString());
        assertTrue(report.getAsJsonObject("assumptions").has("initialItems"));
    }

    // ------------------------------------------------------------------ //
    // Helpers                                                             //
    // ------------------------------------------------------------------ //

    private static ProgressionReachabilityChecker.RecipeVerdict verdict(
        ProgressionReachabilityChecker.Analysis analysis, String id
    ) {
        return analysis.verdicts().stream()
            .filter(verdict -> verdict.recipe().modernId().equals(id))
            .findFirst().orElseThrow();
    }

    private static ProgressionReachabilityChecker.GraphRecipe recipe(
        String id,
        List<ProgressionReachabilityChecker.ItemInput> itemInputs,
        List<ProgressionReachabilityChecker.FluidInput> fluidInputs,
        List<ProgressionReachabilityChecker.ItemOutput> itemOutputs,
        List<ProgressionReachabilityChecker.FluidInput> fluidOutputs
    ) {
        return new ProgressionReachabilityChecker.GraphRecipe(
            id, "test-batch", itemInputs, fluidInputs, itemOutputs, fluidOutputs, "test.java L1");
    }

    private static ProgressionReachabilityChecker.ItemInput item(String node, long count) {
        return new ProgressionReachabilityChecker.ItemInput(node, count);
    }

    private static ProgressionReachabilityChecker.FluidInput fluid(String node, long amountMb) {
        return new ProgressionReachabilityChecker.FluidInput(node, amountMb);
    }

    private static ProgressionReachabilityChecker.ItemOutput output(
        String node, long count, long chanceBp
    ) {
        return new ProgressionReachabilityChecker.ItemOutput(node, count, chanceBp);
    }
}
