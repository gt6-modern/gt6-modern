// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class BasicProcessingConfigTest {
    @Test
    void allNativeAdvancedLaserAndRollingTiersUseThePublishedRecipeMaps() {
        var aliases = Map.of("laserengraver", StarterRecipeMaps.LASER_ENGRAVER,
            "rollingmill", StarterRecipeMaps.ROLLING_MILL);
        for (var alias : aliases.entrySet()) {
            var entries = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream()
                .filter(e -> e.recipeMapId().equals("gt6modern:recipe_map/" + alias.getKey())).toList();
            assertFalse(entries.isEmpty(), alias.getKey());
            for (var entry : entries) {
                assertEquals(alias.getValue(), BasicProcessingConfig.fromCatalog(entry).recipeMapId(), entry.id().toString());
            }
        }
    }

    @Test
    void allFourCrucibleTiersAdmitActualRedstoneAlloyCrystalRecipesAndBindHuWork() {
        var material = MaterialId.gt6Modern("redstone_alloy");
        var recipes = OtherLateSpecialtyRuleDefinitions.all().stream()
            .filter(recipe -> recipe.id().toString().contains("/source_0685/")
                || recipe.id().toString().contains("/source_0689/")).toList();
        assertEquals(12, recipes.size());
        var index = new UniversalRecipeIndex(recipes);
        long[] rates = {32, 128, 512, 2048};
        for (int tier = 0; tier < rates.length; tier++) {
            var entry = MachineCatalog.loadDefault().getByLegacyId(20251 + tier).getFirst();
            var config = BasicProcessingConfig.fromCatalog(entry);
            assertEquals("gt6modern:recipe_map/crystallisationcrucible", entry.recipeMapId());
            assertEquals(StarterRecipeMaps.CRYSTALLISATION_CRUCIBLE, config.recipeMapId());
            assertEquals(StarterEnergyTypes.HEAT, config.acceptedEnergyType());
            assertEquals(rates[tier] / 2, config.minimumInputUnits());
            assertEquals(rates[tier], config.recommendedInputUnits());
            assertEquals(rates[tier] * 2, config.maximumInputUnits());
            assertEquals(10_000, config.efficiencyBasisPoints());
            assertEquals(1, config.parallelLimit());
            assertFalse(config.parallelDuration());
            assertFalse(config.timeUnit());
            for (var expected : recipes) {
                boolean bulk = expected.id().toString().contains("/source_0689/");
                var seed = CatalogRecipeFormResolver.resolve(material, bulk ? "dust" : "dust_tiny", 1).orElseThrow();
                assertTrue(index.containsInput(config.recipeMapId(), seed));
                var matched = index.findMachineDriven(config.recipeMapId(), 0, List.of(seed),
                    expected.fluidInputs(), config.maximumInputUnits()).orElseThrow().recipe();
                assertEquals(expected.id(), matched.id());
                var plan = UniversalProcessingPlanner.planMachineDriven(config, matched, List.of(seed),
                    expected.fluidInputs(), 1, bound -> 0).orElseThrow();
                assertEquals(matched.id(), plan.work().recipeId());
                assertEquals(bulk ? 648000 : 72000, plan.work().durationTicks());
                assertEquals(16, plan.work().energyUnitsPerTick());
                assertEquals(List.of(CatalogRecipeFormResolver.resolve(material, "boule_gt", bulk ? 9 : 1).orElseThrow()),
                    matched.itemOutputs());
                assertTrue(index.findMachineDriven(config.recipeMapId(), 0, List.of(),
                    expected.fluidInputs(), config.maximumInputUnits()).isEmpty());
                assertTrue(index.findMachineDriven(config.recipeMapId(), 0, List.of(seed),
                    List.of(), config.maximumInputUnits()).isEmpty());
                assertTrue(index.findMachineDriven(config.recipeMapId(), 0, List.of(seed),
                    expected.fluidInputs(), 15).isEmpty());
            }
        }
    }

    @Test
    void crusherCatalogRowNormalizesMapEnergyWindowAndParallelDuration() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals(StarterRecipeMaps.CRUSHER, config.recipeMapId());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, config.acceptedEnergyType());
        assertEquals(16, config.minimumInputUnits());
        assertEquals(32, config.recommendedInputUnits());
        assertEquals(64, config.maximumInputUnits());
        assertEquals(10_000, config.efficiencyBasisPoints());
        assertEquals(4, config.parallelLimit());
        assertTrue(config.parallelDuration());
        assertFalse(config.timeUnit());
    }

    @Test
    void zeroCatalogParallelUsesOneAndTimeUnitNeedsNoExternalPacket() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(22004).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals("gt6modern:autoclave", config.recipeMapId().toString());
        assertEquals("gt6modern:tu", config.acceptedEnergyType().toString());
        assertEquals(1, config.parallelLimit());
        assertFalse(config.parallelDuration());
        assertTrue(config.timeUnit());
    }

    @Test
    void steamCrackingCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20491).getFirst();

        assertEquals("gt6modern:steam_cracking",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void cryoMixerCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.recipeMapId().endsWith("/cryomixer"))
            .findFirst()
            .orElseThrow();

        assertEquals("gt6modern:cryo_mixer",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void pressureWasherCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING)
            .stream()
            .filter(candidate -> candidate.recipeMapId().equals("gt6modern:recipe_map/pressurewasher"))
            .findFirst()
            .orElseThrow();

        assertEquals("gt6modern:pressure_washer",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void allRealRollBenderTiersAdmitAndMatchProductionPlatinumAndElectrumBendingRecipes() {
        record SourceCase(String material, String recipe, long duration) {}
        var sources = List.of(
            new SourceCase("platinum", "gt6modern:forming/handlers_298/platinum", 768),
            new SourceCase("electrum", "gt6modern:forming/handlers_303/electrum", 16));
        // The production bootstrap registers FormingRuleCatalog::all. Use those actual
        // expanded recipes, not a synthetic recipe whose map merely copies the config.
        var recipes = FormingRuleCatalog.all().stream()
            .filter(recipe -> sources.stream().anyMatch(source -> source.recipe().equals(recipe.id().toString())))
            .toList();
        assertEquals(2, recipes.size());
        var index = new UniversalRecipeIndex(recipes);
        int[] ids = {20121, 20122, 20123, 20124};
        long[] packetSizes = {32, 128, 512, 2048};
        for (int tier = 0; tier < ids.length; tier++) {
            MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(ids[tier]).getFirst();
            BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);
            assertEquals("gt6modern:recipe_map/rollbender", entry.recipeMapId());
            assertEquals(StarterRecipeMaps.ROLL_BENDER, config.recipeMapId());
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, config.acceptedEnergyType());
            assertEquals(packetSizes[tier] / 2, config.minimumInputUnits());
            assertEquals(packetSizes[tier], config.recommendedInputUnits());
            assertEquals(packetSizes[tier] * 2, config.maximumInputUnits());
            assertEquals(10_000, config.efficiencyBasisPoints());
            assertEquals(1, config.parallelLimit());
            assertFalse(config.parallelDuration());
            assertFalse(config.timeUnit());
            for (SourceCase source : sources) {
                MaterialId material = MaterialId.gt6Modern(source.material());
                var plate = CatalogRecipeFormResolver.resolve(material, "plate", 1).orElseThrow();
                assertTrue(index.containsInput(config.recipeMapId(), plate), entry.id() + " rejects " + material);
                var recipe = index.findMachineDriven(config.recipeMapId(), 0, List.of(plate), List.of(),
                    config.maximumInputUnits()).orElseThrow().recipe();
                assertEquals(source.recipe(), recipe.id().toString());
                assertEquals(config.recipeMapId(), recipe.recipeMapId());
                assertEquals(config.acceptedEnergyType(), recipe.energy().energyType());
                assertEquals(16, recipe.energy().unitsPerTick());
                assertEquals(source.duration(), recipe.durationTicks());
                assertEquals(List.of(CatalogRecipeFormResolver.resolve(material, "plate_curved", 1).orElseThrow()),
                    recipe.itemOutputs());
            }
        }
    }

    @Test
    void bridgesLegacyRollFormerOnAllFourActualCatalogTiers() {
        assertRollingMap("rollformer", StarterRecipeMaps.ROLL_FORMER, 20131,
            "gt6modern:forming/handlers_316/bronze", "rail_gt");
    }

    @Test
    void bridgesLegacyClusterMillOnAllFourActualCatalogTiers() {
        assertRollingMap("clustermill", StarterRecipeMaps.CLUSTER_MILL, 20141,
            "gt6modern:forming/handlers_311/bronze", "foil");
    }

    private static void assertRollingMap(String catalogPath, RecipeMapId publishedMap, int firstId,
            String recipeId, String form) {
        var bronze = MaterialId.gt6Modern("bronze");
        var plate = CatalogRecipeFormResolver.resolve(bronze, "plate", 1).orElseThrow();
        var expectedOutput = CatalogRecipeFormResolver.resolve(bronze, form, 4).orElseThrow();
        var existing = FormingRuleCatalog.all().stream()
            .filter(recipe -> recipe.id().toString().equals(recipeId)).toList();
        assertEquals(1, existing.size());
        var index = new UniversalRecipeIndex(existing);
        long[] rates = {32, 128, 512, 2048};
        for (int tier = 0; tier < rates.length; tier++) {
            var row = MachineCatalog.loadDefault().getByLegacyId(firstId + tier).getFirst();
            var config = BasicProcessingConfig.fromCatalog(row);
            assertEquals("gt6modern:recipe_map/" + catalogPath, row.recipeMapId());
            assertEquals(publishedMap, config.recipeMapId(), row.id().toString());
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, config.acceptedEnergyType());
            assertEquals(rates[tier] / 2, config.minimumInputUnits());
            assertEquals(rates[tier], config.recommendedInputUnits());
            assertEquals(rates[tier] * 2, config.maximumInputUnits());
            assertTrue(index.containsInput(config.recipeMapId(), plate), row.id().toString());
            var recipe = index.findMachineDriven(config.recipeMapId(), 0, List.of(plate), List.of(),
                config.maximumInputUnits()).orElseThrow().recipe();
            assertEquals(recipeId, recipe.id().toString());
            assertEquals(16, recipe.energy().unitsPerTick());
            assertEquals(16, recipe.durationTicks());
            assertEquals(List.of(expectedOutput), recipe.itemOutputs());
        }
    }

    @Test
    void realCokeOvenAdmitsAndMatchesRegisteredCanonicalCoalRecipe() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(17000).getFirst();
        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);
        assertEquals(MachineFamily.MULTIBLOCK_PROCESSOR, entry.family());
        assertEquals("MultiTileEntityCokeOven", entry.legacyClass());
        assertEquals("CokeOven", entry.recipeMap());
        assertEquals("gt6modern:recipe_map/cokeoven", entry.recipeMapId());
        assertEquals("TU", entry.energyAccepted());
        assertEquals(1, entry.input());
        assertEquals(16, entry.parallel());
        assertEquals(StarterRecipeMaps.COKE_OVEN, config.recipeMapId());
        assertEquals("gt6modern:tu", config.acceptedEnergyType().toString());
        assertEquals(1, config.minimumInputUnits());
        assertEquals(1, config.recommendedInputUnits());
        assertEquals(2, config.maximumInputUnits());
        assertEquals(10_000, config.efficiencyBasisPoints());
        assertEquals(16, config.parallelLimit());
        assertFalse(config.parallelDuration());
        assertTrue(config.timeUnit());

        // FormingRecipeBootstrap registers this exact source domain. Canonical coal
        // must be admitted and matched through the catalog-derived machine map.
        var index = new UniversalRecipeIndex(OtherCokeOvenRuleDefinitions.additional24());
        var coal = new RecipeItemStack(NamespacedId.parse("minecraft:coal"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        assertTrue(index.containsInput(config.recipeMapId(), coal));
        var recipe = index.findMachineDriven(config.recipeMapId(), 0,
            List.of(coal), List.of(), config.maximumInputUnits()).orElseThrow().recipe();
        assertEquals("gt6modern:f04/other/coke_oven/source_0775", recipe.id().toString());
        assertEquals(StarterRecipeMaps.COKE_OVEN, recipe.recipeMapId());
        assertEquals(1, recipe.itemInputs().getFirst().itemCount());
        assertEquals(3600, recipe.durationTicks());
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
        assertEquals(0, recipe.energy().unitsPerTick());
        assertEquals(List.of(CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("coal_coke"), "gem", 1).orElseThrow()), recipe.itemOutputs());
        assertEquals(List.of(10_000), recipe.outputChances());
        assertEquals(List.of(), recipe.fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:creosote"), 500)),
            recipe.fluidOutputs());
    }

    @Test
    void everyLoadedFluidOnlyRecipeHasACompatibleBasicMachineConsumer() {
        java.util.List<FluidProcessingRecipe> recipes = StarterFluidProcessingRecipes.all();
        java.util.List<FluidProcessingRecipe> originalRecipes = recipes.stream()
            .filter(recipe -> !recipe.id().value().path().contains("/f05_"))
            .toList();
        java.util.List<MachineCatalogEntry> machines = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BASIC_PROCESSING);

        // This is the complete generated fluid-only aggregate, not the older
        // T127F chemistry slice whose size is locked by ChemFluidRecipeBatchTest.
        assertEquals(340, recipes.size());
        assertEquals(137, originalRecipes.size());
        for (FluidProcessingRecipe recipe : recipes) {
            assertTrue(machines.stream().map(BasicProcessingConfig::fromCatalog).anyMatch(config ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            ), recipe.id().toString());
        }
        assertEquals(35, machines.stream().filter(machine -> {
            BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(machine);
            return originalRecipes.stream().anyMatch(recipe ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            );
        }).count());
        assertEquals(46, machines.stream().filter(machine -> {
            BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(machine);
            return recipes.stream().anyMatch(recipe ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            );
        }).count());
    }
}
