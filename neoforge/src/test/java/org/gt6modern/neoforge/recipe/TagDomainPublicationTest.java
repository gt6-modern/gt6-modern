// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class TagDomainPublicationTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void twoPreparedDomainsReplaceTheirOldRecipesTogether() {
        var first=new AtomicReference<List<UniversalProcessingRecipe>>(List.of(recipe("tags_success_a_old","minecraft:stick")));
        var second=new AtomicReference<List<UniversalProcessingRecipe>>(List.of(recipe("tags_success_b_old","minecraft:apple")));
        UniversalProcessingRecipeManager.registerReloadingDomain("test_tags_success_a",ignored->first.get());
        UniversalProcessingRecipeManager.registerReloadingDomain("test_tags_success_b",ignored->second.get());
        var manager=manager();
        manager.refreshTagDomains(REGISTRIES);
        assertEquals(RecipeId.gt6Modern("tags_success_a_old"),find(manager,"minecraft:stick"));
        assertEquals(RecipeId.gt6Modern("tags_success_b_old"),find(manager,"minecraft:apple"));
        first.set(List.of(recipe("tags_success_a_new","minecraft:stick")));
        second.set(List.of(recipe("tags_success_b_new","minecraft:apple")));
        manager.refreshTagDomains(REGISTRIES);
        assertEquals(RecipeId.gt6Modern("tags_success_a_new"),find(manager,"minecraft:stick"));
        assertEquals(RecipeId.gt6Modern("tags_success_b_new"),find(manager,"minecraft:apple"));
    }

    @Test void invalidSecondDomainCannotPublishTheFirstPreparedDomain() {
        var first=new AtomicReference<List<UniversalProcessingRecipe>>(List.of(recipe("tags_failure_a_old","minecraft:bone")));
        var second=new AtomicReference<List<UniversalProcessingRecipe>>(List.of(recipe("tags_failure_b_old","minecraft:feather")));
        UniversalProcessingRecipeManager.registerReloadingDomain("test_tags_failure_a",ignored->first.get());
        UniversalProcessingRecipeManager.registerReloadingDomain("test_tags_failure_b",ignored->second.get());
        var manager=manager();
        manager.refreshTagDomains(REGISTRIES);
        var oldIndex=manager.index(REGISTRIES);
        first.set(List.of(recipe("tags_failure_a_new","minecraft:bone")));
        second.set(List.of(recipe("tags_failure_b_bad","missingmod:missing_item")));
        try {
            assertThrows(IllegalArgumentException.class,()->manager.refreshTagDomains(REGISTRIES));
            assertSame(oldIndex,manager.index(REGISTRIES));
            assertEquals(RecipeId.gt6Modern("tags_failure_a_old"),find(manager,"minecraft:bone"));
            assertEquals(RecipeId.gt6Modern("tags_failure_b_old"),find(manager,"minecraft:feather"));
        } finally {
            // The registered producer is global; do not leave an intentionally invalid future generation behind.
            second.set(List.of(recipe("tags_failure_b_old","minecraft:feather")));
        }
    }

    @Test void prospectiveValidationDoesNotPublishAndRejectsTheWholeBadBatch() {
        var oldFirst = recipe("tags_prospective_a_old", "minecraft:cod");
        var oldSecond = recipe("tags_prospective_b_old", "minecraft:salmon");
        UniversalProcessingRecipeManager.registerReloadingDomain(
            "test_tags_prospective_a", ignored -> List.of(oldFirst));
        UniversalProcessingRecipeManager.registerReloadingDomain(
            "test_tags_prospective_b", ignored -> List.of(oldSecond));
        var manager = manager();
        manager.refreshTagDomains(REGISTRIES);

        var replacements = Map.of(
            "test_tags_prospective_a",
                List.of(recipe("tags_prospective_a_new", "minecraft:cod")),
            "test_tags_prospective_b",
                List.of(recipe("tags_prospective_b_new", "minecraft:salmon")));
        var validated = manager.validateReloadingDomains(replacements, REGISTRIES);
        assertEquals(RecipeId.gt6Modern("tags_prospective_a_old"),
            find(manager, "minecraft:cod"));
        assertEquals(RecipeId.gt6Modern("tags_prospective_b_old"),
            find(manager, "minecraft:salmon"));

        var invalid = new TreeMap<String, Collection<UniversalProcessingRecipe>>(replacements);
        invalid.put("test_tags_prospective_b",
            List.of(recipe("tags_prospective_b_bad", "missingmod:missing_item")));
        assertThrows(IllegalArgumentException.class,
            () -> manager.validateReloadingDomains(invalid, REGISTRIES));
        assertEquals(RecipeId.gt6Modern("tags_prospective_a_old"),
            find(manager, "minecraft:cod"));
        assertEquals(RecipeId.gt6Modern("tags_prospective_b_old"),
            find(manager, "minecraft:salmon"));

        manager.replaceReloadingDomains(validated, REGISTRIES);
        assertEquals(RecipeId.gt6Modern("tags_prospective_a_new"),
            find(manager, "minecraft:cod"));
        assertEquals(RecipeId.gt6Modern("tags_prospective_b_new"),
            find(manager, "minecraft:salmon"));
    }
    private static UniversalProcessingRecipeManager manager() {
        return new UniversalProcessingRecipeManager(new ProcessingRecipeManager(),new FluidProcessingRecipeManager());
    }
    private static RecipeId find(UniversalProcessingRecipeManager manager,String item) {
        var stack=new RecipeItemStack(NamespacedId.parse(item),1,Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty());
        return manager.index(REGISTRIES).find(RecipeMapId.gt6Modern("tags_publication_fixture"),List.of(stack),List.of(),
            StarterEnergyTypes.ELECTRICITY,16).orElseThrow().recipe().id();
    }
    private static UniversalProcessingRecipe recipe(String id,String input) {
        var paper=new RecipeItemStack(NamespacedId.parse("minecraft:paper"),1,Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty());
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(id),RecipeMapId.gt6Modern("tags_publication_fixture"),
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(input),Map.of()),1)),
            List.of(paper),List.of(10000),List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY,16),0,RecipeFlags.LEGACY_DEFAULTS);
    }
}
