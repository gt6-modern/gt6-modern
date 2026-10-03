// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/** Reviewed concrete universal rows; dynamic source expansion is owned by domain rules. */
final class UniversalReviewedRecipes {
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    private UniversalReviewedRecipes() {}

    static void validate(Path root, List<JsonObject> rows, String commit, JsonObject inventory) throws IOException {
        var ids = new HashSet<String>();
        for (var row : rows) {
            String id = id(row, "modernId");
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate universal recipe " + id);
            id(row, "recipeMap");
            id(row, "energyType");
            if (number(row, "durationTicks") <= 0 || number(row, "energyUnitsPerTick") < 0) {
                throw new IllegalArgumentException("Invalid universal work requirement " + id);
            }
            if (text(row, "sourceEntryKey").isBlank()) throw new IllegalArgumentException("Missing source key");
            var provenance = row.getAsJsonObject("legacyProvenance");
            if (provenance == null || !commit.equals(text(provenance, "legacyCommit"))) {
                throw new IllegalArgumentException("Universal source commit differs " + id);
            }
            String file = text(provenance, "legacyFile");
            Path source = root.resolve(file).normalize();
            if (!file.startsWith("legacy-reference/") || !source.startsWith(root.resolve("legacy-reference"))
                    || !Files.isRegularFile(source)) throw new IllegalArgumentException("Invalid universal source " + file);
            String lines = text(provenance, "legacyLines");
            if (!lines.matches("[1-9][0-9]*(?:-[1-9][0-9]*)?(?:,[1-9][0-9]*(?:-[1-9][0-9]*)?)*")) {
                throw new IllegalArgumentException("Invalid source lines");
            }
            var sourceLines = Files.readAllLines(source);
            var selectedLineNumbers = new HashSet<Integer>();
            var selectedSourceLines = new java.util.ArrayList<String>();
            for (String group : lines.split(",")) {
                String[] bounds = group.split("-");
                int first = Integer.parseInt(bounds[0]);
                int last = Integer.parseInt(bounds[bounds.length - 1]);
                if (last < first || last > sourceLines.size()) {
                    throw new IllegalArgumentException("Source lines out of range");
                }
                for (int line = first; line <= last; line++) {
                    selectedLineNumbers.add(line);
                    selectedSourceLines.add(sourceLines.get(line - 1));
                }
            }
            String symbol = text(provenance, "legacySymbol");
            if (symbol.isBlank() || !String.join("\n", selectedSourceLines).contains(symbol)) {
                throw new IllegalArgumentException("Source symbol absent at reviewed lines: " + symbol);
            }
            var matchingKeys = new HashSet<String>();
            String relativeSource = file.substring("legacy-reference/".length());
            for (var category : inventory.getAsJsonObject("categories").entrySet()) {
                for (var value : category.getValue().getAsJsonArray()) {
                    var entry = value.getAsJsonObject();
                    var origin = entry.getAsJsonObject("source");
                    if (origin == null || !relativeSource.equals(text(origin, "path"))) continue;
                    long line = number(origin, "line");
                    if (line <= Integer.MAX_VALUE && selectedLineNumbers.contains((int) line)
                            && text(origin, "evidence").contains(symbol)) {
                        matchingKeys.add(text(entry, "entryKey"));
                    }
                }
            }
            String sourceKey = text(row, "sourceEntryKey");
            String derivedKey = "source/" + relativeSource + "#L" + lines + "#" + symbol + "@" + commit;
            if (matchingKeys.isEmpty() ? !sourceKey.equals(derivedKey) : !matchingKeys.contains(sourceKey)) {
                throw new IllegalArgumentException("Universal source key does not join pinned source: " + sourceKey);
            }
            if (row.has("selector") && (number(row, "selector") < 0 || number(row, "selector") > Integer.MAX_VALUE)) {
                throw new IllegalArgumentException("Invalid recipe selector");
            }
            for (var value : array(row, "itemInputs")) {
                var input = value.getAsJsonObject();
                long count = number(input, "count");
                if (count < 0 || count == 0 && flag(input, "returnContainer", false)) {
                    throw new IllegalArgumentException("Invalid universal input count/remainder");
                }
                selector(input.getAsJsonObject("selector"));
            }
            for (var output : array(row, "outputs")) {
                var stack = output.getAsJsonObject();
                id(stack, "item");
                if (number(stack, "count") <= 0) throw new IllegalArgumentException("Invalid output count");
                components(stack);
            }
            for (String side : List.of("fluidInputs", "fluidOutputs")) {
                for (var volume : array(row, side)) {
                    id(volume.getAsJsonObject(), "fluid");
                    if (number(volume.getAsJsonObject(), "amountMb") <= 0) throw new IllegalArgumentException("Invalid fluid amount");
                }
            }
            if (array(row, "itemInputs").isEmpty() && array(row, "fluidInputs").isEmpty()
                    || array(row, "outputs").isEmpty() && array(row, "fluidOutputs").isEmpty()) {
                throw new IllegalArgumentException("Universal recipe requires input and output sides");
            }
            if (row.has("outputChances")) {
                if (array(row, "outputChances").size() != array(row, "outputs").size()) throw new IllegalArgumentException("Chance/output mismatch");
                for (var chance : array(row, "outputChances")) {
                    int value = chance.getAsBigDecimal().intValueExact();
                    if (value < 0 || value > 10000) throw new IllegalArgumentException("Invalid chance");
                }
            }
        }
    }

    static Map<String, String> generate(List<JsonObject> rows) {
        var files = new TreeMap<String, String>();
        int partCount = (rows.size() + 15) / 16;
        var java = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved reviewed universal rows.
            package org.gt6modern.core.recipe.generated;
            import java.util.List;
            import java.util.Map;
            import java.util.Set;
            import java.util.Optional;
            import org.gt6modern.core.recipe.*;
            import org.gt6modern.core.registry.NamespacedId;
            import org.gt6modern.core.energy.EnergyTypeId;
            import org.gt6modern.core.fluid.FluidId;
            import org.gt6modern.core.fluid.FluidVolume;
            import org.gt6modern.core.form.*;
            import org.gt6modern.core.material.*;
            public final class GeneratedReviewedUniversalRecipes {
                private GeneratedReviewedUniversalRecipes() {}
                private static final int PART_SIZE = 16;
                public static List<UniversalProcessingRecipe> all() {
                    List<UniversalProcessingRecipe> result = new java.util.ArrayList<>();
                    for (int index = 0; index < PART_COUNT; index++) result.addAll(part(index));
                    return List.copyOf(result);
                }
                private static List<UniversalProcessingRecipe> part(int index) {
                    return switch (index) {
            """);
        java.insert(java.indexOf("private static final int PART_SIZE"),
            "    private static final int PART_COUNT = " + partCount + ";\n    ");
        for (int part = 0; part < partCount; part++) {
            java.append("        case ").append(part).append(" -> part").append(part).append("();\n");
        }
        java.append("""
                    default -> throw new IllegalStateException("Bad part index");
                    };
                }
                private static MaterialFormVariant variant(String material, String form) {
                    return new MaterialFormVariant(StarterMaterials.createRegistry().require(MaterialId.parse(material)),
                        StarterMaterialForms.createRegistry().require(MaterialFormId.parse(form)));
                }
            """);
        for (int part = 0; part < partCount; part++) {
            java.append("            private static List<UniversalProcessingRecipe> part").append(part).append("() {\n");
            java.append("                return List.of(\n");
            var chunk = rows.subList(part * 16, Math.min((part + 1) * 16, rows.size()));
            java.append(chunk.stream().map(UniversalReviewedRecipes::recipe).reduce((a, b) -> a + ",\n" + b).orElse(""));
            java.append("\n                );\n            }\n");
        }
        java.append("            }\n");
        files.put("core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java", java.toString());
        var provenance = new JsonArray();
        for (var row : rows) {
            var entry = new JsonObject();
            entry.addProperty("modernId", text(row, "modernId"));
            entry.addProperty("sourceEntryKey", text(row, "sourceEntryKey"));
            entry.add("legacyProvenance", row.get("legacyProvenance").deepCopy());
            provenance.add(entry);
            files.put("neoforge/src/generated/resources/data/" + text(row, "modernId").replace(":", "/gt6modern/universal_recipes/") + ".json",
                renderResource(resource(row)));
        }
        files.put("migration/generated/reviewed-universal-provenance.json", JSON.toJson(provenance) + "\n");
        return files;
    }

    /**
     * Renders a reviewed resource exactly as NeoForge's DataProvider.saveStable would:
     * no nulls, two-space indent, no trailing newline, KEY_COMPARATOR key ordering.
     */
    static String renderResource(JsonObject resource) {
        return new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create()
            .toJson(sortForSave(resource));
    }

    /** Sorts object keys with DataProvider.KEY_COMPARATOR priorities then lexicographic order. */
    private static JsonElement sortForSave(JsonElement value) {
        if (value.isJsonObject()) {
            var result = new JsonObject();
            value.getAsJsonObject().entrySet().stream()
                .sorted((left, right) -> {
                    int byPriority = Integer.compare(priority(left.getKey()), priority(right.getKey()));
                    return byPriority != 0 ? byPriority : left.getKey().compareTo(right.getKey());
                })
                .forEach(entry -> result.add(entry.getKey(), sortForSave(entry.getValue())));
            return result;
        }
        if (value.isJsonArray()) {
            var result = new JsonArray();
            value.getAsJsonArray().forEach(item -> result.add(sortForSave(item)));
            return result;
        }
        return value;
    }

    private static int priority(String key) {
        return switch (key) {
            case "neoforge:conditions" -> -1;
            case "type" -> 0;
            case "parent" -> 1;
            default -> 2;
        };
    }

    private static String recipe(JsonObject row) {
        var flags = row.has("flags") ? row.getAsJsonObject("flags") : new JsonObject();
        return "new UniversalProcessingRecipe(RecipeId.parse(" + quote(text(row, "modernId")) + "), RecipeMapId.parse("
            + quote(text(row, "recipeMap")) + "), " + list(array(row, "itemInputs"), value -> {
                var input = value.getAsJsonObject();
                return "new RecipeIngredient(" + selector(input.getAsJsonObject("selector")) + ", " + number(input, "count")
                    + "L, " + flag(input, "returnContainer", false) + ")";
            }) + ", " + list(array(row, "outputs"), value -> stack(value.getAsJsonObject())) + ", "
            + (row.has("outputChances") ? list(array(row, "outputChances"), value -> Integer.toString(value.getAsBigDecimal().intValueExact())) : "null") + ", "
            + fluids(row, "fluidInputs") + ", " + fluids(row, "fluidOutputs") + ", " + number(row, "durationTicks")
            + "L, new EnergyRequirement(EnergyTypeId.parse(" + quote(text(row, "energyType")) + "), "
            + number(row, "energyUnitsPerTick") + "L), " + (row.has("specialValue") ? number(row, "specialValue") : 0)
            + "L, new RecipeFlags(" + flag(flags, "needsEmptyOutput", false) + ", " + flag(flags, "noNBTChecks", false)
            + ", " + flag(flags, "canBeBuffered", true) + "), " + (row.has("selector") ? number(row, "selector") : 0) + ")";
    }
    private static String selector(JsonObject value) {
        return switch (text(value, "kind")) {
            case "empty_slot" -> "new RecipeItemSelector.EmptySlot()";
            case "catalog_material" -> "new RecipeItemSelector.CatalogMaterial(MaterialId.parse(" + quote(id(value, "material"))
                + "), " + quote(text(value, value.has("formPath") ? "formPath" : "form")) + ")";
            case "material" -> "new RecipeItemSelector.Material(variant(" + quote(id(value, "material")) + ", " + quote(id(value, "form")) + "))";
            case "item" -> "new RecipeItemSelector.Item(NamespacedId.parse(" + quote(id(value, "id")) + "), " + components(value) + ", " + legacyNbt(value) + ")";
            case "tag" -> "new RecipeItemSelector.Tag(NamespacedId.parse(" + quote(id(value, "id")) + "), " + components(value) + ", " + legacyNbt(value) + ")";
            default -> throw new IllegalArgumentException("Unknown selector kind");
        };
    }
    private static String legacyNbt(JsonObject value) {
        return value.has("legacyNbt")
            ? "Optional.of(" + quote(canonical(value.get("legacyNbt")).toString()) + ")" : "Optional.empty()";
    }
    private static String stack(JsonObject value) {
        String removed = list(array(value, "removedComponents"), id -> "NamespacedId.parse(" + quote(id.getAsString()) + ")")
            .replaceFirst("List.of", "Set.of");
        return "new RecipeItemStack(NamespacedId.parse(" + quote(id(value, "item")) + "), " + number(value, "count")
            + "L, Set.of(), " + components(value) + ", new RecipeComponentPatch(" + components(value) + ", " + removed
            + "), " + (value.has("materialForm") ? "Optional.of(variant(" + quote(id(value.getAsJsonObject("materialForm"), "material"))
                + ", " + quote(id(value.getAsJsonObject("materialForm"), "form")) + "))" : "Optional.empty()") + ")";
    }
    private static String components(JsonObject value) {
        if (!value.has("components")) return "Map.of()";
        var sorted = new TreeMap<>(value.getAsJsonObject("components").asMap());
        return "Map.ofEntries(" + sorted.entrySet().stream().map(entry -> "Map.entry(NamespacedId.parse("
            + quote(entry.getKey()) + "), " + quote(canonical(entry.getValue()).toString()) + ")")
            .reduce((a, b) -> a + ", " + b).orElse("") + ")";
    }
    private static JsonElement canonical(JsonElement value) {
        if (value.isJsonObject()) {
            var result = new JsonObject();
            new TreeMap<>(value.getAsJsonObject().asMap()).forEach((key, item) -> result.add(key, canonical(item)));
            return result;
        }
        if (value.isJsonArray()) {
            var result = new JsonArray();
            value.getAsJsonArray().forEach(item -> result.add(canonical(item)));
            return result;
        }
        return value.deepCopy();
    }
    private static String fluids(JsonObject row, String key) {
        return list(array(row, key), value -> "new FluidVolume(FluidId.parse(" + quote(id(value.getAsJsonObject(), "fluid"))
            + "), " + number(value.getAsJsonObject(), "amountMb") + "L)");
    }
    /**
     * Projects a reviewed row into the runtime JSON shape, mirroring
     * UniversalProcessingRecipeJson.encode for every serializer-owned field.
     */
    private static JsonObject resource(JsonObject row) {
        var result = new JsonObject();
        result.addProperty("schema_version", 2);
        result.addProperty("recipe_map", text(row, "recipeMap"));
        var inputs = new JsonArray();
        for (var value : array(row, "itemInputs")) {
            var input = value.getAsJsonObject();
            var projected = new JsonObject();
            projected.add("selector", selectorResource(input.getAsJsonObject("selector")));
            projected.addProperty("count", number(input, "count"));
            if (flag(input, "returnContainer", false)) projected.addProperty("return_container", true);
            inputs.add(projected);
        }
        result.add("item_inputs", inputs);
        var outputs = new JsonArray();
        for (var value : array(row, "outputs")) {
            var output = value.getAsJsonObject();
            var projected = new JsonObject();
            projected.addProperty("item", id(output, "item"));
            projected.addProperty("count", number(output, "count"));
            projected.add("components", output.has("components")
                ? output.getAsJsonObject("components").deepCopy() : new JsonObject());
            var removed = new JsonArray();
            new java.util.TreeSet<>(array(output, "removedComponents").asList().stream()
                .map(JsonElement::getAsString).toList()).forEach(removed::add);
            projected.add("removed_components", removed);
            if (output.has("materialForm")) {
                var hint = new JsonObject();
                var form = output.getAsJsonObject("materialForm");
                hint.addProperty("material", id(form, "material"));
                hint.addProperty("form", id(form, "form"));
                projected.add("material_form", hint);
            }
            outputs.add(projected);
        }
        result.add("outputs", outputs);
        var chances = new JsonArray();
        for (int index = 0; index < array(row, "outputs").size(); index++) {
            if (row.has("outputChances")) {
                chances.add(array(row, "outputChances").get(index).getAsBigDecimal().intValueExact());
            } else {
                chances.add(10000);
            }
        }
        result.add("output_chances", chances);
        result.add("fluid_inputs", fluidResource(row, "fluidInputs"));
        result.add("fluid_outputs", fluidResource(row, "fluidOutputs"));
        result.addProperty("duration_ticks", number(row, "durationTicks"));
        result.addProperty("energy_type", id(row, "energyType"));
        result.addProperty("energy_units_per_tick", number(row, "energyUnitsPerTick"));
        result.addProperty("special_value", row.has("specialValue") ? number(row, "specialValue") : 0);
        result.addProperty("selector", row.has("selector") ? number(row, "selector") : 0);
        var flags = row.has("flags") ? row.getAsJsonObject("flags") : new JsonObject();
        var projectedFlags = new JsonObject();
        projectedFlags.addProperty("needs_empty_output", flag(flags, "needsEmptyOutput", false));
        projectedFlags.addProperty("no_nbt_checks", flag(flags, "noNBTChecks", false));
        projectedFlags.addProperty("can_be_buffered", flag(flags, "canBeBuffered", true));
        result.add("flags", projectedFlags);
        return result;
    }

    private static JsonObject selectorResource(JsonObject selector) {
        var projected = new JsonObject();
        String kind = text(selector, "kind");
        projected.addProperty("kind", kind);
        switch (kind) {
            case "empty_slot" -> {
            }
            case "catalog_material" -> {
                var material = org.gt6modern.core.material.MaterialId.parse(id(selector, "material"));
                projected.addProperty("material", org.gt6modern.core.content.CatalogMaterialBindings
                    .catalogId(material).toString());
                projected.addProperty("form", org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(
                    text(selector, selector.has("formPath") ? "formPath" : "form")));
            }
            case "material" -> {
                projected.addProperty("material", id(selector, "material"));
                projected.addProperty("form", id(selector, "form"));
            }
            case "item", "tag" -> {
                projected.addProperty("id", id(selector, "id"));
                projected.add("components", selector.has("components")
                    ? selector.getAsJsonObject("components").deepCopy() : new JsonObject());
                if (selector.has("legacyNbt")) projected.add("legacy_nbt", selector.get("legacyNbt").deepCopy());
            }
            default -> throw new IllegalArgumentException("Unknown selector kind");
        }
        return projected;
    }

    private static JsonArray fluidResource(JsonObject row, String key) {
        var result = new JsonArray();
        for (var value : array(row, key)) {
            var volume = value.getAsJsonObject();
            var projected = new JsonObject();
            projected.addProperty("fluid", id(volume, "fluid"));
            projected.addProperty("amount_mb", number(volume, "amountMb"));
            result.add(projected);
        }
        return result;
    }
    private static void rename(JsonObject value, String oldKey, String newKey) {
        if (value.has(oldKey)) value.add(newKey, value.remove(oldKey));
    }
    private static String list(JsonArray values, Function<JsonElement, String> mapper) {
        return "List.of(" + values.asList().stream().map(mapper).reduce((a, b) -> a + ", " + b).orElse("") + ")";
    }
    private static String id(JsonObject row, String key) {
        String value = text(row, key);
        if (!value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new IllegalArgumentException("Invalid ID " + value);
        return value;
    }
    private static String quote(String value) { return JSON.toJson(value); }
    private static String text(JsonObject row, String key) { return row.get(key).getAsString(); }
    private static long number(JsonObject row, String key) { return row.get(key).getAsBigDecimal().longValueExact(); }
    private static boolean flag(JsonObject row, String key, boolean fallback) { return row.has(key) ? row.get(key).getAsBoolean() : fallback; }
    private static JsonArray array(JsonObject row, String key) { return row.has(key) ? row.getAsJsonArray(key) : new JsonArray(); }
}
