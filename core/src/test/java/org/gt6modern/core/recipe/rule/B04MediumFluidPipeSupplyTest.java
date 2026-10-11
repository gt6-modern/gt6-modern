// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.Test;

/** B04: canonical pipe_medium catalog form bridges to native fluid-pipe transport items. */
class B04MediumFluidPipeSupplyTest {
    private static final MaterialId STAINLESS=MaterialId.gt6Modern("stainless_steel");
    private static final MaterialId TUNGSTEN=MaterialId.gt6Modern("tungsten");
    private static final MaterialId ADAMANTIUM=MaterialId.gt6Modern("adamantium");
    private static final MaterialId DRACONIUM=MaterialId.gt6Modern("draconium");

    private static NamespacedId nativeMedium(MaterialId material) {
        return CompleteTransportCatalog.loadDefault()
            .find(TransportKind.FLUID_PIPE,material,"medium").orElseThrow().id();
    }

    @Test void allSevenCanonicalPipeVariantsResolveToNativeFluidPipeEntries() {
        var catalog=CompleteTransportCatalog.loadDefault();
        var entries=catalog.entries(TransportKind.FLUID_PIPE);
        assertEquals(280,entries.size(),"40 materials x 7 variants");
        var byVariant=entries.stream().collect(java.util.stream.Collectors.groupingBy(
            e -> e.variant(), java.util.stream.Collectors.counting()));
        assertEquals(java.util.Set.of("tiny","small","medium","large","huge","quadruple","nonuple"),
            byVariant.keySet());
        for (String variant : java.util.Set.of("tiny","small","medium","large","huge","quadruple","nonuple")) {
            assertEquals(40L,byVariant.get(variant).longValue(),() -> "variant count: "+variant);
        }
        for (var entry : entries) {
            var resolved=CatalogRecipeFormResolver.resolve(entry.materialId(),"pipe_"+entry.variant(),2);
            assertTrue(resolved.isPresent(),() -> "must resolve: "+entry.materialId()+" pipe_"+entry.variant());
            var stack=resolved.orElseThrow();
            assertEquals(entry.id(),stack.itemId());
            assertEquals(2L,stack.itemCount());
            assertTrue(stack.components().isEmpty());
            assertTrue(stack.componentPatch().added().isEmpty());
            assertTrue(stack.componentPatch().removed().isEmpty());
            assertTrue(stack.materialForm().isEmpty());
        }
    }

    @Test void canonicalPipeMediumBridgesToNativeFluidPipeForAllFourTargets() {
        record Target(MaterialId material, NamespacedId id){}
        List<Target> targets=List.of(
            new Target(STAINLESS,NamespacedId.parse("gt6modern:transport/fluid_pipe/26162")),
            new Target(TUNGSTEN,NamespacedId.parse("gt6modern:transport/fluid_pipe/26202")),
            new Target(ADAMANTIUM,NamespacedId.parse("gt6modern:transport/fluid_pipe/26302")),
            new Target(DRACONIUM,NamespacedId.parse("gt6modern:transport/fluid_pipe/26382")));
        for (var target : targets) {
            assertEquals(target.id(),nativeMedium(target.material()),
                "native catalog must expose the four pinned fluid-pipe ids");
            assertFalse(CompleteContentCatalog.loadDefault().supports(target.material(), "pipe_medium"));
            var pipe=CatalogRecipeFormResolver.resolve(target.material(),"pipe_medium",2).orElseThrow();
            assertEquals(target.id(),pipe.itemId());
            assertEquals(2,pipe.itemCount());
            assertTrue(pipe.components().isEmpty());
            assertTrue(pipe.componentPatch().added().isEmpty());
            assertTrue(pipe.materialForm().isEmpty());
        }
    }

    @Test void unknownMaterialAndNonsensePipePrefixesAreRefused() {
        for (String form : List.of("pipe_tiny","pipe_small","pipe_medium","pipe_large","pipe_huge","pipe_quadruple","pipe_nonuple")) {
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("missing_material"),form,1).isEmpty(),
                () -> "unknown material must stay unprovided: "+form);
            assertTrue(CatalogRecipeFormResolver.resolve(STAINLESS,"pipe_nonsense",1).isEmpty(),
                "unlisted nonsense pipe prefix must stay unprovided");
        }
        assertTrue(CatalogRecipeFormResolver.resolve(STAINLESS,"pipe_medium",1)
            .map(stack -> stack.materialForm().isEmpty()).orElse(false));
    }

    @Test void existingProviderAssertionsRetained() {
        // MultiTileEntityWireElectric72 native copper wire target.
        var wire=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"),"wire_gt01",2).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:transport/electric_wire/28350"),wire.itemId());
        assertEquals(2,wire.itemCount());
        assertTrue(wire.components().isEmpty());
        assertTrue(wire.materialForm().isEmpty());
        // LoaderUnificationTargets1303/1304 glass prefixes target the native pane.
        var glass=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("glass"),"plate",1).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:glass_pane"),glass.itemId());
        // Ordinary supported form keeps the material-identity component.
        var ingot=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"),"ingot",1).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:form_ingot"),ingot.itemId());
        assertEquals("\"gt6modern:copper\"",
            ingot.components().get(NamespacedId.parse("gt6modern:material_id")));
    }

    @Test void welderPipeMediumExpansionUsesNativeFourTargets() {
        var rules = WelderRuleDefinitions.all().stream()
            .filter(rule -> rule.source().sourceLine() == 326)
            .toList();
        assertEquals(1, rules.size(), "source line326 is the hard branch for all four source profiles");
        for (var rule : rules) {
            var template = rule.source().template();
            assertEquals(3, rule.selector());
            assertEquals(1, template.outputs().size());
            var output = template.outputs().get(0);
            assertEquals("pipe_medium", output.formPath());
            assertEquals(1, output.count());
            assertEquals(1, template.inputs().size());
            var input = template.inputs().get(0);
            assertEquals("plate_curved", input.formPath());
            assertEquals(3, input.count());
            assertEquals(16, template.energy().unitsPerTick());
            assertEquals("gt6modern:light", template.energy().energyType().toString());
        }
        record Target(MaterialId material, NamespacedId id, long duration) {}
        List<Target> targets = List.of(
            new Target(STAINLESS, NamespacedId.parse("gt6modern:transport/fluid_pipe/26162"), 576L),
            new Target(TUNGSTEN, NamespacedId.parse("gt6modern:transport/fluid_pipe/26202"), 768L),
            new Target(ADAMANTIUM, NamespacedId.parse("gt6modern:transport/fluid_pipe/26302"), 1152L),
            new Target(DRACONIUM, NamespacedId.parse("gt6modern:transport/fluid_pipe/26382"), 960L));
        for (var rule : rules) {
            boolean easy = rule.source().sourceLine() == 341;
            for (var target : targets) {
                var profile = RuleMaterialProfiles.require(target.material());
                assertEquals(easy, profile.hasProperty("FURNACE"),
                    () -> "FURNACE membership must select the matching source profile for " + target.material());
                var recipe = rule.source().template()
                    .expand(profile, CatalogRecipeFormResolver::resolve, RuleMaterialProfiles::require)
                    .orElseThrow(() -> new AssertionError("profile must expand: " + target.material()));
                assertEquals(1, recipe.itemOutputs().size());
                var recipeOutput = recipe.itemOutputs().get(0);
                assertEquals(target.id(), recipeOutput.itemId());
                assertEquals(1, recipeOutput.itemCount());
                assertEquals(1, recipe.itemInputs().size());
                var curved = recipe.itemInputs().stream()
                    .filter(ingredient -> ((org.gt6modern.core.recipe.RecipeItemSelector.Item) ingredient.selector()).itemId().equals(NamespacedId.parse("gt6modern:form_plate_curved")))
                    .toList();
                assertEquals(1, curved.size(), () -> "exactly one plate_curved input for " + target.material());
                assertEquals(3, curved.get(0).itemCount());
                assertEquals('"' + target.material().toString() + '"',
                    ((org.gt6modern.core.recipe.RecipeItemSelector.Item) curved.get(0).selector()).components().get(NamespacedId.parse("gt6modern:material_id")));
                assertEquals(16, recipe.energy().unitsPerTick());
                assertEquals("gt6modern:light", recipe.energy().energyType().toString());
                if (easy) {
                    assertEquals(48L, recipe.durationTicks());
                } else {
                    assertEquals(target.duration(), recipe.durationTicks());
                }
            }
        }
    }

    @Test void productionFormingCatalogSuppliesPipeMediumForFourTargets() {
        List<UniversalProcessingRecipe> recipes = FormingRuleCatalog.all();
        record Target(MaterialId material, NamespacedId id, long duration) {}
        List<Target> targets = List.of(
            new Target(STAINLESS, NamespacedId.parse("gt6modern:transport/fluid_pipe/26162"), 576L),
            new Target(TUNGSTEN, NamespacedId.parse("gt6modern:transport/fluid_pipe/26202"), 768L),
            new Target(ADAMANTIUM, NamespacedId.parse("gt6modern:transport/fluid_pipe/26302"), 1152L),
            new Target(DRACONIUM, NamespacedId.parse("gt6modern:transport/fluid_pipe/26382"), 960L));
        for (var target : targets) {
            var matches = recipes.stream()
                .filter(recipe -> recipe.selector() == 3)
                .filter(recipe -> "gt6modern:welder".equals(recipe.recipeMapId().toString()))
                .filter(recipe -> recipe.itemOutputs().size() == 1)
                .filter(recipe -> recipe.itemOutputs().get(0).itemId().equals(target.id()))
                .filter(recipe -> recipe.itemOutputs().get(0).itemCount() == 1)
                .filter(recipe -> recipe.itemInputs().size() == 1)
                .filter(recipe -> recipe.itemInputs().stream().filter(ingredient ->
                    ((org.gt6modern.core.recipe.RecipeItemSelector.Item) ingredient.selector()).itemId().equals(NamespacedId.parse("gt6modern:form_plate_curved")))
                    .count() == 1)
                .filter(recipe -> recipe.itemInputs().stream()
                    .filter(ingredient -> ((org.gt6modern.core.recipe.RecipeItemSelector.Item) ingredient.selector()).itemId().equals(NamespacedId.parse("gt6modern:form_plate_curved")))
                    .allMatch(ingredient -> ingredient.itemCount() == 3))
                .toList();
            assertEquals(1, matches.size(), () -> "exactly one production recipe per target: " + target.id());
            UniversalProcessingRecipe recipe = matches.get(0);
            var curved = recipe.itemInputs().stream()
                .filter(ingredient -> ((org.gt6modern.core.recipe.RecipeItemSelector.Item) ingredient.selector()).itemId().equals(NamespacedId.parse("gt6modern:form_plate_curved")))
                .findFirst().orElseThrow();
            assertEquals('"' + target.material().toString() + '"',
                ((org.gt6modern.core.recipe.RecipeItemSelector.Item) curved.selector()).components().get(NamespacedId.parse("gt6modern:material_id")));
            assertEquals(1, recipe.itemOutputs().get(0).itemCount());
            assertEquals(target.id(), recipe.itemOutputs().get(0).itemId());
            assertEquals("gt6modern:light", recipe.energy().energyType().toString());
            assertEquals(16, recipe.energy().unitsPerTick());
            boolean easy = target.duration() == 48L;
            if (easy) {
                assertEquals(48L, recipe.durationTicks());
            } else {
                assertEquals(target.duration(), recipe.durationTicks());
            }
        }
    }
}
