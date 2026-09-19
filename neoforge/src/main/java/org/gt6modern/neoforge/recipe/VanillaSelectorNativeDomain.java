// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.SelectorCraftingRule;

/** Native publication of ItemIntegratedCircuit.java's exact selector recipes 0..24. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
public final class VanillaSelectorNativeDomain {
    private static final String DOMAIN_ID = "f04_vanilla_selector";
    private static boolean registered;

    private VanillaSelectorNativeDomain() {
    }

    public static synchronized void register() {
        if (registered) return;
        NativeRecipeEdits.registerDomain(DOMAIN_ID, 60, VanillaSelectorNativeDomain::operations);
        registered = true;
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(VanillaSelectorNativeDomain::register);
    }

    static List<NativeRecipeEdits.Operation> operations() {
        var result = new ArrayList<NativeRecipeEdits.Operation>();
        int ordinal = 0;
        for (SelectorCraftingRule rule : VanillaNativeRecipeDefinitions.selectorCraftingRules()) {
            var output = VanillaNativeSelectorAdapter.selectorOutput(rule.result());
            if (output.isEmpty()) continue;
            Map<String, SourceCraftingIngredient> keys = new LinkedHashMap<>();
            boolean unavailable = false;
            for (var entry : rule.keys().entrySet()) {
                var ingredient = VanillaNativeSelectorAdapter.ingredient(entry.getValue());
                if (ingredient.isEmpty()) { unavailable = true; break; }
                keys.put(entry.getKey().toString(), ingredient.orElseThrow());
            }
            if (unavailable) continue;
            var ingredients = new ArrayList<SourceCraftingIngredient>();
            for (var selector : rule.ingredients()) {
                var ingredient = VanillaNativeSelectorAdapter.ingredient(selector);
                if (ingredient.isEmpty()) { unavailable = true; break; }
                ingredients.add(ingredient.orElseThrow());
            }
            if (unavailable) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern",
                "native/selector/" + rule.result().configuration() + "/" + ordinal++);
            Map<String, String> source = Map.of(
                "sourceEntryKey", "source/" + VanillaNativeRecipeDefinitions.SELECTOR_SOURCE
                    + "#L" + rule.sourceLine() + "#CR." + (rule.shapeless() ? "shapeless" : "shaped")
                    + "@" + VanillaNativeRecipeDefinitions.LEGACY_COMMIT,
                "legacyPath", VanillaNativeRecipeDefinitions.SELECTOR_SOURCE,
                "legacyLines", Integer.toString(rule.sourceLine()),
                "legacySymbol", rule.shapeless() ? "CR.shapeless" : "CR.shaped"
            );
            RecipeHolder<?> holder = rule.shapeless()
                ? new RecipeHolder<>(id, new SourceShapelessRecipe(ingredients, output.orElseThrow(), source))
                : new RecipeHolder<>(id, new SourceCraftingRecipe(rule.pattern(), keys, false,
                    output.orElseThrow(), source));
            result.add(editor -> editor.put(holder));
        }
        return List.copyOf(result);
    }
}
