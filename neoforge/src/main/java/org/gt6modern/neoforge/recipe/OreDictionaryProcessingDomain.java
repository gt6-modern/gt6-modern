// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OreDictionaryEarlyWoodRules;
import org.gt6modern.core.recipe.rule.OreDictionaryLateWoodRules;
import org.gt6modern.core.recipe.rule.OreDictionaryLensAndFurRules;
import org.gt6modern.core.recipe.rule.OreDictionaryObsidianRules;
import org.gt6modern.core.recipe.rule.OreDictionaryRuleRegistry;
import org.gt6modern.core.recipe.rule.OreDictionarySlimeballRules;
import org.gt6modern.core.recipe.rule.OreDictionaryStoneRules;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Source ore registrations expanded through the shared prepared-domain publication boundary. */
public final class OreDictionaryProcessingDomain {
    private static final String DOMAIN_ID = "f08_ore_dictionary";
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final Set<String> GT_LOG_1_ITEMS = Set.of(
        "gt6modern:log_1", "gt6modern:log_frozen", "gt6modern:log_dry",
        "gt6modern:log_rotten");
    private static boolean registered;

    private OreDictionaryProcessingDomain() {}

    public static synchronized void register() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerReloadingDomain(DOMAIN_ID,
            OreDictionaryProcessingDomain::prepare);
        registered = true;
    }

    public static List<UniversalProcessingRecipe> prepare(HolderLookup.Provider registries) {
        return prepare(registries, OreDictionaryProcessingDomain::sourceItems);
    }

    static List<UniversalProcessingRecipe> prepare(HolderLookup.Provider registries,
            Function<TagKey<Item>, List<Item>> sources) {
        var adapter = new ItemStackRecipeAdapter();
        var source = new OreDictionaryRuleRegistry();
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        source.listen("Loader_Recipes_OreDict.java:190,211,295",
            List.of("plankWood", "slabWood"), registration ->
                OreDictionaryGenerifyDomain.project(
                    registration, registries, StarterEnergyTypes.ELECTRICITY)
                    .ifPresent(recipes::add));
        OreDictionaryStoneRules.install(source, (material, form, count) -> adapter.toRecipeInput(
                MaterialFormStacks.create(material, form, Math.toIntExact(count)), registries),
            ignored -> StarterEnergyTypes.KINETIC_PUSH,
            emission -> recipes.add(emission.recipe()));
        OreDictionaryEarlyWoodRules.install(source,
            OreDictionaryProcessingDomain::isGtLog1,
            OreDictionaryProcessingDomain::isWoodDictionaryLog, false,
            OreDictionaryProcessingDomain::resolveForm,
            key -> resolveWoodItem(key, adapter, registries),
            OreDictionaryProcessingDomain::waters,
            OreDictionaryProcessingDomain::resolveFluid,
            OreDictionaryProcessingDomain::woodEnergyType,
            emission -> recipes.add(emission.recipe()),
            sawing -> recipes.addAll(projectSawing(sawing)),
            ignored -> {}, ignored -> {}, ignored -> {});
        OreDictionaryLateWoodRules.install(source,
            stack -> OreDictionaryWoodSources.isWoodDictionaryPlank(
                stack.itemId().toString()),
            OreDictionaryProcessingDomain::resolveForm,
            key -> resolveLateWoodItem(key, adapter, registries),
            OreDictionaryProcessingDomain::resolveFluid,
            OreDictionaryProcessingDomain::woodEnergyType,
            ignored -> {}, emission -> recipes.add(emission.recipe()));
        OreDictionaryObsidianRules.install(source,
            OreDictionaryProcessingDomain::resolveForm,
            OreDictionaryProcessingDomain::resolveItem,
            ignored -> StarterEnergyTypes.KINETIC_PUSH,
            emission -> recipes.add(emission.recipe()), ignored -> {});
        OreDictionaryLensAndFurRules.install(source,
            OreDictionaryProcessingDomain::resolveLensItem,
            OreDictionaryProcessingDomain::lensEnergyType,
            emission -> recipes.add(emission.recipe()));
        OreDictionarySlimeballRules.install(source,
            ignored -> true, ignored -> false, ignored -> false,
            OreDictionaryProcessingDomain::resolveSlimeItem,
            (large, small) -> List.of(
                new FluidVolume(FluidId.parse("minecraft:water"), large),
                requiredFluid("potion_mineralwater", large),
                requiredFluid("distilled_water", small),
                requiredFluid("spectral_dew", large)),
            OreDictionaryProcessingDomain::requiredFluid,
            OreDictionaryProcessingDomain::slimeEnergyType,
            ignored -> {}, emission -> recipes.add(emission.recipe()));
        registerSource(source, adapter, registries, "LoaderItemData.java:1304",
            "stoneNetherrack", new ItemStack(Items.NETHERRACK));
        registerSource(source, adapter, registries, "LoaderItemData.java:1305",
            "stoneNetherBrick", new ItemStack(Items.NETHER_BRICKS));
        registerSource(source, adapter, registries, "LoaderItemData.java:1306",
            "stoneEndstone", new ItemStack(Items.END_STONE));
        registerSource(source, adapter, registries, "LoaderItemData.java:1292",
            "blockSolidObsidian", new ItemStack(Items.OBSIDIAN));
        registerSources(source, adapter, registries, "treeSapling",
            sources.apply(ItemTags.SAPLINGS));
        for (Item log : OreDictionaryWoodSources.includeGtTreeLogs(
                sources.apply(ItemTags.LOGS))) {
            registerSource(source, adapter, registries,
                "wood-source:log/" + BuiltInRegistries.ITEM.getKey(log),
                OreDictionaryWoodSources.sourceName(log), new ItemStack(log));
        }
        registerSources(source, adapter, registries, "slabWood",
            sources.apply(ItemTags.WOODEN_SLABS));
        registerSources(source, adapter, registries, "plankWood",
            sources.apply(ItemTags.PLANKS));
        registerSource(source, adapter, registries, "minecraft:slime_ball",
            "slimeball", new ItemStack(Items.SLIME_BALL));
        registerSource(source, adapter, registries, "MT.java:597",
            "craftingLensWhite", MaterialFormStacks.create(
                MaterialId.gt6Modern("zirconium"), "lens", 1));
        registerSource(source, adapter, registries, "MT.java:1057",
            "craftingLensWhite", MaterialFormStacks.create(
                MaterialId.gt6Modern("glass"), "lens", 1));
        registerSource(source, adapter, registries, "MT.java:1508",
            "craftingLensWhite", MaterialFormStacks.create(
                MaterialId.gt6Modern("dilithium"), "lens", 1));
        return List.copyOf(recipes);
    }

    private static Optional<RecipeItemStack> resolveForm(
            MaterialId material, String form, long count) {
        if (material.equals(MaterialId.gt6Modern("wood")) && form.equals("stick")) {
            return Optional.of(stack(Items.STICK, count));
        }
        if (material.equals(MaterialId.gt6Modern("redstone")) && form.equals("dust")) {
            return Optional.of(stack(Items.REDSTONE, count));
        }
        if (material.equals(MaterialId.gt6Modern("diamond")) && form.equals("gem")) {
            return Optional.of(stack(Items.DIAMOND, count));
        }
        if (material.equals(MaterialId.gt6Modern("charcoal")) && form.equals("gem")) {
            return Optional.of(stack(Items.CHARCOAL, count));
        }
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static boolean isGtLog1(RecipeItemStack stack) {
        return GT_LOG_1_ITEMS.contains(stack.itemId().toString());
    }

    private static boolean isWoodDictionaryLog(RecipeItemStack stack) {
        return OreDictionaryWoodSources.isWoodDictionaryLog(stack.itemId().toString());
    }

    private static Optional<RecipeItemStack> resolveItem(String key) {
        if (!key.startsWith("minecraft:")) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return Optional.empty();
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? Optional.empty() : Optional.of(stack(item, 1));
    }

    private static Optional<RecipeItemStack> resolveWoodItem(String key,
            ItemStackRecipeAdapter adapter, HolderLookup.Provider registries) {
        return switch (key) {
            case "BlocksGT.Log1.wet" -> resolveExactItem("gt6modern:log_frozen");
            case "BlocksGT.Log1.dry" -> resolveExactItem("gt6modern:log_dry");
            case "BlocksGT.Log1.fermented" -> resolveExactItem("gt6modern:log_rotten");
            case "BlocksGT.Beam2.normal" -> resolveBlockVariant(
                "gt6modern:beam_2", "3", adapter, registries);
            default -> resolveItem(key);
        };
    }

    private static Optional<RecipeItemStack> resolveLateWoodItem(String key,
            ItemStackRecipeAdapter adapter, HolderLookup.Provider registries) {
        return switch (key) {
            case "IL.IE_Treated_Planks" -> Optional.empty();
            case "IL.Treated_Planks" -> resolveBlockVariant(
                "gt6modern:planks", "10", adapter, registries);
            default -> resolveItem(key);
        };
    }

    private static Optional<RecipeItemStack> resolveBlockVariant(String key, String variant,
            ItemStackRecipeAdapter adapter, HolderLookup.Provider registries) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return Optional.empty();
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) return Optional.empty();
        var stack = new ItemStack(item);
        stack.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", variant)));
        return adapter.toRecipeInput(stack, registries);
    }

    private static List<FluidVolume> waters(long amount) {
        return List.of(
            new FluidVolume(FluidId.parse("minecraft:water"), amount),
            requiredFluid("potion_mineralwater", amount),
            requiredFluid("distilled_water", amount),
            requiredFluid("spectral_dew", amount));
    }

    private static List<UniversalProcessingRecipe> projectSawing(
            OreDictionaryEarlyWoodRules.Sawing sawing) {
        var routes = List.of(
            new SawingFluid(new FluidVolume(FluidId.parse("minecraft:water"), 4), 64),
            new SawingFluid(requiredFluid("spectral_dew", 4), 64),
            new SawingFluid(requiredFluid("potion_mineralwater", 4), 64),
            new SawingFluid(requiredFluid("distilled_water", 3), 48),
            new SawingFluid(requiredFluid("lubricant", sawing.lubricantAmount()), 16));
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        String eventIdentity = HexFormat.of().formatHex(
            sawing.eventId().getBytes(StandardCharsets.UTF_8));
        for (SawingFluid route : routes) {
            String fluidPath = route.fluid().fluidId().toString().replace(':', '/');
            recipes.add(new UniversalProcessingRecipe(
                RecipeId.gt6Modern("oredict/sawing/" + sawing.sourceLine() + "/"
                    + fluidPath + "/" + eventIdentity),
                RecipeMapId.gt6Modern("cutter"),
                List.of(ingredient(sawing.input())), sawing.outputs(),
                java.util.Collections.nCopies(sawing.outputs().size(), 10000),
                List.of(route.fluid()), List.of(), route.durationTicks(),
                new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION,
                    sawing.energyPerTick()), 0,
                new RecipeFlags(false, true, true)));
        }
        return List.copyOf(recipes);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        var identity = new TreeMap<>(stack.components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(new RecipeItemSelector.Item(
            stack.itemId(), identity, legacyNbt), stack.itemCount());
    }

    private record SawingFluid(FluidVolume fluid, long durationTicks) {}

    private static Optional<RecipeItemStack> resolveSlimeItem(String key) {
        return switch (key) {
            case "dust.blaze.u9" -> resolveForm(
                MaterialId.gt6Modern("blaze"), "dust_div72", 8);
            case "dust.blaze" -> resolveForm(
                MaterialId.gt6Modern("blaze"), "dust", 1);
            case "OP.plantGtFiber.first" -> resolveExactItem(
                "gt6modern:form_plant_gt_fiber");
            // Optional legacy-mod output; absence must retain the distilled-water output.
            case "MD.SC2.ItemSlimeRubber" -> Optional.empty();
            default -> resolveItem(key);
        };
    }

    private static Optional<RecipeItemStack> resolveLensItem(String key) {
        return switch (key) {
            case "IL.Module_Stone_Generator" -> resolveExactItem(
                "gt6modern:standalone_multi_item_random_tools_6000");
            case "IL.Module_Basalt_Generator" -> resolveExactItem(
                "gt6modern:standalone_multi_item_random_tools_6001");
            case "IL.Module_Blackstone_Generator" -> resolveExactItem(
                "gt6modern:standalone_multi_item_random_tools_6002");
            case "IL.NeLi_Basalt_Polished", "IL.NePl_Basalt_Polished",
                 "IL.NeLi_Blackstone_Bricks", "IL.NePl_Blackstone_Bricks" ->
                Optional.empty();
            case "gt6modern:basalt_bricks" -> resolveExactItem(key);
            default -> resolveItem(key);
        };
    }

    private static Optional<RecipeItemStack> resolveExactItem(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return Optional.empty();
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? Optional.empty() : Optional.of(stack(item, 1));
    }

    private static Optional<FluidVolume> resolveFluid(String name, long amount) {
        if (name.equals("slime_green")) {
            return FLUIDS.get(FluidId.gt6Modern("slime"))
                .map(entry -> new FluidVolume(entry.id(), amount));
        }
        if (name.equals("slime_blue") || name.equals("slime_pink")) {
            String legacyName = name.equals("slime_blue") ? "slime.blue" : "pinkslime";
            return FLUIDS.resolveLegacyName(legacyName)
                .or(() -> FLUIDS.get(FluidId.gt6Modern("slime")))
                .map(entry -> new FluidVolume(entry.id(), amount));
        }
        String catalogName = switch (name) {
            case "oil_seed" -> "seedoil";
            case "oil_lin" -> "linoil";
            case "oil_hemp" -> "hempoil";
            case "oil_nut" -> "nutoil";
            case "oil_olive" -> "binnie.juiceolive";
            case "oil_sunflower" -> "sunfloweroil";
            case "oil_creosote" -> "creosote";
            default -> name;
        };
        return FLUIDS.resolveLegacyName(catalogName)
            .or(() -> FLUIDS.get(FluidId.gt6Modern(catalogName)))
            .map(entry -> new FluidVolume(entry.id(), amount));
    }

    private static FluidVolume requiredFluid(String name, long amount) {
        return resolveFluid(name, amount).orElseThrow(() ->
            new IllegalStateException("Missing OreDict source fluid " + name));
    }

    private static EnergyTypeId slimeEnergyType(RecipeMapId map) {
        return switch (map.value().path()) {
            case "mixer", "loom" -> StarterEnergyTypes.ELECTRICITY;
            case "squeezer", "juicer" -> StarterEnergyTypes.KINETIC_PUSH;
            case "centrifuge" -> StarterEnergyTypes.KINETIC_ROTATION;
            case "laminator", "drying" -> StarterEnergyTypes.HEAT;
            default -> throw new IllegalArgumentException(
                "No source energy binding for OreDict slime map " + map);
        };
    }

    private static EnergyTypeId lensEnergyType(RecipeMapId map) {
        if (map.value().path().equals("laser_engraver")) {
            return StarterEnergyTypes.ELECTRICITY;
        }
        throw new IllegalArgumentException(
            "No source energy binding for OreDict lens/fur map " + map);
    }

    private static EnergyTypeId woodEnergyType(RecipeMapId map) {
        return switch (map.value().path()) {
            case "assembler" -> StarterEnergyTypes.ELECTRICITY;
            case "lathe", "pressure_washer" -> StarterEnergyTypes.KINETIC_ROTATION;
            case "drying", "fermenter" -> StarterEnergyTypes.HEAT;
            case "freezer" -> StarterEnergyTypes.CRYO;
            case "bath", "coke_oven" -> EnergyTypeId.gt6Modern("tu");
            default -> throw new IllegalArgumentException(
                "No source energy binding for OreDict wood map " + map);
        };
    }

    private static RecipeItemStack stack(Item item, long count) {
        return new RecipeItemStack(NamespacedId.parse(
            BuiltInRegistries.ITEM.getKey(item).toString()), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static void registerSources(OreDictionaryRuleRegistry registry,
            ItemStackRecipeAdapter adapter, HolderLookup.Provider registries,
            String name, List<Item> items) {
        for (Item item : items) {
            String itemId = BuiltInRegistries.ITEM.getKey(item).toString();
            registerSource(registry, adapter, registries,
                "vanilla-wood:" + name + '/' + itemId, name, new ItemStack(item));
        }
    }

    private static List<Item> sourceItems(TagKey<Item> sourceTag) {
        return BuiltInRegistries.ITEM.getTag(sourceTag)
            .map(holders -> holders.stream().map(holder -> holder.value())
                .sorted(java.util.Comparator.comparing(item ->
                    BuiltInRegistries.ITEM.getKey(item).toString()))
                .toList())
            .orElseGet(List::of);
    }

    private static void registerSource(OreDictionaryRuleRegistry registry, ItemStackRecipeAdapter adapter,
            HolderLookup.Provider registries, String eventId, String name, ItemStack stack) {
        registry.register(eventId, name, adapter.toRecipeInput(stack, registries).orElseThrow());
    }
}
