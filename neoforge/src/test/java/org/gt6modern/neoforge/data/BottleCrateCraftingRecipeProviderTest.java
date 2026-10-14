// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.machine.BottleCrateState;
import org.junit.jupiter.api.Test;

class BottleCrateCraftingRecipeProviderTest {
    @Test void sixExactSourceRecipesKeepWoodSpeciesToolsAndQuantities() {
        var recipes = BottleCrateCraftingRecipeProvider.recipes();
        assertEquals(Set.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak"), recipes.keySet());
        for (var wood : BottleCrateState.WOODS) {
            var recipe = recipes.get(wood.name());
            assertEquals("[\"sfr\",\"PGP\",\"BPB\"]", recipe.getAsJsonArray("pattern").toString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(wood.machineId(), recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            var key = recipe.getAsJsonObject("key");
            assertEquals(wood.plankId(), key.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolSaw", key.getAsJsonObject("s").get("tool").getAsString());
            assertEquals("craftingToolFile", key.getAsJsonObject("f").get("tool").getAsString());
            assertEquals("craftingToolSoftHammer", key.getAsJsonObject("r").get("tool").getAsString());
            assertEquals("184", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        }
    }

    @Test void glueUsesOwnedSourceBottlesAndBucketRemaindersRatherThanSlimeBallSubstitute() {
        var choices = BottleCrateCraftingRecipeProvider.recipes().get("oak").getAsJsonObject("key")
            .getAsJsonObject("G").getAsJsonArray("ingredient");
        Set<String> ids = choices.asList().stream().map(value -> value.getAsJsonObject().get("item").getAsString())
            .collect(Collectors.toSet());
        assertEquals(Set.of("gt6modern:standalone_multi_item_bottles_2200", "gt6modern:standalone_multi_item_bottles_32766",
            "gt6modern:slime_bucket", "gt6modern:glue_bucket"), ids);
    }

    @Test void sixWoodModelsKeepNineFramePartsAndAllSourceBottleSprites() {
        for (var wood : BottleCrateState.WOODS) {
            var model = MachineBlockAssetsProvider.bottleCrateModel(wood.name());
            assertEquals(9, model.getAsJsonArray("elements").size());
            assertFalse(model.get("ambientocclusion").getAsBoolean());
            assertEquals("minecraft:block/" + wood.name() + "_planks", model.getAsJsonObject("textures").get("wood").getAsString());
            for (String layer : java.util.List.of("bottle_cap", "bottle_sides", "bottle_top")) {
                assertEquals("gt6modern:block/machine/bottle_crate/" + layer,
                    model.getAsJsonObject("textures").get(layer).getAsString());
            }
            assertEquals("[1,0,1]", model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonArray("from").toString());
            assertEquals("[15,1,15]", model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonArray("to").toString());
        }
    }

    @Test void boltsMatchSourceAnyWoodMembershipIncludingOrdinaryWood() {
        var choices = BottleCrateCraftingRecipeProvider.recipes().get("oak").getAsJsonObject("key")
            .getAsJsonObject("B").getAsJsonArray("ingredient");
        assertFalse(choices.isEmpty());
        assertTrue(choices.asList().stream().anyMatch(value -> value.getAsJsonObject().getAsJsonObject("components")
            .get("gt6modern:material_id").getAsString().equals("gt6modern:wood")));
        for (var value : choices) assertEquals("gt6modern:form_bolt", value.getAsJsonObject().get("items").getAsString());
    }
}
