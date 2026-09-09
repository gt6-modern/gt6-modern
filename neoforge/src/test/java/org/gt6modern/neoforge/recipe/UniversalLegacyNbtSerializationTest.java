// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.junit.jupiter.api.Test;

class UniversalLegacyNbtSerializationTest {
    @Test void explicitLegacyCompoundSurvivesTheSameTypedJavaAndResourcePublicationShape() {
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var id=ResourceLocation.parse("gt6modern:f08/legacy_nbt");
        var json=JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:mortar",
             "item_inputs":[{"count":1,"selector":{"kind":"item","id":"minecraft:stone",
                 "legacy_nbt":{"x":1}}}],
             "outputs":[{"item":"minecraft:apple","count":1}],
             "duration_ticks":16,"energy_type":"gt6modern:kinetic_push","energy_units_per_tick":16}
            """);
        var decoded=UniversalProcessingRecipeJson.decode(id,json,registries);
        var selector=(RecipeItemSelector.Item)decoded.itemInputs().getFirst().selector();
        assertTrue(selector.legacyNbt().isPresent(),"Resource must not silently erase the explicit whole-compound constraint");
        var roundTrip=UniversalProcessingRecipeJson.decode(id,UniversalProcessingRecipeJson.encode(decoded,registries),registries);
        assertEquals(decoded,roundTrip);
    }
}
