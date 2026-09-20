// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftingRule;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.DeprecatedLegacyIdentity;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.EmptySlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.ExternalCraftSelector;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.FurnaceAction;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.FurnaceEditRule;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.GroupFormSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.RemovalSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.RemovedRecipeResultSlot;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Runtime publication of the executable F04 native-crafting and furnace source rules. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class VanillaNativeRecipeDomain {
    private static final String DOMAIN_ID = "f04_vanilla_native";
    private static boolean registered;

    private VanillaNativeRecipeDomain() {
    }

    public static synchronized void register() {
        if (registered) return;
        NativeRecipeEdits.registerDomain(DOMAIN_ID, 60, VanillaNativeRecipeDomain::operations);
        registered = true;
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(VanillaNativeRecipeDomain::register);
    }

    static List<NativeRecipeEdits.Operation> operations() {
        var result = new ArrayList<NativeRecipeEdits.Operation>();
        var probeGrids = new java.util.HashSet<List<RemovalSlot>>();
        VanillaNativeRecipeDefinitions.vanillaCraftingRules().stream()
            .map(CraftingRule::result).filter(RemovedRecipeResultSlot.class::isInstance)
            .map(RemovedRecipeResultSlot.class::cast).map(RemovedRecipeResultSlot::probeGrid)
            .forEach(probeGrids::add);
        VanillaNativeRecipeDefinitions.otherRemovalRules().forEach(rule -> result.add(editor ->
            grid(rule.grid()).ifPresent(editor::removeCrafting)));
        VanillaNativeRecipeDefinitions.vanillaGridRemovals().stream()
            .filter(rule -> !probeGrids.contains(rule.grid()))
            .forEach(rule -> result.add(editor -> grid(rule.grid()).ifPresent(editor::removeCrafting)));
        VanillaNativeRecipeDefinitions.vanillaOutputRemovals().forEach(rule -> result.add(editor ->
            VanillaNativeSelectorAdapter.output(rule.output(), 1).ifPresent(editor::removeCraftingOutput)));

        result.add(editor -> {
            var buffered = new ArrayList<RecipeHolder<?>>();
            addCrafting(editor, buffered, "vanilla", VanillaNativeRecipeDefinitions.VANILLA_SOURCE,
                VanillaNativeRecipeDefinitions.vanillaCraftingRules());
            addCrafting(editor, buffered, "vanilla_moss", VanillaNativeRecipeDefinitions.VANILLA_SOURCE,
                VanillaNativeRecipeDefinitions.vanillaMossCraftingRules());
            addCrafting(editor, buffered, "other", VanillaNativeRecipeDefinitions.OTHER_SOURCE,
                VanillaNativeRecipeDefinitions.otherCraftingRules());
            buffered.forEach(editor::put);
        });
        addFurnace(result, VanillaNativeRecipeDefinitions.otherFurnaceEdits());
        addFurnace(result, VanillaNativeRecipeDefinitions.vanillaFurnaceEdits());
        return List.copyOf(result);
    }

    private static void addCrafting(
        NativeRecipeEdits.Editor editor, List<RecipeHolder<?>> buffered,
        String family, String legacySource, List<CraftingRule> rules
    ) {
        int ordinal = 0;
        for (CraftingRule rule : rules) {
            if (hasUnavailableIdentity(rule)) continue;
            List<MaterialId> materials = VanillaNativeSelectorAdapter.outputMaterials(rule.result());
            if (materials.isEmpty()) materials = java.util.Collections.singletonList(null);
            for (MaterialId material : materials) {
                int recipeOrdinal = ordinal++;
                MaterialId bound = material;
                publishCrafting(editor, buffered, family, legacySource, rule, bound, recipeOrdinal);
            }
        }
    }

    private static void publishCrafting(
        NativeRecipeEdits.Editor editor, List<RecipeHolder<?>> buffered, String family, String legacySource,
        CraftingRule rule, MaterialId boundMaterial, int ordinal
    ) {
        // Resolve every static dependency before the first staged mutation. A missing carrier must
        // skip the complete source operation, never delete an existing recipe on its way out.
        Map<String, SourceCraftingIngredient> keys = new LinkedHashMap<>();
        for (var entry : rule.keys().entrySet()) {
            var ingredient = VanillaNativeSelectorAdapter.ingredient(entry.getValue(), boundMaterial);
            if (ingredient.isEmpty()) return;
            keys.put(entry.getKey().toString(), ingredient.orElseThrow());
        }
        var ingredients = new ArrayList<SourceCraftingIngredient>();
        for (var selector : rule.ingredients()) {
            var ingredient = VanillaNativeSelectorAdapter.ingredient(selector, boundMaterial);
            if (ingredient.isEmpty()) return;
            ingredients.add(ingredient.orElseThrow());
        }
        ItemStack result;
        CraftingInput probe = null;
        if (rule.result() instanceof RemovedRecipeResultSlot removed) {
            var resolvedProbe = grid(removed.probeGrid());
            if (resolvedProbe.isEmpty()) return;
            probe = resolvedProbe.orElseThrow();
            var observed = editor.craftingResult(probe);
            if (observed.isEmpty()) return;
            result = observed.orElseThrow();
        } else {
            var resolved = VanillaNativeSelectorAdapter.output(rule.result(), rule.resultCount(), boundMaterial);
            if (resolved.isEmpty()) return;
            result = resolved.orElseThrow();
        }

        boolean hadOtherRecipe = editor.hasCraftingOutput(result);
        if (rule.policy().onlyIfOtherRecipes() && !hadOtherRecipe) return;
        if (probe != null) editor.removeCrafting(probe);
        if (!rule.policy().noCollisionCheck()) {
            collisionGrid(rule, keys, ingredients).ifPresent(editor::removeCrafting);
        }
        if (rule.policy().removeOtherShaped()) editor.removeCraftingOutput(result, true);
        String suffix = boundMaterial == null ? Integer.toString(ordinal)
            : boundMaterial.value().path() + "/" + ordinal;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern",
            "native/" + family + "/" + rule.sourceLine() + "/" + suffix);
        Map<String, String> source = source(legacySource, rule.sourceLine(),
            rule.shapeless() ? "CR.shapeless" : "CR.shaped");
        RecipeHolder<?> holder = rule.shapeless()
            ? new RecipeHolder<>(id, new SourceShapelessRecipe(ingredients, result, source))
            : new RecipeHolder<>(id, new SourceCraftingRecipe(rule.pattern(), keys, rule.mirrored(), result, source));
        buffered.add(holder);
    }

    private static java.util.Optional<CraftingInput> collisionGrid(
        CraftingRule rule, Map<String, SourceCraftingIngredient> keys,
        List<SourceCraftingIngredient> ingredients
    ) {
        var stacks = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        if (rule.shapeless()) {
            for (int slot = 0; slot < ingredients.size(); slot++) {
                var representative = representative(ingredients.get(slot));
                if (representative.isEmpty()) return java.util.Optional.empty();
                stacks.set(slot, representative.orElseThrow());
            }
            return java.util.Optional.of(CraftingInput.of(3, 3, stacks));
        }
        for (int row = 0; row < rule.pattern().size(); row++) {
            String patternRow = rule.pattern().get(row);
            for (int column = 0; column < patternRow.length(); column++) {
                char symbol = patternRow.charAt(column);
                if (symbol == ' ') continue;
                var representative = representative(keys.get(String.valueOf(symbol)));
                if (representative.isEmpty()) return java.util.Optional.empty();
                stacks.set(row * 3 + column, representative.orElseThrow());
            }
        }
        return java.util.Optional.of(CraftingInput.of(3, 3, stacks));
    }

    private static java.util.Optional<ItemStack> representative(SourceCraftingIngredient ingredient) {
        if (ingredient.tool().isPresent()) return java.util.Optional.empty();
        ItemStack[] stacks = ingredient.ingredient().orElseThrow().getItems();
        return stacks.length == 0 ? java.util.Optional.empty()
            : java.util.Optional.of(stacks[0].copyWithCount(1));
    }

    private static void addFurnace(List<NativeRecipeEdits.Operation> operations, List<FurnaceEditRule> rules) {
        for (FurnaceEditRule rule : rules) {
            if (!rule.tagInputs().isEmpty()) {
                operations.add(editor -> applyTaggedFurnaceRule(editor, rule));
                continue;
            }
            if (rule.action() != FurnaceAction.ADD || rule.input() instanceof EmptySlot
                || rule.output() instanceof EmptySlot) continue;
            operations.add(editor -> {
                var input = VanillaNativeSelectorAdapter.removalStack(rule.input());
                var output = VanillaNativeSelectorAdapter.output(rule.output(), 1);
                if (input.isEmpty() || output.isEmpty()) return;
                var ingredient = VanillaNativeSelectorAdapter.ingredientForStack(input.orElseThrow());
                if (ingredient.isEmpty()) return;
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern",
                    "native/furnace/" + rule.sourceLine());
                editor.put(new RecipeHolder<>(id, new SmeltingRecipe("gt6modern", CookingBookCategory.MISC,
                    ingredient.orElseThrow(), output.orElseThrow(), rule.experience() ? 1.0F : 0.0F, 200)));
            });
        }
    }

    private static void applyTaggedFurnaceRule(NativeRecipeEdits.Editor editor, FurnaceEditRule rule) {
        var inputs = rule.tagInputs().stream().flatMap(name -> cookingInputs(name).stream()).toList();
        if (rule.action() == FurnaceAction.REMOVE) {
            for (var input : inputs) editor.removeSmelting(input.stack(), input.identity());
            return;
        }
        var output = VanillaNativeSelectorAdapter.output(rule.output(), 1);
        if (output.isEmpty()) return;
        int ordinal = 0;
        for (var input : inputs) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern",
                "native/furnace/" + rule.sourceLine() + "/" + ordinal++);
            editor.put(new RecipeHolder<>(id, new SmeltingRecipe("gt6modern", CookingBookCategory.MISC,
                input.identity(), output.orElseThrow(), rule.experience() ? 1.0F : 0.0F, 200)));
        }
    }

    private static List<CookingInput> cookingInputs(String legacyName) {
        return switch (legacyName) {
            case "itemRubber" -> formCooking("rubber", "ingot");
            case "ingotIron" -> concat(itemCooking(new ItemStack(Items.IRON_INGOT)), tagCooking("c:ingots/iron"));
            case "itemResin" -> itemCooking("gt6modern:standalone_multi_item_food_12050");
            case "oreCoal" -> tagCooking("c:ores/coal");
            case "oreIron" -> tagCooking("c:ores/iron");
            case "oreGold" -> tagCooking("c:ores/gold");
            case "oreRedstone" -> tagCooking("c:ores/redstone");
            case "oreLapis" -> tagCooking("c:ores/lapis");
            case "oreDiamond" -> tagCooking("c:ores/diamond");
            case "oreEmerald" -> tagCooking("c:ores/emerald");
            case "oreHematite" -> tagCooking("c:ores/hematite");
            case "oreBrownLimonite" -> tagCooking("c:ores/brown_limonite");
            case "oreYellowLimonite" -> tagCooking("c:ores/yellow_limonite");
            case "oreRutile" -> tagCooking("c:ores/rutile");
            case "oreSulfur" -> tagCooking("c:ores/sulfur");
            case "oreSaltpeter", "oreNiter", "oreNitre" -> tagCooking("c:ores/potassium_nitrate");
            case "oreBauxite" -> concat(formCooking("bauxite", "ore"), tagCooking("c:ores/bauxite"));
            case "oreMagnetite" -> formCooking("magnetite", "ore");
            // BogIron is the pinned identical-name alias of YellowLimonite.
            case "oreBogIron" -> concat(formCooking("yellow_limonite", "ore"),
                tagCooking("c:ores/yellow_limonite"));
            case "oreTitanium" -> formCooking("titanium", "ore");
            case "oreTungsten" -> formCooking("tungsten", "ore");
            case "oreAluminium" -> formCooking("aluminium", "ore");
            // No modern material/form identity exists for these pinned inputs. raw_ore_chunk is a
            // distinct prefix and must not stand in for legacy oreRaw.
            case "oreSiderite", "oreTaconite", "oreRawBauxite", "oreRawAluminium" -> List.of();
            // Draconium and Hexorium are conditional external carriers in the pinned source.
            default -> List.of();
        };
    }

    private static List<CookingInput> formCooking(String material, String form) {
        if (!org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
            .supports(MaterialId.gt6Modern(material), form)) return List.of();
        ItemStack stack = MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
        if (stack.isEmpty()) return List.of();
        return VanillaNativeSelectorAdapter.ingredientForStack(stack)
            .map(ingredient -> List.of(new CookingInput(stack, ingredient))).orElseGet(List::of);
    }

    private static List<CookingInput> itemCooking(ItemStack stack) {
        return List.of(new CookingInput(stack, Ingredient.of(stack.getItem())));
    }

    private static List<CookingInput> itemCooking(String id) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        return item == Items.AIR ? List.of() : itemCooking(new ItemStack(item));
    }

    @SafeVarargs
    private static List<CookingInput> concat(List<CookingInput>... groups) {
        return java.util.Arrays.stream(groups).flatMap(List::stream).distinct().toList();
    }

    private static List<CookingInput> tagCooking(String id) {
        Ingredient ingredient = Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(id)));
        // The pinned ore-dictionary listener invokes RM.rem_smelting once for every registered
        // carrier. Preserve that granularity so its paired Pyrotheum crafting removal also runs
        // for every tag member, rather than only for an arbitrary first representative.
        return java.util.Arrays.stream(ingredient.getItems())
            .map(stack -> stack.copyWithCount(1))
            .flatMap(stack -> VanillaNativeSelectorAdapter.ingredientForStack(stack).stream()
                .map(exact -> new CookingInput(stack, exact)))
            .toList();
    }

    private record CookingInput(ItemStack stack, Ingredient identity) {
    }

    private static java.util.Optional<CraftingInput> grid(List<RemovalSlot> slots) {
        var stacks = new ArrayList<ItemStack>(9);
        for (RemovalSlot slot : slots) {
            if (slot instanceof EmptySlot) {
                stacks.add(ItemStack.EMPTY);
                continue;
            }
            var stack = VanillaNativeSelectorAdapter.removalStack(slot);
            if (stack.isEmpty()) return java.util.Optional.empty();
            stacks.add(stack.orElseThrow());
        }
        return java.util.Optional.of(CraftingInput.of(3, 3, stacks));
    }

    private static boolean hasUnavailableIdentity(CraftingRule rule) {
        if (rule.result() instanceof DeprecatedLegacyIdentity) return true;
        return rule.keys().values().stream().anyMatch(VanillaNativeRecipeDomain::unavailable)
            || rule.ingredients().stream().anyMatch(VanillaNativeRecipeDomain::unavailable);
    }

    private static boolean unavailable(VanillaNativeRecipeDefinitions.CraftingSelector selector) {
        if (selector instanceof ExternalCraftSelector || selector instanceof DeprecatedLegacyIdentity) return true;
        if (selector instanceof VanillaNativeRecipeDefinitions.CraftAlternatives alternatives) {
            return alternatives.choices().stream().allMatch(VanillaNativeRecipeDomain::unavailable);
        }
        return false;
    }

    private static Map<String, String> source(String legacySource, int line, String symbol) {
        return Map.of(
            "sourceEntryKey", "source/" + legacySource + "#L" + line
                + "#" + symbol + "@" + VanillaNativeRecipeDefinitions.LEGACY_COMMIT,
            "legacyPath", legacySource,
            "legacyLines", Integer.toString(line),
            "legacySymbol", symbol
        );
    }
}

