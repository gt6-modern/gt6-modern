// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryFurnaceRulesTest {
    @Test
    void glassAndSandFormsKeepTheirFiveSourceRegistrationsPerOutputShape() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = install(registry, key -> switch (key) {
            case "minecraft:glass_pane" -> Optional.of(stack(key, 1));
            case "minecraft:glass" -> Optional.of(stack(key, 1));
            case "minecraft:stone" -> Optional.of(stack(key, 1));
            default -> Optional.empty();
        });
        for (String material : List.of("Glass", "Sand", "RedSand", "EndSandWhite", "EndSandBlack")) {
            registry.register("dust/" + material, "dust" + material, stack("example:dust_" + material.toLowerCase(), 1));
            registry.register("block/" + material, "blockDust" + material, stack("example:block_" + material.toLowerCase(), 1));
        }

        assertEquals(10, emitted.size());
        assertEquals(List.of(45, 48, 45, 48, 45, 48, 45, 48, 45, 48),
            emitted.stream().map(OreDictionaryFurnaceRules.Emission::sourceLine).toList());
        for (int index = 0; index < emitted.size(); index++) {
            var emission = emitted.get(index);
            assertEquals(index % 2 == 0 ? NamespacedId.parse("minecraft:glass_pane")
                : NamespacedId.parse("minecraft:glass"), emission.output().itemId());
            assertDefaultFlags(emission);
        }
    }

    @Test
    void stoneInputsAloneRemovePreviousSmeltingAndConcreteKeepsItsFallbackOrder() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = install(registry, key -> switch (key) {
            case "external:concrete" -> Optional.of(stack("example:external_concrete", 1));
            case "minecraft:stone" -> Optional.of(stack(key, 1));
            case "minecraft:glass", "minecraft:glass_pane" -> Optional.of(stack(key, 1));
            default -> Optional.empty();
        });
        registry.register("stone/dust", "dustStone", stack("example:stone_dust", 1));
        registry.register("stone/block", "blockDustStone", stack("example:stone_block_dust", 1));
        registry.register("concrete/block", "blockDustConcrete", stack("example:concrete_block_dust", 1));

        assertEquals(List.of(51, 54, 57), emitted.stream()
            .map(OreDictionaryFurnaceRules.Emission::sourceLine).toList());
        assertTrue(emitted.get(0).removeExisting());
        assertTrue(emitted.get(1).removeExisting());
        assertFalse(emitted.get(2).removeExisting());
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), emitted.get(0).output().itemId());
        assertEquals(NamespacedId.parse("minecraft:stone"), emitted.get(1).output().itemId());
        assertEquals(NamespacedId.parse("example:external_concrete"), emitted.get(2).output().itemId());

        var fallbackRegistry = new OreDictionaryRuleRegistry();
        var fallback = install(fallbackRegistry, key -> key.startsWith("minecraft:")
            ? Optional.of(stack(key, 1)) : Optional.empty());
        fallbackRegistry.register("concrete/fallback", "blockDustConcrete", stack("example:concrete", 1));
        assertEquals(NamespacedId.parse("minecraft:stone"), fallback.getFirst().output().itemId());
    }

    @Test
    void everyArcaneCompoundDenominationBecomesTwoMatchingArcaneAshForms() {
        var registry = new OreDictionaryRuleRegistry();
        var emitted = install(registry, key -> key.startsWith("minecraft:")
            ? Optional.of(stack(key, 1)) : Optional.empty());
        var forms = List.of("dustDiv72", "dustTiny", "dustSmall", "dust", "blockDust");
        for (String form : forms) {
            registry.register("arcane/" + form, form + "ArcaneCompound", stack("example:" + form.toLowerCase(), 1));
        }

        assertEquals(List.of(60, 63, 66, 69, 72), emitted.stream()
            .map(OreDictionaryFurnaceRules.Emission::sourceLine).toList());
        assertEquals(List.of("gt6modern:form_dust_div72", "gt6modern:form_dust_tiny",
            "gt6modern:form_dust_small", "gt6modern:form_dust", "gt6modern:form_block_dust"),
            emitted.stream().map(emission -> emission.output().itemId().toString()).toList());
        var materialComponent = NamespacedId.parse("gt6modern:material_id");
        assertTrue(emitted.stream().allMatch(emission ->
            "\"gt6modern:arcane_ashes\"".equals(emission.output().components().get(materialComponent))
                && emission.output().components().equals(emission.output().componentPatch().added())));
        assertTrue(emitted.stream().allMatch(emission -> emission.output().itemCount() == 2));
        emitted.forEach(OreDictionaryFurnaceRulesTest::assertDefaultFlags);
    }

    private static List<OreDictionaryFurnaceRules.Emission> install(OreDictionaryRuleRegistry registry,
            java.util.function.Function<String, Optional<RecipeItemStack>> items) {
        var emitted = new ArrayList<OreDictionaryFurnaceRules.Emission>();
        OreDictionaryFurnaceRules.install(registry, CatalogRecipeFormResolver::resolve, items, emitted::add);
        return emitted;
    }

    private static void assertDefaultFlags(OreDictionaryFurnaceRules.Emission emission) {
        assertEquals(0.0F, emission.experience());
        assertFalse(emission.removeExisting());
        assertFalse(emission.smoker());
        assertFalse(emission.blast());
    }

    private static RecipeItemStack stack(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
