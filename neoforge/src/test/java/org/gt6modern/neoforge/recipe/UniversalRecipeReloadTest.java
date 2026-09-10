// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class UniversalRecipeReloadTest {
    @Test
    void reloadPublishesOneReusableIndexAndInvalidResourceKeepsPriorState() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var manager = new UniversalProcessingRecipeManager(new ProcessingRecipeManager(), new FluidProcessingRecipeManager());
        var listener = new UniversalProcessingRecipeReloadListener(manager, registries);
        var id = ResourceLocation.parse("gt6modern:test/reload");
        // Gravel is no longer isolated: the legitimate F04 vanilla-fixed gravel->flint mortar
        // catalog (source_0681) wins deterministic ordering, so this fixture uses the
        // non-gameplay barrier item, which no baseline registered catalog matches.
        var barrierInput = new ItemStackRecipeAdapter().toRecipeInput(new ItemStack(Items.BARRIER, 2), registries).orElseThrow();
        assertTrue(manager.index(registries).find(StarterRecipeMaps.MORTAR,
            List.of(barrierInput), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty(),
            "baseline catalog must not match a barrier mortar input");
        var json = JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:mortar",
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:barrier"},"count":2}],
             "outputs":[{"item":"minecraft:flint","count":1}],
             "duration_ticks":16,"energy_type":"gt6modern:kinetic_push","energy_units_per_tick":16}
            """);
        listener.reload(Map.of(id, json));
        var index = manager.index(registries);
        assertEquals(RecipeId.parse(id.toString()), index.find(StarterRecipeMaps.MORTAR,
            List.of(barrierInput), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe().id());
        assertSame(index, manager.index(registries));
        assertThrows(IllegalArgumentException.class, () -> listener.reload(Map.of(id, JsonParser.parseString("{}"))));
        assertSame(index, manager.index(registries));
    }
}
