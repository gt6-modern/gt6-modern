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
import org.gt6modern.core.attachment.RobotArmCoverProfile;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** Registered native-circuit tiers 0-6; tiers 7-9 remain source preparation only.
 * Pinned MultiItemTechnological L422: three conductors, two motors/sticks, one piston and tier circuit. */
public final class RobotArmCoverCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private final PackOutput output;

    public RobotArmCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var profile : RobotArmCoverProfile.all()) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false); // CR.DEF_REV does not contain MIR; the bottom row is asymmetric.
            JsonArray pattern = new JsonArray();
            List.of("CCC", "MSM", "PES").forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            keys.add("S", binding(stick(profile.tier())));
            keys.add("P", binding(item("gt6modern:standalone_multi_item_technological_" + (12060 + profile.tier()))));
            JsonObject circuit = new JsonObject();
            // Preserve tier tags and higher-to-lower acceptance. This provider never invents tag providers.
            circuit.addProperty("tag", "gt6modern:circuit" + profile.tier());
            keys.add("E", binding(circuit));
            keys.add("M", binding(item("gt6modern:standalone_multi_item_technological_" + (12000 + profile.tier()))));
            keys.add("C", binding(conductors(profile.tier())));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", profile.itemId().toString());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L422#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", SOURCE);
            source.addProperty("legacyLines", "422");
            source.addProperty("legacySymbol", "CR.shaped");
            recipe.add("source", source);
            recipes.put(Integer.toString(profile.legacyMeta()), recipe);
        }
        return Map.copyOf(recipes);
    }

    /** Pinned native circuits stop at T6; do not invent T7-T9 circuit identities. */
    static Map<String, JsonObject> nativeCircuitRecipes() {
        Map<String, JsonObject> nativeRecipes = new LinkedHashMap<>();
        recipes().forEach((meta, recipe) -> {
            if (Integer.parseInt(meta) <= 12086) nativeRecipes.put(meta, recipe);
        });
        return Map.copyOf(nativeRecipes);
    }

    private static JsonObject stick(int tier) {
        MaterialId material = MaterialId.gt6Modern(List.of("tin_alloy", "steel_galvanized", "aluminium",
            "stainless_steel", "chromium", "titanium", "iridium", "osmium_elemental",
            "trinitanium", "trinaquadalloy").get(tier)); // MT.DATA.Electric_T L3691.
        if (!CompleteContentCatalog.loadDefault().supports(material, "stick")) {
            throw new IllegalStateException("Missing native Robot Arm stick provider: " + material);
        }
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId("stick").toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material.toString());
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
            default -> throw new IllegalArgumentException("Unknown RobotArm tier: " + tier);
        };
        JsonArray choices = new JsonArray();
        for (int legacyId : legacyIds) {
            var conductor = CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow();
            TransportKind expected = tier < 6 ? TransportKind.ELECTRIC_CABLE : TransportKind.ELECTRIC_WIRE;
            if (conductor.kind() != expected) throw new IllegalStateException("Wrong RobotArm conductor " + legacyId);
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
        return CompletableFuture.allOf(nativeCircuitRecipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/robot_arm_cover/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned native-circuit RobotArm Cover crafting (tiers 0-6)"; }
}
