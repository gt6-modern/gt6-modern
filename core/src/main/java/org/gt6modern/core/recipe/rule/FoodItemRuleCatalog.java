// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Source Food loader item-listener rules over actual registered item snapshots. */
public final class FoodItemRuleCatalog {
    private static final NamespacedId NON_INGREDABLE = NamespacedId.parse("gt6modern:recipe/non_ingredable");
    public record Expansion(List<UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {}
    private FoodItemRuleCatalog() {}

    public static List<UniversalProcessingRecipe> expand(List<RecipeItemStack> registrations) {
        return expandWithSources(registrations).recipes();
    }

    public static Expansion expandWithSources(List<RecipeItemStack> registrations) {
        var recipes = new java.util.LinkedHashMap<RecipeId, UniversalProcessingRecipe>();
        var sources = new java.util.LinkedHashMap<RecipeId, FoodRecipeSource>();
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        var listenedNames = List.of("itemEgg", "foodScrambledegg", "foodRaisins", "foodCaramel",
            "foodBaconcooked", "foodChum", "materialHoneycomb", "materialWaxcomb",
            "listAllmushroom", "listAllfishraw", "listAllmeatraw", "foodScrapmeat",
            "listAllribcooked", "listAllpropolis", "itemResin", "itemTar",
            "dropHoney", "dropHoneydew", "dropRoyalJelly");
        for (var item : registrations) {
            for (String name : listenedNames) {
                if (item.tags().contains(FoodCropRuleCatalog.tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, item);
                }
            }
        }
        registry.listen("f05_food_item_egg", List.of("itemEgg"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
            int amount = input.tags().contains(FoodCropRuleCatalog.tag("itemEggBig")) ? 4 : 1;
            String identity = input.itemId().toString().replace(':', '_')
                + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                    new java.util.TreeMap<>(input.components()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            for (boolean centrifugal : List.of(false, true)) {
                var map = centrifugal ? StarterRecipeMaps.CENTRIFUGE : StarterRecipeMaps.JUICER;
                int line = centrifugal ? 315 : 314;
                RecipeId id = RecipeId.gt6Modern((centrifugal ? "centrifuge" : "juicer") + "/f05_food_l" + line + "_" + identity);
                var recipe = new UniversalProcessingRecipe(id, map,
                    List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
                    List.of(item("gt6modern:standalone_multi_item_food_1074", amount),
                        item("gt6modern:standalone_multi_item_food_1073", amount), item("minecraft:bone_meal", amount)),
                    List.of(10000, 10000, 10000), List.of(), List.of(), (centrifugal ? 64 : 16) * amount,
                    new EnergyRequirement(centrifugal ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH, 16),
                    0, new RecipeFlags(false, true, true));
                var previous = recipes.putIfAbsent(id, recipe);
                if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting food recipe " + id);
                sources.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
                    + line + "-c24-addrecipe1-" + (centrifugal ? "d0bedbd2c69352fe" : "6669f01acfbd8a54"),
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java", Integer.toString(line),
                    centrifugal ? "RM.Centrifuge.addRecipe1" : "RM.Juicer.addRecipe1", FoodRecipeSource.PINNED_COMMIT));
            }
            boolean vanilla = input.itemId().equals(NamespacedId.parse("minecraft:egg"));
            var boiled = item("gt6modern:standalone_multi_item_food_" + (vanilla ? 1060 : 1061), amount);
            var shell = item("minecraft:bone_meal", amount);
            RecipeId bathId = sourceId("bath", 312, event.name(), input);
            recipes.put(bathId, new UniversalProcessingRecipe(bathId, StarterRecipeMaps.BATH,
                List.of(ingredient(input, 1)), List.of(boiled, shell), List.of(10000, 10000),
                List.of(new FluidVolume(FluidId.gt6Modern("watergeothermal"), 100L * amount)),
                List.of(new FluidVolume(FluidId.parse("minecraft:water"), 100L * amount)), 128L * amount,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
                new RecipeFlags(false, true, true)));
            sources.put(bathId, source(312, 24, "6d9f42183457165b", "RM.Bath.addRecipe1"));
            RecipeId autoclaveId = sourceId("autoclave", 313, event.name(), input);
            recipes.put(autoclaveId, new UniversalProcessingRecipe(autoclaveId, StarterRecipeMaps.AUTOCLAVE,
                List.of(ingredient(input, 1)), List.of(boiled, shell), List.of(10000, 10000),
                List.of(new FluidVolume(FluidId.gt6Modern("steam"), 800L * amount)),
                List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 5L * amount)), 128L * amount,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
                new RecipeFlags(false, true, true)));
            sources.put(autoclaveId, source(313, 24, "e5089b584a8bb095", "RM.Autoclave.addRecipe2"));
        });
        registry.listen("f05_food_l322_egg_dough", List.of("foodScrambledegg"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
            for (var flour : RuleMaterialProfiles.members("Flour")) {
                FoodMaterialItems.resolve(flour.materialId(), "dust", 1).ifPresent(dust -> {
                    RecipeId id = sourceId("mixer", 322,
                        event.name() + "_" + flour.materialId().toString().replace(':', '_'), input);
                    recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
                        List.of(ingredient(input, 1), ingredient(dust, 1)),
                        List.of(item("gt6modern:standalone_multi_item_food_32003", 1)), List.of(10000),
                        List.of(), List.of(), 16, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
                        new RecipeFlags(false, true, true)));
                    sources.put(id, source(322, 24, "328b184f9915f14c", "RM.Mixer.addRecipe2"));
                });
            }
        });
        registry.listen("f05_food_l155_chocolate_raisins", List.of("foodRaisins"), event -> {
            var input = event.stack();
            RecipeId id = sourceId("bath", 155, event.name(), input);
            recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.BATH,
                List.of(ingredient(input, 1)), List.of(item("gt6modern:standalone_multi_item_food_72", 1)),
                List.of(10000), List.of(materialFluidFraction("molten_chocolate", "chocolate", 1, 4)), List.of(), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
                new RecipeFlags(false, true, true)));
            sources.put(id, source(155, 24, "5b9ae84f71c18d7b", "RM.Bath.addRecipe1"));
        });
        appendIceCream(registry, recipes, sources, 156, "8880bae0aa8787f1", "foodRaisins", 1, 13002, 1, false);
        appendIceCream(registry, recipes, sources, 189, "7a7437577c6da10c", "foodCaramel", 1, 13006, 1, false);
        appendIceCream(registry, recipes, sources, 231, "db66291f6f40c0ea", "foodBaconcooked", 1, 13021, 1, true);
        appendIceCream(registry, recipes, sources, 245, "beab92e8d502311b", "foodChum", 4, 13029, 4, true);
        registry.listen("f05_food_l247_chum_stick", List.of("foodChum"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
            for (var wood : RuleMaterialProfiles.members("Wood")) {
                FoodMaterialItems.resolve(wood.materialId(), "stick", 1).ifPresent(stick -> {
                    RecipeId id = sourceId("boxinator", 247,
                        event.name() + "_" + wood.materialId().toString().replace(':', '_'), input);
                    recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.BOXINATOR,
                        List.of(ingredient(input, 1), ingredient(stick, 1)),
                        List.of(item("gt6modern:standalone_multi_item_food_10010", 1)), List.of(10000),
                        List.of(), List.of(), 16, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
                        new RecipeFlags(false, true, true)));
                    sources.put(id, source(247, 24, "9c1290d1edf42d61", "RM.Boxinator.addRecipe2"));
                });
            }
        });
        appendComb(registry, recipes, sources, "materialHoneycomb", true);
        appendComb(registry, recipes, sources, "materialWaxcomb", false);
        registry.listen("f05_food_l519_mushroom_soup", List.of("listAllmushroom"), event -> {
            var input = event.stack();
            if (input.itemId().equals(NamespacedId.parse("minecraft:brown_mushroom"))) return;
            RecipeId id = sourceId("mixer", 519, event.name(), input);
            recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
                List.of(ingredient(input, 1), ingredient(item("minecraft:brown_mushroom", 1), 1)),
                List.of(), List.of(), List.of(),
                List.of(new FluidVolume(FluidId.gt6Modern("mushroomsoup"), 1000)), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
                new RecipeFlags(false, true, true)));
            sources.put(id, source(519, "8a0d673fd8acd6a0", "RM.Mixer.addRecipe2"));
        });
        registry.listen("f05_food_l412_fish_oil", List.of("listAllfishraw"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))
                    || !ingredable(input)
                    || FoodFishComposition.vanilla().containsKey(input.itemId())
                    || input.materialForm().map(variant -> {
                        String material = variant.materialId().toString();
                        return material.equals("gt6modern:tofu") || material.equals("gt6modern:soylent_green");
                    }).orElse(false)) return;
            var output = RecipeMaterialOutputs.dust(org.gt6modern.core.material.MaterialId.gt6Modern("fish_raw"),
                org.gt6modern.core.material.MaterialAmount.ONE_WHOLE, FoodMaterialItems::resolve).orElseThrow();
            for (boolean juicer : List.of(false, true)) {
                int line = juicer ? 413 : 412;
                RecipeId id = sourceId(juicer ? "juicer" : "squeezer", line, event.name(), input);
                recipes.put(id, new UniversalProcessingRecipe(id,
                    juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER,
                    List.of(ingredient(input, 1)), List.of(output), List.of(10000), List.of(),
                    List.of(new FluidVolume(FluidId.gt6Modern("fish_oil"), juicer ? 500 : 1000)), 32,
                    new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
                    new RecipeFlags(false, true, true)));
                sources.put(id, source(line, 16, juicer ? "f341e980e678210d" : "b06114b1808641b9",
                    juicer ? "RM.Juicer.addRecipe1" : "RM.Squeezer.addRecipe1"));
            }
        });
        registry.listen("f05_food_l354_raw_meat", List.of("listAllmeatraw", "foodScrapmeat"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))
                    || input.tags().contains(FoodCropRuleCatalog.tag("listAllfishraw"))
                    || !ingredable(input) || input.materialForm().isPresent()) return;
            var composition = FoodRawItemComposition.vanillaMeat(input.itemId());
            if (composition.isPresent()) {
                appendSpoilage(recipes, sources, input, event.name(), 357, "8a5f8679e5467b65");
                appendCompositionDust(recipes, sources, input, event.name(), 364,
                    composition.orElseThrow().material(), composition.orElseThrow().amount(),
                    "03692cc6e8fcc037");
            } else {
                appendSpoilage(recipes, sources, input, event.name(), 354, "e71ceeddfc782b70");
                appendFallbackDust(recipes, sources, input, event.name(), 355, "meat_raw", "dd65cea819025c58");
            }
        });
        registry.listen("f05_food_l376_raw_fish_mortar", List.of("listAllfishraw"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))
                    || !ingredable(input) || input.materialForm().isPresent()) return;
            var composition = FoodFishComposition.vanilla().get(input.itemId());
            if (composition == null) {
                appendFallbackDust(recipes, sources, input, event.name(), 376, "fish_raw", "252c07fbcd6a8f0a");
            } else {
                var solid = FoodRawItemComposition.fishMeat(composition);
                appendCompositionDust(recipes, sources, input, event.name(), 384,
                    solid.material(), solid.amount(), "dba6206f9e5ac47a");
            }
        });
        registry.listen("f05_food_l430_barbecue_rib", List.of("listAllribcooked"), event -> {
            var input = event.stack();
            if (input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
            RecipeId id = sourceId("bath", 430, event.name(), input);
            recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.BATH,
                List.of(ingredient(input, 1)), List.of(item("gt6modern:standalone_multi_item_food_1202", 1)),
                List.of(10000), List.of(new FluidVolume(FluidId.gt6Modern("bbqsauce"), 250)), List.of(), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
                new RecipeFlags(false, true, true)));
            sources.put(id, source(430, 16, "07aa85bdb2753a8b", "RM.Bath.addRecipe1"));
        });
        registry.listen("f05_food_l523_peat_resin", List.of("listAllpropolis", "itemResin"), event -> {
            var binder = event.stack();
            for (var ash : RuleMaterialProfiles.members("Ash")) {
                addPeatResin(recipes, sources, binder, event.name(), ash.materialId(), true);
                addPeatResin(recipes, sources, binder, event.name(), ash.materialId(), false);
            }
        });
        registry.listen("f05_food_l529_peat_tar", List.of("itemTar"), event -> {
            if (!ingredable(event.stack())) return;
            addPeatTar(recipes, sources, event.stack(), event.name(), true);
            addPeatTar(recipes, sources, event.stack(), event.name(), false);
        });
        registry.listen("f05_food_l541_honeydew_drop", List.of("dropHoneydew"), event -> {
            if (!ingredable(event.stack())) return;
            appendBeeExtraction(recipes, sources, event.stack(), event.name(),
                541, StarterRecipeMaps.SQUEEZER, "honeydew", "581eea28c06dad92");
            appendBeeExtraction(recipes, sources, event.stack(), event.name(),
                542, StarterRecipeMaps.JUICER, "honeydew", "3a4aeb076da6623b");
        });
        registry.listen("f05_food_l536_honey_drop", List.of("dropHoney"), event -> {
            var input = event.stack();
            if (!ingredable(input)) return;
            appendBeeExtraction(recipes, sources, input, event.name(),
                536, StarterRecipeMaps.SQUEEZER, "for_honey", "7faa0313a56bbec2");
            appendBeeExtraction(recipes, sources, input, event.name(),
                537, StarterRecipeMaps.JUICER, "for_honey", "82fc4ad7c3c7ac8b");
        });
        registry.listen("f05_food_l546_royal_jelly_drop", List.of("dropRoyalJelly"), event -> {
            var input = event.stack();
            if (!ingredable(input)) return;
            RecipeId mixerId = sourceId("mixer", 546, event.name(), input);
            recipes.put(mixerId, new UniversalProcessingRecipe(mixerId, StarterRecipeMaps.MIXER,
                List.of(ingredient(input, 1)), List.of(), List.of(),
                List.of(new FluidVolume(FluidId.gt6Modern("honeydew"), 200)),
                List.of(new FluidVolume(FluidId.gt6Modern("potion_ambrosia"), 400)), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
                new RecipeFlags(false, true, true)));
            sources.put(mixerId, source(546, 20, "1c13541ce6595593", "RM.Mixer.addRecipe1"));
            appendBeeExtraction(recipes, sources, input, event.name(),
                547, StarterRecipeMaps.SQUEEZER, "royaljelly", "431d5d6afe1ed7f0");
            appendBeeExtraction(recipes, sources, input, event.name(),
                548, StarterRecipeMaps.JUICER, "royaljelly", "a03e92ab5fb4f8b5");
        });
        FoodSlicingRuleCatalog.append("Food", registrations, recipes, sources);
        FoodDoughRuleCatalog.append(registrations, recipes, sources);
        FoodPairedItemRuleCatalog.append("Food", registrations, recipes, sources);
        FoodIngredientMillingRuleCatalog.append(registrations, recipes, sources);
        return new Expansion(List.copyOf(recipes.values()), java.util.Collections.unmodifiableMap(sources));
    }

    private static void appendIceCream(OreDictionaryRuleRegistry registry,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources,
            int line, String hash, String name, int baseCount, int output, int outputCount,
            boolean excludesMeatSubstitute) {
        registry.listen("f05_food_l" + line + "_ice_cream", List.of(name), event -> {
            var input = event.stack();
            if (excludesMeatSubstitute
                    && input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
            RecipeId id = sourceId("mixer", line, event.name(), input);
            recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
                List.of(ingredient(item("gt6modern:standalone_multi_item_food_13000", baseCount), baseCount),
                    ingredient(input, 1)),
                List.of(item("gt6modern:standalone_multi_item_food_" + output, outputCount)),
                List.of(10000), List.of(), List.of(), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
                new RecipeFlags(false, true, true)));
            sources.put(id, source(line, hash, "RM.Mixer.addRecipe2"));
        });
    }

    private static void appendComb(OreDictionaryRuleRegistry registry,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources,
            String sourceName, boolean honey) {
        registry.listen("f05_food_" + sourceName, List.of(sourceName), event -> {
            var input = event.stack();
            var wax = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern("wax_bee"),
                "dust", 1).orElseThrow();
            var maps = List.of(StarterRecipeMaps.CENTRIFUGE, StarterRecipeMaps.SQUEEZER,
                StarterRecipeMaps.JUICER, StarterRecipeMaps.MORTAR);
            String[] names = {"centrifuge", "squeezer", "juicer", "mortar"};
            String[] hashes = honey
                ? new String[] {"c5a8846399b41263", "4a433310e88662b0", "dbc34ef33727ba0b", "630869967e0994ee"}
                : new String[] {"4d47f8e6edda54a6", "a9b29b8a86f104b6", "55ab92c632094d5d", "de192636c1499ae6"};
            for (int index = 0; index < maps.size(); index++) {
                int line = (honey ? 264 : 271) + index;
                RecipeId id = sourceId(names[index], line, event.name(), input);
                var fluids = honey && !maps.get(index).equals(StarterRecipeMaps.MORTAR)
                    ? List.of(new FluidVolume(FluidId.gt6Modern("for_honey"), 90)) : List.<FluidVolume>of();
                var energy = maps.get(index).equals(StarterRecipeMaps.CENTRIFUGE)
                    ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
                recipes.put(id, new UniversalProcessingRecipe(id, maps.get(index),
                    List.of(ingredient(input, 1)), List.of(wax), List.of(10000), List.of(), fluids, 64,
                    new EnergyRequirement(energy, 16), 0, new RecipeFlags(false, true, true)));
                String owner = names[index].substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                    + names[index].substring(1);
                sources.put(id, source(line, 24, hashes[index], "RM." + owner + ".addRecipe1"));
            }
        });
    }

    private static void appendFallbackDust(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String sourceName,
            int line, String material, String hash) {
        var output = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern(material),
            "dust", 1).orElseThrow();
        RecipeId id = sourceId("mortar", line, sourceName, input);
        recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MORTAR,
            List.of(ingredient(input, 1)), List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true)));
        sources.put(id, source(line, 14, hash, "RM.Mortar.addRecipe1"));
    }

    private static void appendCompositionDust(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String sourceName,
            int line, org.gt6modern.core.material.MaterialId material,
            org.gt6modern.core.material.MaterialAmount amount, String hash) {
        var output = RecipeMaterialOutputs.dust(material, amount, FoodMaterialItems::resolve).orElseThrow();
        RecipeId id = sourceId("mortar", line, sourceName, input);
        recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MORTAR,
            List.of(ingredient(input, 1)), List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true)));
        sources.put(id, source(line, 31, hash, "RM.Mortar.addRecipe1"));
    }

    private static void appendSpoilage(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String sourceName,
            int line, String hash) {
        RecipeId id = sourceId("fermenter", line, sourceName, input);
        recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.FERMENTER,
            List.of(ingredient(input, 1)), List.of(item("minecraft:rotten_flesh", 1)), List.of(10000),
            List.of(), List.of(), 288, new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0,
            new RecipeFlags(false, true, true)));
        sources.put(id, source(line, 17, hash, "RM.Fermenter.addRecipe1"));
    }

    public static NamespacedId nonIngredableTag() {
        return NON_INGREDABLE;
    }

    private static boolean ingredable(RecipeItemStack input) {
        return !input.tags().contains(NON_INGREDABLE);
    }

    private static void addPeatResin(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack binder, String sourceName,
            org.gt6modern.core.material.MaterialId ash, boolean ingot) {
        int line = ingot ? 523 : 524;
        var peat = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern("peat"),
            ingot ? "ingot" : "dust", ingot ? 2 : 1).orElseThrow();
        var ashDust = FoodMaterialItems.resolve(ash, "dust", ingot ? 2 : 1).orElseThrow();
        var output = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern("peat_bituminous"),
            ingot ? "ingot_double" : "dust", 1).orElseThrow();
        RecipeId id = sourceId("mixer", line,
            sourceName + "_" + ash.toString().replace(':', '_'), binder);
        recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
            List.of(ingredient(peat, peat.itemCount()), ingredient(ashDust, ashDust.itemCount()), ingredient(binder, 1)),
            List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            new RecipeFlags(false, true, true)));
        sources.put(id, source(line, 20, ingot ? "05910f6f02ef602a" : "0a325ce8598f9ee2",
            "RM.Mixer.addRecipeX"));
    }

    private static void addPeatTar(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack tar, String sourceName, boolean ingot) {
        int line = ingot ? 529 : 530;
        var peat = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern("peat"),
            ingot ? "ingot" : "dust", 1).orElseThrow();
        var output = FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern("peat_bituminous"),
            ingot ? "ingot_double" : "dust", ingot ? 1 : 2).orElseThrow();
        RecipeId id = sourceId("mixer", line, sourceName, tar);
        recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
            List.of(ingredient(peat, 1), ingredient(tar, 1)), List.of(output), List.of(10000),
            List.of(), List.of(), 16, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            new RecipeFlags(false, true, true)));
        sources.put(id, source(line, 20, ingot ? "6e9f2429926bdd3d" : "c328a68c0b627271",
            "RM.Mixer.addRecipe2"));
    }

    private static void appendBeeExtraction(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String sourceName,
            int line, RecipeMapId map, String fluid, String hash) {
        String mapName = map.equals(StarterRecipeMaps.SQUEEZER) ? "squeezer" : "juicer";
        RecipeId id = sourceId(mapName, line, sourceName, input);
        recipes.put(id, new UniversalProcessingRecipe(id, map,
            List.of(ingredient(input, 1)), List.of(), List.of(), List.of(),
            List.of(new FluidVolume(FluidId.gt6Modern(fluid), 100)), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true)));
        String owner = mapName.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + mapName.substring(1);
        sources.put(id, source(line, 20, hash, "RM." + owner + ".addRecipe1"));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack, long count) {
        return new RecipeIngredient(FoodMaterialItems.selector(stack), count);
    }

    private static FluidVolume materialFluidFraction(String fluidPath, String materialPath,
            long numerator, long denominator) {
        var entry = CompleteFluidCatalog.loadDefault().get(FluidId.gt6Modern(fluidPath)).orElseThrow();
        String expectedMaterial = "gt6modern:" + materialPath;
        if (!entry.materialId().equals(expectedMaterial)) {
            throw new IllegalStateException("Fluid " + entry.id() + " is not associated with " + expectedMaterial);
        }
        long scaled = Math.multiplyExact(entry.amountPerMaterialUnitMb(), numerator);
        if (denominator <= 0 || scaled % denominator != 0) {
            throw new IllegalArgumentException("Material fluid fraction is not exactly representable");
        }
        return new FluidVolume(entry.id(), scaled / denominator);
    }

    private static RecipeId sourceId(String map, int line, String name, RecipeItemStack input) {
        String identity = input.itemId().toString().replace(':', '_')
            + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                new java.util.TreeMap<>(input.components()).toString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        return RecipeId.gt6Modern(map + "/f05_food_l" + line + "_"
            + FoodCropRuleCatalog.tag(name).path().replace('/', '_') + "_" + identity);
    }

    private static FoodRecipeSource source(int line, String hash, String symbol) {
        return source(line, line == 189 ? 12 : line == 519 ? 20 : 24, hash, symbol);
    }

    private static FoodRecipeSource source(int line, int column, String hash, String symbol) {
        String operation = symbol.substring(symbol.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
        return new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
            + line + "-c" + column + "-" + operation + "-" + hash,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
            Integer.toString(line), symbol, FoodRecipeSource.PINNED_COMMIT);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
