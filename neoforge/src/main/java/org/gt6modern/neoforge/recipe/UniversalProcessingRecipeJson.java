// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.JsonElement;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Optional;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.CompleteFluidCatalog;

public final class UniversalProcessingRecipeJson {
    private static final CompleteFluidCatalog DEFAULT_FLUIDS = CompleteFluidCatalog.loadDefault();

    private UniversalProcessingRecipeJson() {}

    static CompleteFluidCatalog defaultFluidCatalog() {
        return DEFAULT_FLUIDS;
    }
    public static UniversalProcessingRecipe decode(ResourceLocation id, JsonElement json,
            HolderLookup.Provider registries) {
        return decode(id, json, context(registries));
    }
    static UniversalProcessingRecipe decode(ResourceLocation id, JsonElement json, Context context) {
        return decode(id, json, context, null);
    }
    static UniversalProcessingRecipe decode(ResourceLocation id, JsonElement json, Context context,
            UniversalProcessingRecipe source) {
        var registries = context.registries();
        var ops = context.ops();
        try {
            JsonObject root = json.getAsJsonObject();
            if (number(root, "schema_version") != 2) throw new IllegalArgumentException("Unknown recipe schema");
            List<RecipeIngredient> inputs = new ArrayList<>();
            var inputValues = array(root, "item_inputs");
            for (int index = 0; index < inputValues.size(); index++) {
                JsonElement value = inputValues.get(index);
                var input = value.getAsJsonObject();
                RecipeIngredient original = source != null && index < source.itemInputs().size()
                    ? source.itemInputs().get(index) : null;
                inputs.add(context.normalizeInput(original,
                    () -> decodeInput(input, registries, ops)));
            }
            var adapter = new ItemStackRecipeAdapter();
            List<RecipeItemStack> outputs = new ArrayList<>();
            var outputValues = array(root, "outputs");
            for (int index = 0; index < outputValues.size(); index++) {
                JsonElement value = outputValues.get(index);
                var output = value.getAsJsonObject();
                RecipeItemStack original = source != null && index < source.itemOutputs().size()
                    ? source.itemOutputs().get(index) : null;
                var actual = context.normalizeOutput(original,
                    () -> decodeOutput(output, adapter, ops));
                if (output.has("material_form")) {
                    var hint = output.getAsJsonObject("material_form");
                    var binding = actual.materialForm().orElseThrow(() -> new IllegalArgumentException("Unbound output material hint"));
                    if (!binding.materialId().toString().equals(hint.get("material").getAsString())
                            || !binding.formId().toString().equals(hint.get("form").getAsString())) {
                        throw new IllegalArgumentException("Output material hint conflicts with actual item");
                    }
                }
                outputs.add(actual);
            }
            var chances = new ArrayList<Integer>();
            for (var value : array(root, "output_chances")) chances.add(value.getAsBigDecimal().intValueExact());
            var flags = root.has("flags") ? root.getAsJsonObject("flags") : new JsonObject();
            return new UniversalProcessingRecipe(new RecipeId(id.getNamespace(), id.getPath()),
                RecipeMapId.parse(root.get("recipe_map").getAsString()), inputs, outputs,
                root.has("output_chances") ? chances : null,
                fluids(root, "fluid_inputs", registries), fluids(root, "fluid_outputs", registries), number(root, "duration_ticks"),
                new EnergyRequirement(org.gt6modern.core.energy.EnergyTypeId.parse(root.get("energy_type").getAsString()),
                    number(root, "energy_units_per_tick")), root.has("special_value") ? number(root, "special_value") : 0,
                new RecipeFlags(flag(flags, "needs_empty_output", false), flag(flags, "no_nbt_checks", false),
                    flag(flags, "can_be_buffered", true)), root.has("selector") ? Math.toIntExact(number(root, "selector")) : 0,
                energyProfile(root));
        } catch (RuntimeException failure) {
            throw new IllegalArgumentException("Invalid universal recipe " + id + ": " + failure.getMessage(), failure);
        }
    }
    private static RecipeIngredient decodeInput(JsonObject input,
            HolderLookup.Provider registries,
            com.mojang.serialization.DynamicOps<JsonElement> ops) {
        var selector = input.getAsJsonObject("selector");
        var components = componentMap(selector, "components", ops);
        Optional<String> legacyNbt = selector.has("legacy_nbt")
            ? Optional.of(normalized(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                selector.get("legacy_nbt"), ops)) : Optional.empty();
        RecipeItemSelector coreSelector = switch (selector.get("kind").getAsString()) {
            case "empty_slot" -> new RecipeItemSelector.EmptySlot();
            case "catalog_material" -> new RecipeItemSelector.CatalogMaterial(
                org.gt6modern.core.material.MaterialId.parse(selector.get("material").getAsString()),
                selector.get(selector.has("formPath") ? "formPath" : "form").getAsString());
            case "item" -> new RecipeItemSelector.Item(
                requireItem(selector.get("id").getAsString(), registries), components, legacyNbt);
            case "tag" -> new RecipeItemSelector.Tag(
                NamespacedId.parse(selector.get("id").getAsString()), components, legacyNbt);
            case "material" -> new RecipeItemSelector.Material(
                new org.gt6modern.core.form.MaterialFormVariant(
                    org.gt6modern.core.material.StarterMaterials.createRegistry().require(
                        org.gt6modern.core.material.MaterialId.parse(
                            selector.get("material").getAsString())),
                    org.gt6modern.core.form.StarterMaterialForms.createRegistry().require(
                        org.gt6modern.core.form.MaterialFormId.parse(
                            selector.get("form").getAsString()))));
            default -> throw new IllegalArgumentException("Unknown item selector");
        };
        return new RecipeIngredient(coreSelector, number(input, "count"),
            input.has("return_container") && input.get("return_container").getAsBoolean());
    }
    private static RecipeItemStack decodeOutput(JsonObject output, ItemStackRecipeAdapter adapter,
            com.mojang.serialization.DynamicOps<JsonElement> ops) {
        var removed = new TreeSet<NamespacedId>();
        for (var name : array(output, "removed_components")) {
            removed.add(NamespacedId.parse(name.getAsString()));
        }
        var patch = new RecipeComponentPatch(componentMap(output, "components", ops), removed);
        long count = number(output, "count");
        var prototype = new RecipeItemStack(
            NamespacedId.parse(output.get("item").getAsString()), 1,
            java.util.Set.of(), Map.of(), patch, Optional.empty());
        var actual = adapter.toRecipeInput(adapter.toMinecraftOutput(prototype, ops), ops)
            .orElseThrow();
        return new RecipeItemStack(actual.itemId(), count, actual.tags(), actual.components(),
            actual.componentPatch(), actual.materialForm());
    }
    private static NamespacedId requireItem(String id, HolderLookup.Provider registries) {
        var location=ResourceLocation.parse(id);
        var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,location);
        if (registries.lookupOrThrow(net.minecraft.core.registries.Registries.ITEM).get(key).isEmpty())
            throw new IllegalArgumentException("Missing exact recipe input item: " + id);
        return NamespacedId.parse(id);
    }
    public static JsonElement encode(UniversalProcessingRecipe recipe, HolderLookup.Provider registries) {
        return encode(recipe, context(registries));
    }
    static JsonElement encode(UniversalProcessingRecipe recipe, Context context) {
        var json = new JsonObject();
        json.addProperty("schema_version", 2);
        json.addProperty("recipe_map", recipe.recipeMapId().toString());
        var inputs = new JsonArray();
        for (var ingredient : recipe.itemInputs()) {
            var row = new JsonObject();
            var selector = new JsonObject();
            switch (ingredient.selector()) {
                case RecipeItemSelector.EmptySlot empty -> selector.addProperty("kind", "empty_slot");
                case RecipeItemSelector.CatalogMaterial material -> {
                    selector.addProperty("kind", "catalog_material");
                    selector.addProperty("material", material.materialId().toString());
                    selector.addProperty("form", material.formPath());
                }
                case RecipeItemSelector.Material material -> {
                    selector.addProperty("kind", "material");
                    selector.addProperty("material", material.variant().materialId().toString());
                    selector.addProperty("form", material.variant().formId().toString());
                }
                case RecipeItemSelector.Item item -> {
                    selector.addProperty("kind", "item");
                    selector.addProperty("id", item.itemId().toString());
                    selector.add("components", componentJson(item.components()));
                    item.legacyNbt().ifPresent(value -> selector.add("legacy_nbt", JsonParser.parseString(value)));
                }
                case RecipeItemSelector.Tag tag -> {
                    selector.addProperty("kind", "tag");
                    selector.addProperty("id", tag.tagId().toString());
                    selector.add("components", componentJson(tag.components()));
                    tag.legacyNbt().ifPresent(value -> selector.add("legacy_nbt", JsonParser.parseString(value)));
                }
            }
            row.add("selector", selector);
            row.addProperty("count", ingredient.itemCount());
            if (ingredient.returnContainer()) row.addProperty("return_container", true);
            inputs.add(row);
        }
        json.add("item_inputs", inputs);
        var outputs = new JsonArray();
        for (var output : recipe.itemOutputs()) {
            var row = new JsonObject();
            row.addProperty("item", output.itemId().toString());
            row.addProperty("count", output.itemCount());
            row.add("components", componentJson(output.componentPatch().added()));
            var removed = new JsonArray();
            new TreeSet<>(output.componentPatch().removed()).forEach(id -> removed.add(id.toString()));
            row.add("removed_components", removed);
            output.materialForm().ifPresent(binding -> {
                var hint = new JsonObject();
                hint.addProperty("material", binding.materialId().toString());
                hint.addProperty("form", binding.formId().toString());
                row.add("material_form", hint);
            });
            outputs.add(row);
        }
        json.add("outputs", outputs);
        var chances = new JsonArray();
        recipe.outputChances().forEach(chances::add);
        json.add("output_chances", chances);
        json.add("fluid_inputs", fluidJson(recipe.fluidInputs()));
        json.add("fluid_outputs", fluidJson(recipe.fluidOutputs()));
        json.addProperty("duration_ticks", recipe.durationTicks());
        json.addProperty("energy_type", recipe.energy().energyType().toString());
        json.addProperty("energy_units_per_tick", recipe.energy().unitsPerTick());
        json.addProperty("special_value", recipe.specialValue());
        json.addProperty("selector", recipe.selector());
        if (!recipe.energyProfile().isStandard()) {
            var profile = new JsonObject();
            profile.addProperty("special_value_is_startup_energy",
                recipe.energyProfile().specialValueIsStartupEnergy());
            recipe.energyProfile().production().ifPresent(production -> {
                var value = new JsonObject();
                value.addProperty("energy_type", production.energyType().toString());
                value.addProperty("units_per_tick", production.unitsPerTick());
                profile.add("production", value);
            });
            json.add("energy_profile", profile);
        }
        var flags = new JsonObject();
        flags.addProperty("needs_empty_output", recipe.flags().needsEmptyOutput());
        flags.addProperty("no_nbt_checks", recipe.flags().noNBTChecks());
        flags.addProperty("can_be_buffered", recipe.flags().canBeBuffered());
        json.add("flags", flags);
        return json;
    }

    private static JsonArray array(JsonObject root, String key) {
        return root.has(key) ? root.getAsJsonArray(key) : new JsonArray();
    }
    private static long number(JsonObject root, String key) {
        return root.get(key).getAsBigDecimal().longValueExact();
    }
    private static boolean flag(JsonObject root, String key, boolean fallback) {
        return root.has(key) ? root.get(key).getAsBoolean() : fallback;
    }
    private static RecipeEnergyProfile energyProfile(JsonObject root) {
        if (!root.has("energy_profile")) return RecipeEnergyProfile.STANDARD;
        var json = root.getAsJsonObject("energy_profile");
        Optional<RecipeEnergyProfile.Production> production = Optional.empty();
        if (json.has("production")) {
            var value = json.getAsJsonObject("production");
            production = Optional.of(new RecipeEnergyProfile.Production(
                org.gt6modern.core.energy.EnergyTypeId.parse(
                    value.get("energy_type").getAsString()),
                number(value, "units_per_tick")));
        }
        return new RecipeEnergyProfile(production,
            flag(json, "special_value_is_startup_energy", false));
    }
    private static Map<NamespacedId, String> componentMap(JsonObject root, String key,
            com.mojang.serialization.DynamicOps<JsonElement> ops) {
        var result = new TreeMap<NamespacedId, String>();
        if (root.has(key)) root.getAsJsonObject(key).entrySet().forEach(entry -> {
            var id = ResourceLocation.parse(entry.getKey());
            var type = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown component " + id));
            result.put(NamespacedId.parse(entry.getKey()), normalized(type, entry.getValue(), ops));
        });
        return result;
    }
    private static <T> String normalized(net.minecraft.core.component.DataComponentType<T> type,
            JsonElement value, com.mojang.serialization.DynamicOps<JsonElement> ops) {
        var codec = java.util.Objects.requireNonNull(type.codec(), "Nonpersistent component");
        T parsed = codec.parse(ops, value).getOrThrow();
        return ItemStackRecipeAdapter.canonicalComponent(codec.encodeStart(ops, parsed).getOrThrow()).toString();
    }
    private static JsonObject componentJson(Map<NamespacedId, String> components) {
        var result = new JsonObject();
        new TreeMap<>(components).forEach((id, value) -> result.add(id.toString(), JsonParser.parseString(value)));
        return result;
    }
    private static List<FluidVolume> fluids(JsonObject root, String key, HolderLookup.Provider registries) {
        var result = new ArrayList<FluidVolume>();
        for (var value : array(root, key)) {
            var row = value.getAsJsonObject();
            var id = FluidId.parse(row.get("fluid").getAsString());
            if(id.equals(org.gt6modern.core.fluid.StarterFluids.WATER)
                    || id.equals(FluidId.parse("minecraft:lava"))) {
                var nativeKey=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.FLUID,
                    ResourceLocation.parse(id.toString()));
                if(registries.lookupOrThrow(net.minecraft.core.registries.Registries.FLUID).get(nativeKey).isEmpty())
                    throw new IllegalArgumentException("Missing native recipe fluid: "+id);
            } else defaultFluidCatalog().get(id).orElseThrow(
                () -> new java.util.NoSuchElementException("Unknown domain identifier: " + id)
            );
            result.add(new FluidVolume(id, number(row, "amount_mb")));
        }
        return List.copyOf(result);
    }
    private static JsonArray fluidJson(List<FluidVolume> volumes) {
        var result = new JsonArray();
        for (var volume : volumes) {
            var row = new JsonObject();
            row.addProperty("fluid", volume.fluidId().toString());
            row.addProperty("amount_mb", volume.amountMb());
            result.add(row);
        }
        return result;
    }
    static Context context(HolderLookup.Provider registries) {
        java.util.Objects.requireNonNull(registries, "registries");
        return new Context(registries, registries.createSerializationContext(
            com.mojang.serialization.JsonOps.INSTANCE));
    }
    static final class Context {
        private final HolderLookup.Provider registries;
        private final com.mojang.serialization.DynamicOps<JsonElement> ops;
        private final Map<RecipeIngredient, RecipeIngredient> inputs = new java.util.HashMap<>();
        private final Map<RecipeItemStack, RecipeItemStack> outputs = new java.util.HashMap<>();

        Context(HolderLookup.Provider registries,
                com.mojang.serialization.DynamicOps<JsonElement> ops) {
            this.registries = registries;
            this.ops = ops;
        }

        HolderLookup.Provider registries() { return registries; }
        com.mojang.serialization.DynamicOps<JsonElement> ops() { return ops; }

        RecipeIngredient normalizeInput(RecipeIngredient original,
                java.util.function.Supplier<RecipeIngredient> decode) {
            if (original == null) return decode.get();
            RecipeIngredient cached = inputs.get(original);
            if (cached != null) return cached;
            RecipeIngredient normalized = decode.get();
            inputs.put(original, normalized);
            return normalized;
        }

        RecipeItemStack normalizeOutput(RecipeItemStack original,
                java.util.function.Supplier<RecipeItemStack> decode) {
            if (original == null) return decode.get();
            RecipeItemStack cached = outputs.get(original);
            if (cached != null) return cached;
            RecipeItemStack normalized = decode.get();
            outputs.put(original, normalized);
            return normalized;
        }
    }
}
