// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialCatalog;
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
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Source-projected machine recipes from the pinned vanilla loader. */
public final class VanillaFixedMachineRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Vanilla.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    public static final String RESOURCE = "/org/gt6modern/core/recipe/rule/generated/vanilla-fixed-machine-rules.tsv";
    public static final String BIOMASS_RESOURCE =
        "/org/gt6modern/core/recipe/rule/generated/vanilla-biomass-reviewed.tsv";
    public static final Set<Integer> OWNED_SOURCE_LINES = ownedSourceLines();
    /** Pinned helpers only target absent IC2/TE/Railcraft APIs; they emit no internal GT6 recipe. */
    public static final Set<Integer> CONDITIONAL_EXTERNAL_SOURCE_LINES = Set.of(
        429, 430, 436, 437, 443, 444, 450, 451, 457, 458,
        712, 713, 714, 930, 931, 932,
        913, 914, 915, 916, 917, 918, 919, 920, 921, 922, 923, 924, 925, 926, 927,
        934);
    /** Legacy double-slab item/meta carriers have no reachable modern inventory producer. */
    public static final Set<Integer> DEPRECATED_CARRIER_SOURCE_LINES = Set.of(
        534, 557, 561, 566, 571, 591, 592);
    /** Source-gated recipe whose optional volcanic-lava fluid is absent from the modern catalog. */
    public static final Set<Integer> UNAVAILABLE_FLUID_SOURCE_LINES = Set.of(884);
    /** Witchery item-list inputs are source-gated and have no modern carrier. */
    public static final Set<Integer> UNAVAILABLE_EXTERNAL_ITEM_SOURCE_LINES = Set.of(679, 685, 698);
    public static final Set<Integer> REACHABLE_SOURCE_LINES = reviewedSourceLines();

    private VanillaFixedMachineRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() { return Holder.ALL; }

    private static final class Holder {
        private static final List<UniversalProcessingRecipe> ALL = load();
    }

    private static Set<Integer> reviewedSourceLines() {
        var input = VanillaFixedMachineRuleDefinitions.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing source-projected vanilla machine rules: " + RESOURCE);
        var result = new java.util.LinkedHashSet<Integer>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) throw new IllegalStateException("Unsupported vanilla machine schema");
            String row;
            while ((row = reader.readLine()) != null) if (!row.isBlank()) {
                result.add(Integer.parseInt(row.substring(0, row.indexOf('\t'))));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot inspect vanilla machine rule identities", exception);
        }
        result.addAll(reviewedBiomassSourceLines());
        return Set.copyOf(result);
    }

    private static Set<Integer> reviewedBiomassSourceLines() {
        var input = VanillaFixedMachineRuleDefinitions.class.getResourceAsStream(BIOMASS_RESOURCE);
        if (input == null) throw new IllegalStateException("Missing reviewed vanilla biomass rules: " + BIOMASS_RESOURCE);
        var result = new java.util.LinkedHashSet<Integer>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.startsWith("SOURCE\t")) result.add(Integer.parseInt(row.split("\t", -1)[1]));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot inspect vanilla biomass identities", exception);
        }
        return Set.copyOf(result);
    }

    private static List<UniversalProcessingRecipe> load() {
        var input = VanillaFixedMachineRuleDefinitions.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing source-projected vanilla machine rules: " + RESOURCE);
        var result = new ArrayList<UniversalProcessingRecipe>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) throw new IllegalStateException("Unsupported vanilla machine schema");
            var rows = new ArrayList<String>();
            String row;
            while ((row = reader.readLine()) != null) if (!row.isBlank()) rows.add(row);
            var ordinaryCounts = new java.util.HashMap<String, Integer>();
            var sawingCounts = new java.util.HashMap<Integer, Integer>();
            for (String reviewed : rows) {
                String[] fields = reviewed.split("\t", -1);
                if (fields.length == 6 || fields.length == 7) {
                    ordinaryCounts.merge(fields[0] + "/" + fields[1], 1, Integer::sum);
                }
                if (fields.length == 10 && fields[1].equals("sawing"))
                    sawingCounts.merge(Integer.parseInt(fields[0]), 1, Integer::sum);
            }
            for (String reviewed : rows) {
                String[] fields = reviewed.split("\t", -1);
                if (fields.length == 10 && fields[1].equals("sawing")) {
                    expandSawing(result, fields, sawingCounts.getOrDefault(Integer.parseInt(fields[0]), 1) > 1);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("pressurewash")) {
                    expandPressureWash(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("freezer_water")) {
                    expandFreezerWater(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("fluid_recipe")) {
                    addFluidRecipe(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("material_group")) {
                    expandMaterialGroup(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("water_recipe")) {
                    expandWaterRecipe(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("dye_bath")) {
                    expandDyeBath(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("colored_bleach")) {
                    expandColoredBleach(result, fields);
                    continue;
                }
                if (fields.length == 10 && fields[1].equals("material_sawing")) {
                    expandMaterialSawing(result, fields);
                    continue;
                }
                if (fields.length == 11) {
                    addItemFluidRecipe(result, fields);
                    continue;
                }
                if (fields.length != 6 && fields.length != 7) throw new IllegalStateException("Malformed vanilla machine row: " + reviewed);
                int line = Integer.parseInt(fields[0]);
                RecipeMapId map = RecipeMapId.gt6Modern(fields[1]);
                String key = fields[0] + "/" + fields[1];
                String suffix = ordinaryCounts.getOrDefault(key, 0) > 1
                    ? "/" + stableCarrierSuffix(fields[2]) : "";
                result.add(new UniversalProcessingRecipe(
                    RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/%s%s".formatted(line, fields[1], suffix)), map,
                    ingredients(fields[2]), stacks(fields[3]), chances(fields[3]), List.of(), List.of(),
                    Long.parseLong(fields[5]), new EnergyRequirement(energyType(map),
                    Long.parseLong(fields[4])), 0, new RecipeFlags(false, true, true),
                    fields.length == 7 ? Integer.parseInt(fields[6]) : 0));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read vanilla machine rules", exception);
        }
        loadBiomass(result);
        return List.copyOf(result);
    }

    private static String stableCarrierSuffix(String itemInputs) {
        String token = itemInputs.substring(0, itemInputs.indexOf(';') < 0
            ? itemInputs.length() : itemInputs.indexOf(';'));
        int count = token.lastIndexOf('*');
        if (count >= 0) token = token.substring(0, count);
        return token.replaceFirst("^[!@]+", "").replaceAll("[^A-Za-z0-9]+", "_")
            .replaceAll("^_+|_+$", "").toLowerCase(java.util.Locale.ROOT);
    }

    private static void loadBiomass(List<UniversalProcessingRecipe> result) {
        var input = VanillaFixedMachineRuleDefinitions.class.getResourceAsStream(BIOMASS_RESOURCE);
        if (input == null) throw new IllegalStateException("Missing reviewed vanilla biomass rules: " + BIOMASS_RESOURCE);
        var sources = new ArrayList<BiomassSource>();
        var routes = new java.util.LinkedHashMap<String, List<BiomassRoute>>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.isBlank() || row.startsWith("#")) continue;
                String[] fields = row.split("\t", -1);
                if (fields.length != 18) throw new IllegalStateException("Malformed vanilla biomass row: " + row);
                if (fields[0].equals("SOURCE")) {
                    sources.add(new BiomassSource(Integer.parseInt(fields[1]), fields[7], fields[9],
                        List.of(fields[5].split("\\|", -1))));
                } else if (fields[0].equals("ROUTE")) {
                    routes.computeIfAbsent(fields[9], ignored -> new ArrayList<>()).add(new BiomassRoute(
                        fields[10], RecipeMapId.gt6Modern(fields[11]), Long.parseLong(fields[12]),
                        Long.parseLong(fields[13]), exactFluid(fields[15]), exactFluid(fields[16]),
                        Integer.parseInt(fields[17])));
                } else {
                    throw new IllegalStateException("Unknown vanilla biomass record: " + fields[0]);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read vanilla biomass rules", exception);
        }
        for (var source : sources) for (String alternative : source.alternatives()) {
            var itemInputs = ingredients(alternative);
            var itemSelector = (RecipeItemSelector.Item) itemInputs.getFirst().selector();
            String carrier = itemSelector.itemId().toString().replace(':', '_');
            for (var route : routes.getOrDefault(source.profile(), List.of())) {
                result.add(new UniversalProcessingRecipe(
                    RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/fermenter/%s/%s/%s".formatted(
                        source.line(), source.variant(), carrier, route.key())), route.map(),
                    itemInputs, List.of(), List.of(), List.of(route.fluidInput()),
                    List.of(route.fluidOutput()), route.duration(),
                    new EnergyRequirement(StarterEnergyTypes.HEAT, route.rate()), 0,
                    new RecipeFlags(false, true, true), route.selector()));
            }
        }
    }

    private static FluidVolume exactFluid(String token) {
        int split = token.lastIndexOf('*');
        return new FluidVolume(FluidId.parse(token.substring(0, split)),
            Long.parseLong(token.substring(split + 1)));
    }

    private record BiomassSource(int line, String variant, String profile, List<String> alternatives) {}
    private record BiomassRoute(String key, RecipeMapId map, long rate, long duration,
                                FluidVolume fluidInput, FluidVolume fluidOutput, int selector) {}

    private static void expandSawing(List<UniversalProcessingRecipe> result, String[] fields, boolean repeatedSource) {
        int line = Integer.parseInt(fields[0]);
        long rate = Long.parseLong(fields[4]);
        long duration = Long.parseLong(fields[5]);
        long lubricant = Long.parseLong(fields[9]);
        var fluids = CompleteFluidCatalog.loadDefault();
        var variants = new ArrayList<SawFluid>();
        variants.add(new SawFluid("water", org.gt6modern.core.fluid.StarterFluids.WATER, 4));
        variants.add(new SawFluid("spectral_dew", requireFluid(fluids, "spectral_dew"), 4));
        variants.add(new SawFluid("mineral_water", requireFluid(fluids, "potion.mineralwater"), 4));
        variants.add(new SawFluid("distilled_water", requireFluid(fluids, "ic2distilledwater"), 3));
        if (!fields[8].equals("food")) variants.add(new SawFluid("lubricant", requireFluid(fluids, "lubricant"), 1));
        var itemInputs = ingredients(fields[2]);
        String carrier = repeatedSource ? "/" + ((RecipeItemSelector.Item) itemInputs.getFirst().selector())
            .itemId().toString().replace(':', '_') : "";
        for (var variant : variants) {
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/cutter/%s%s".formatted(line, variant.key(), carrier)),
                RecipeMapId.gt6Modern("cutter"), itemInputs, stacks(fields[3]), chances(fields[3]),
                List.of(new FluidVolume(variant.id(), lubricant * variant.multiplier())), List.of(),
                duration * variant.multiplier(), new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, rate),
                0, new RecipeFlags(false, true, true), 0));
        }
    }

    private static void expandPressureWash(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        long amount = Long.parseLong(fields[9]);
        var fluids = CompleteFluidCatalog.loadDefault();
        var variants = List.of(
            new SawFluid("water", org.gt6modern.core.fluid.StarterFluids.WATER, 1),
            new SawFluid("mineral_water", requireFluid(fluids, "potion.mineralwater"), 1),
            new SawFluid("distilled_water", requireFluid(fluids, "ic2distilledwater"), 1),
            new SawFluid("spectral_dew", requireFluid(fluids, "spectral_dew"), 1));
        for (var variant : variants) {
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/pressure_washer/%s".formatted(line, variant.key())),
                RecipeMapId.gt6Modern("pressure_washer"), ingredients(fields[2]), stacks(fields[3]), chances(fields[3]),
                List.of(new FluidVolume(variant.id(), amount)), List.of(), Long.parseLong(fields[5]),
                new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, Long.parseLong(fields[4])),
                0, new RecipeFlags(false, true, true), 0));
        }
    }

    private static void expandFreezerWater(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        var fluids = CompleteFluidCatalog.loadDefault();
        var variants = List.of(
            new SawFluid("water", org.gt6modern.core.fluid.StarterFluids.WATER, 1),
            new SawFluid("mineral_water", requireFluid(fluids, "potion.mineralwater"), 1),
            new SawFluid("distilled_water", requireFluid(fluids, "ic2distilledwater"), 1),
            new SawFluid("spectral_dew", requireFluid(fluids, "spectral_dew"), 4));
        for (var variant : variants) {
            var fluidOutputs = fields[7].equals("-") ? List.<FluidVolume>of()
                : List.of(new FluidVolume(requireFluid(fluids, fields[7].split("\\*")[0]),
                    Long.parseLong(fields[7].split("\\*")[1])));
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/freezer/%s".formatted(line, variant.key())),
                RecipeMapId.gt6Modern("freezer"), List.of(), stacks(fields[3]), chances(fields[3]),
                List.of(new FluidVolume(variant.id(), Long.parseLong(fields[6]))), fluidOutputs,
                Long.parseLong(fields[5]) * variant.multiplier(),
                new EnergyRequirement(EnergyTypeId.gt6Modern("cryo"), Long.parseLong(fields[4])), 0,
                new RecipeFlags(false, true, true), Integer.parseInt(fields[8])));
        }
    }

    private static void addFluidRecipe(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        RecipeMapId map = RecipeMapId.gt6Modern(fields[9]);
        result.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/%s".formatted(line, fields[9])), map,
            ingredients(fields[2]), stacks(fields[3]), chances(fields[3]), fluidVolumes(fields[6]),
            fluidVolumes(fields[7]), Long.parseLong(fields[5]), new EnergyRequirement(energyType(map),
                Long.parseLong(fields[4])), 0, new RecipeFlags(false, true, true), Integer.parseInt(fields[8])));
    }

    private static void addItemFluidRecipe(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        RecipeMapId map = RecipeMapId.gt6Modern(fields[1]);
        var outputs = stacks(fields[3]);
        result.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/%s/%s".formatted(line, fields[1], fields[9])), map,
            ingredients(fields[2]), outputs,
            outputs.isEmpty() ? List.of() : List.of(Integer.parseInt(fields[10])),
            fluidVolumes(fields[6]), fluidVolumes(fields[7]), Long.parseLong(fields[5]),
            new EnergyRequirement(energyType(map), Long.parseLong(fields[4])), 0,
            new RecipeFlags(false, true, true), Integer.parseInt(fields[8])));
    }

    private static void expandMaterialGroup(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        RecipeMapId map = RecipeMapId.gt6Modern(fields[9]);
        String[] selectorSpec = fields[8].split("#", 2);
        int selector = selectorSpec.length == 2 ? Integer.parseInt(selectorSpec[1]) : 0;
        String[] groupSpec = selectorSpec[0].split("!", 2);
        String excluded = groupSpec.length == 2 ? groupSpec[1].toLowerCase(java.util.Locale.ROOT) : "";
        for (var member : RuleMaterialProfiles.members(groupSpec[0])) {
            if (member.materialId().value().path().equals(excluded)) continue;
            var inputs = boundStacks(fields[2], member.materialId());
            var outputs = boundStacks(fields[3], member.materialId());
            if (inputs.isEmpty() || outputs.isEmpty()) continue;
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/%s/%s".formatted(line, fields[9], member.materialId().value().path())),
                map, inputs.stream().map(stack -> new RecipeIngredient(
                    new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount())).toList(),
                outputs, outputs.stream().map(ignored -> 10000).toList(), List.of(), List.of(),
                Long.parseLong(fields[5]), new EnergyRequirement(energyType(map), Long.parseLong(fields[4])),
                0, new RecipeFlags(false, true, true), selector));
        }
    }

    private static void expandMaterialSawing(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        long lubricant = Long.parseLong(fields[9]);
        var fluids = CompleteFluidCatalog.loadDefault();
        var variants = List.of(
            new SawFluid("water", org.gt6modern.core.fluid.StarterFluids.WATER, 4),
            new SawFluid("spectral_dew", requireFluid(fluids, "spectral_dew"), 4),
            new SawFluid("mineral_water", requireFluid(fluids, "potion.mineralwater"), 4),
            new SawFluid("distilled_water", requireFluid(fluids, "ic2distilledwater"), 3),
            new SawFluid("lubricant", requireFluid(fluids, "lubricant"), 1));
        for (var member : RuleMaterialProfiles.members(fields[8])) for (var variant : variants) {
            var inputs = boundStacks(fields[2], member.materialId());
            var outputs = boundStacks(fields[3], member.materialId());
            if (inputs.isEmpty() || outputs.isEmpty()) continue;
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/cutter/%s/%s".formatted(
                    line, member.materialId().value().path(), variant.key())), RecipeMapId.gt6Modern("cutter"),
                inputs.stream().map(stack -> new RecipeIngredient(
                    new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount())).toList(),
                outputs, outputs.stream().map(ignored -> 10000).toList(),
                List.of(new FluidVolume(variant.id(), lubricant * variant.multiplier())), List.of(),
                Long.parseLong(fields[5]) * variant.multiplier(),
                new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, Long.parseLong(fields[4])),
                0, new RecipeFlags(false, true, true), 0));
        }
    }

    private static void expandWaterRecipe(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        RecipeMapId map = RecipeMapId.gt6Modern(fields[9]);
        String[] amounts = fields[8].split(",", -1);
        long ordinaryAmount = Long.parseLong(amounts[0]);
        long distilledAmount = Long.parseLong(amounts.length == 1 ? amounts[0] : amounts[1]);
        var fluids = CompleteFluidCatalog.loadDefault();
        var variants = List.of(
            new SawFluid("water", org.gt6modern.core.fluid.StarterFluids.WATER, 1),
            new SawFluid("mineral_water", requireFluid(fluids, "potion.mineralwater"), 1),
            new SawFluid("distilled_water", requireFluid(fluids, "ic2distilledwater"), 1),
            new SawFluid("spectral_dew", requireFluid(fluids, "spectral_dew"), 1));
        for (var variant : variants) {
            var fluidInputs = new ArrayList<FluidVolume>();
            fluidInputs.add(new FluidVolume(variant.id(),
                variant.key().equals("distilled_water") ? distilledAmount : ordinaryAmount));
            fluidInputs.addAll(fluidVolumes(fields[6]));
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/%s/%s".formatted(line, fields[9], variant.key())),
                map, ingredients(fields[2]), stacks(fields[3]), chances(fields[3]), List.copyOf(fluidInputs),
                fluidVolumes(fields[7]), Long.parseLong(fields[5]),
                new EnergyRequirement(energyType(map), Long.parseLong(fields[4])), 0,
                new RecipeFlags(false, true, true), 0));
        }
    }

    private static void expandDyeBath(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        String[] spec = fields[8].split(":", -1);
        String kind = spec[0];
        long numerator = Long.parseLong(spec[1]);
        long divisor = Long.parseLong(spec[2]);
        int colors = Integer.parseInt(spec[3]);
        String[] names = {"black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray",
            "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
        var fluids = CompleteFluidCatalog.loadDefault();
        for (int color = 0; color < colors; color++) {
            String itemPath = switch (kind) {
                case "wool" -> names[color] + "_wool";
                case "carpet" -> names[color] + "_carpet";
                case "terracotta" -> names[color] + "_terracotta";
                case "glass" -> names[color] + "_stained_glass";
                case "glass_pane" -> names[color] + "_stained_glass_pane";
                default -> throw new IllegalStateException("Unknown vanilla dye-bath carrier: " + kind);
            };
            for (var source : LegacyDyeFluidRecipes.requiredSources(color)) {
                long scaled = Math.addExact(Math.multiplyExact(source.sourceAmountMb(), numerator), divisor - 1) / divisor;
                result.add(new UniversalProcessingRecipe(
                    RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/bath/%s/%s".formatted(
                        line, names[color], source.legacyName().replace('.', '_'))), RecipeMapId.gt6Modern("bath"),
                    ingredients(fields[2]), stacks("minecraft:" + itemPath + "*1"), List.of(10000),
                    List.of(new FluidVolume(requireFluid(fluids, source.legacyName()), scaled)), List.of(),
                    Long.parseLong(fields[5]), new EnergyRequirement(EnergyTypeId.gt6Modern("time"), 0),
                    0, new RecipeFlags(false, true, true), 0));
            }
        }
    }

    private static void expandColoredBleach(List<UniversalProcessingRecipe> result, String[] fields) {
        int line = Integer.parseInt(fields[0]);
        String[] spec = fields[8].split(":", -1);
        String kind = spec[0];
        int colors = Integer.parseInt(spec[1]);
        String[] names = {"black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray",
            "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
        for (int color = 0; color < colors; color++) {
            String itemPath = switch (kind) {
                case "wool" -> names[color] + "_wool";
                case "carpet" -> names[color] + "_carpet";
                case "terracotta" -> names[color] + "_terracotta";
                case "glass" -> names[color] + "_stained_glass";
                case "glass_pane" -> names[color] + "_stained_glass_pane";
                default -> throw new IllegalStateException("Unknown vanilla bleach carrier: " + kind);
            };
            result.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("f04/vanilla_fixed/source_%04d/bath/%s".formatted(line, names[color])),
                RecipeMapId.gt6Modern("bath"), ingredients("minecraft:" + itemPath + "*1"),
                stacks(fields[3]), chances(fields[3]), fluidVolumes(fields[6]), List.of(),
                Long.parseLong(fields[5]), new EnergyRequirement(EnergyTypeId.gt6Modern("time"), 0),
                0, new RecipeFlags(false, true, true), 0));
        }
    }

    private static List<RecipeItemStack> boundStacks(String field, org.gt6modern.core.material.MaterialId material) {
        var result = new ArrayList<RecipeItemStack>();
        for (String token : field.split(";")) {
            if (!token.contains("{M}")) {
                result.addAll(stacks(token));
                continue;
            }
            int split = token.lastIndexOf('*');
            String form = token.substring(0, split).replace("@{M}/", "");
            var resolved = resolvedFormStack(material, form, Long.parseLong(token.substring(split + 1)));
            if (resolved.isEmpty()) return List.of();
            result.add(resolved.orElseThrow());
        }
        return List.copyOf(result);
    }

    private static List<FluidVolume> fluidVolumes(String field) {
        if (field.equals("-")) return List.of();
        var catalog = CompleteFluidCatalog.loadDefault();
        var result = new ArrayList<FluidVolume>();
        for (String token : field.split(";")) {
            int split = token.lastIndexOf('*');
            result.add(new FluidVolume(requireFluid(catalog, token.substring(0, split)),
                Long.parseLong(token.substring(split + 1))));
        }
        return List.copyOf(result);
    }

    private static FluidId requireFluid(CompleteFluidCatalog catalog, String legacyName) {
        if (legacyName.equals("lava")) return FluidId.parse("minecraft:lava");
        return catalog.resolveLegacyName(legacyName).orElseThrow(
            () -> new IllegalStateException("Unavailable vanilla sawing fluid: " + legacyName)).id();
    }

    private record SawFluid(String key, FluidId id, int multiplier) {}

    private static List<RecipeIngredient> ingredients(String field) {
        if (field.equals("-")) return List.of();
        var result = new ArrayList<RecipeIngredient>();
        for (String token : field.split(";")) {
            int split = token.lastIndexOf('*');
            long declaredCount = Long.parseLong(token.substring(split + 1));
            String physical = token.substring(0, split) + "*" + Math.max(1, declaredCount);
            RecipeItemStack stack = stacks(physical).getFirst();
            result.add(new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()),
                declaredCount == 0 ? 0 : stack.itemCount()));
        }
        return List.copyOf(result);
    }

    private static EnergyTypeId energyType(RecipeMapId map) {
        String name = map.value().path();
        return switch (name) {
            case "compressor", "crusher", "hammer", "mortar", "chisel" -> StarterEnergyTypes.KINETIC_PUSH;
            case "centrifuge", "cutter", "lathe", "loom", "mixer", "pressure_washer",
                 "roll_bender", "sharpening", "shredder", "juicer", "squeezer" ->
                StarterEnergyTypes.KINETIC_ROTATION;
            case "extruder" -> StarterEnergyTypes.HEAT;
            case "freezer" -> EnergyTypeId.gt6Modern("cryo");
            case "boxinator", "unboxinator", "electrolyzer", "injector", "slicer" -> StarterEnergyTypes.ELECTRICITY;
            case "bath" -> EnergyTypeId.gt6Modern("time");
            default -> throw new IllegalStateException("Unbound vanilla machine recipe map: " + map);
        };
    }

    private static List<RecipeItemStack> stacks(String field) {
        var result = new ArrayList<RecipeItemStack>();
        if (field.equals("-")) return List.of();
        for (String token : field.split(";")) {
            int chance = token.lastIndexOf('@');
            if (chance > token.lastIndexOf('*')) token = token.substring(0, chance);
            int split = token.lastIndexOf('*');
            if (split < 1) throw new IllegalStateException("Malformed vanilla stack: " + token);
            long count = Long.parseLong(token.substring(split + 1));
            String identity = token.substring(0, split);
            if (identity.startsWith("!state:")) {
                String[] state = identity.substring(7).split("#", 2);
                Map<NamespacedId, String> components = Map.of(
                    NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"" + state[1] + "\"}");
                result.add(new RecipeItemStack(NamespacedId.parse(state[0]), count, Set.of(),
                    components, new RecipeComponentPatch(components, Set.of()), Optional.empty()));
            } else if (identity.startsWith("@")) {
                String[] form = identity.substring(1).split("/", 2);
                var material = MaterialCatalog.loadDefault().resolveLegacySymbol(form[0]).orElseThrow().id();
                result.add(resolvedFormStack(material, form[1], count).orElseThrow(
                    () -> new IllegalStateException("Unavailable vanilla machine form: " + identity)));
            } else {
                result.add(new RecipeItemStack(NamespacedId.parse(identity), count, Set.of(), Map.of(),
                    RecipeComponentPatch.EMPTY, Optional.empty()));
            }
        }
        return List.copyOf(result);
    }

    private static Optional<RecipeItemStack> resolvedFormStack(
        org.gt6modern.core.material.MaterialId material, String form, long count
    ) {
        var materials = MaterialCatalog.loadDefault();
        var blaze = materials.resolveLegacySymbol("MT.Blaze").orElseThrow().id();
        if (material.equals(blaze) && form.equals("dust_tiny")) return Optional.of(item("minecraft:blaze_powder", count));
        if (material.equals(blaze) && form.equals("dust")) return Optional.of(item("minecraft:blaze_powder", count * 9));
        if (material.equals(blaze) && form.equals("stick")) return Optional.of(item("minecraft:blaze_rod", count));
        if (material.equals(materials.resolveLegacySymbol("MT.Redstone").orElseThrow().id()) && form.equals("dust"))
            return Optional.of(item("minecraft:redstone", count));
        if (material.equals(materials.resolveLegacySymbol("MT.Gunpowder").orElseThrow().id()) && form.equals("dust"))
            return Optional.of(item("minecraft:gunpowder", count));
        if (material.equals(materials.resolveLegacySymbol("MT.Glowstone").orElseThrow().id()) && form.equals("dust"))
            return Optional.of(item("minecraft:glowstone_dust", count));
        if (material.equals(materials.resolveLegacySymbol("MT.Sugar").orElseThrow().id()) && form.equals("dust"))
            return Optional.of(item("minecraft:sugar", count));
        if (material.equals(materials.resolveLegacySymbol("MT.Bone").orElseThrow().id()) && form.equals("dust"))
            return Optional.of(item("minecraft:bone_meal", count));
        if (material.equals(materials.resolveLegacySymbol("MT.NetherQuartz").orElseThrow().id()) && form.equals("gem"))
            return Optional.of(item("minecraft:quartz", count));
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static List<Integer> chances(String outputs) {
        if (outputs.equals("-")) return List.of();
        var result = new ArrayList<Integer>();
        for (String token : outputs.split(";")) {
            int split = token.lastIndexOf('@');
            result.add(split > token.lastIndexOf('*') ? Integer.parseInt(token.substring(split + 1)) : 10000);
        }
        return List.copyOf(result);
    }

    private static Set<Integer> ownedSourceLines() {
        var result = new java.util.LinkedHashSet<Integer>();
        addRanges(result, 723,724,729,730,732,733,734,739,740,741,748,877,878,879,902,903,906,772,773,
            644,645,646,647,648,649,650,651,652,653,654,655,656,657,658,709,710,711,560,561,562,563,
            570,571,572,573,574,899,900,529,662,663,664,665,666,667,668,669,670,671,556,557,558,559,
            565,566,567,568,569,905,523,524,525,526,527,736,743,744,745,746,751,752,753,755,757,758,
            759,760,763,764,765,766,880,882,884,885,888,889,890,891,892,893,894,895,896,907,908,
            674,675,676,677,678,679,680,681,682,683,684,685,705,706,770,520,521,688,689,690,691,692,
            693,694,695,696,697,698,699,707,708,719,638,639,640,641,642);
        for (int i=802;i<=839;i++) result.add(i);
        for (int i=841;i<=874;i++) result.add(i);
        addRanges(result,936,937,938,939,940,941,942,943,944,945,946,947,948,949,950,951,952,953,954,
            955,957,958,959,960,418,419,420,421,576,712,713,714,930,931,932,913,914,915,916,917,
            918,919,920,921,922,923,924,925,926,927,578,579,152,153,154,967,968,969,971,972,973,934,
            583,584,587,588,531,532,533,534,535,536,537,538,539,540,541,542,543,544,545,546,547,548,
            549,550,551,552,553,554,965);
        for (int i=590;i<=621;i++) result.add(i);
        for (int i=424;i<=458;i++) result.add(i);
        return Set.copyOf(result);
    }

    private static void addRanges(Set<Integer> target, int... lines) {
        for (int line : lines) target.add(line);
    }
}

