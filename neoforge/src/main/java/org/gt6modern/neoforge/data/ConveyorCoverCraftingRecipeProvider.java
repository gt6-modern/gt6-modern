// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.attachment.ConveyorCoverProfile;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** Pinned MultiItemTechnological L420: six rubber plates, two motors, one real conductor. */
public final class ConveyorCoverCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private final PackOutput output;

    public ConveyorCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var profile : ConveyorCoverProfile.all()) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false); // The source pattern is horizontally symmetric.
            JsonArray pattern = new JsonArray();
            List.of("RRR", "MCM", "RRR").forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            keys.add("R", binding(rubberPlate()));
            keys.add("M", binding(item("gt6modern:standalone_multi_item_technological_" + (12000 + profile.tier()))));
            keys.add("C", binding(conductors(profile.tier())));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", profile.itemId().toString());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L420#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", SOURCE);
            source.addProperty("legacyLines", "420");
            source.addProperty("legacySymbol", "CR.shaped");
            recipe.add("source", source);
            recipes.put(Integer.toString(profile.legacyMeta()), recipe);
        }
        return Map.copyOf(recipes);
    }

    private static JsonObject rubberPlate() {
        MaterialId rubber = MaterialId.gt6Modern("rubber"); // ANY.Rubber has only MT.Rubber, ANY.java L144.
        if (!CompleteContentCatalog.loadDefault().supports(rubber, "plate")) {
            throw new IllegalStateException("Missing native rubber plate provider");
        }
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId("plate").toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", rubber.toString());
        ingredient.add("components", components);
        return ingredient;
    }

    /** MT.DATA.CABLES_01 L3631-3642. Upper tiers deliberately use an uninsulated wire. */
    private static JsonArray conductors(int tier) {
        List<Integer> legacyIds = switch (tier) {
            case 0 -> List.of(28116);
            case 1 -> List.of(28066);
            case 2 -> List.of(28366, 28416); // ANY.Cu includes annealed copper.
            case 3 -> List.of(28716);
            case 4 -> List.of(29016);
            case 5 -> List.of(29266);
            case 6, 7, 8, 9 -> List.of(29800);
            default -> throw new IllegalArgumentException("Unknown Conveyor tier: " + tier);
        };
        JsonArray choices = new JsonArray();
        for (int legacyId : legacyIds) {
            var conductor = CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow();
            TransportKind expected = tier < 6 ? TransportKind.ELECTRIC_CABLE : TransportKind.ELECTRIC_WIRE;
            if (conductor.kind() != expected) throw new IllegalStateException("Wrong Conveyor conductor " + legacyId);
            choices.add(item(conductor.id().toString()));
        }
        return choices;
    }

    private static JsonObject item(String id) {
        JsonObject item = new JsonObject(); item.addProperty("item", id); return item;
    }
    private static JsonObject binding(JsonElement ingredient) {
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/conveyor_cover/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned ten-tier Conveyor Cover crafting"; }
}
