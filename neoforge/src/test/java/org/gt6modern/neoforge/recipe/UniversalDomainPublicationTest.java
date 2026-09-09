// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.recipe.*;
import org.junit.jupiter.api.Test;

class UniversalDomainPublicationTest {
    @Test void proposedDomainMustValidateAgainstTheCombinedIndexBeforeItsSupplierIsPublished() {
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var materials=new ProcessingRecipeManager();
        var legacy=StarterProcessingRecipes.IRON_ORE;
        materials.replace(List.of(legacy));
        var published=new AtomicReference<List<UniversalProcessingRecipe>>(List.of());
        UniversalProcessingRecipeManager.registerDomain("f08-test-offside-domain",published::get);
        var manager=new UniversalProcessingRecipeManager(materials,new FluidProcessingRecipeManager());
        var before=manager.index(registries);
        var adapter=new ItemStackRecipeAdapter();
        var input=adapter.toRecipeInput(adapter.toMinecraftOutput(legacy.input()),registries).orElseThrow();
        var output=adapter.toRecipeInput(adapter.toMinecraftOutput(legacy.outputs().getFirst()),registries).orElseThrow();
        var collision=new UniversalProcessingRecipe(legacy.id(),legacy.recipeMapId(),
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(),Map.of()),1)),List.of(output),
            null,List.of(),List.of(),legacy.durationTicks(),legacy.energy(),0,RecipeFlags.LEGACY_DEFAULTS);
        assertThrows(IllegalArgumentException.class,()->published.set(manager.validateDomain(
            "f08-test-offside-domain",List.of(collision),registries)));
        assertTrue(published.get().isEmpty());
        assertSame(before,manager.index(registries));
    }
}
