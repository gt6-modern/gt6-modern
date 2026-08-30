// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.PrefixConversion;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Runtime X-to-Y slice of the D086 handler crafting rule catalog. */
public final class HandlerMaterialConversionRecipe extends CustomRecipe {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final Map<InputKey, RuntimeConversion> CONVERSIONS = conversions();

    public HandlerMaterialConversionRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return findMatch(input)
            .map(match -> MaterialFormStacks.create(
                match.materialId(), match.outputForm(), match.outputCount()
            ))
            .orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width > 0 && height > 0;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Gt6RecipeSerializers.HANDLER_MATERIAL_CONVERSION.get();
    }

    static Optional<Match> findMatch(CraftingInput input) {
        if (input == null || input.ingredientCount() < 1 || input.ingredientCount() > 9) {
            return Optional.empty();
        }
        String inputForm = null;
        MaterialId materialId = null;
        int count = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            String stackForm = formPath(stack).orElse(null);
            MaterialId stackMaterial;
            try {
                stackMaterial = MaterialFormStacks.material(stack);
            } catch (IllegalArgumentException exception) {
                return Optional.empty();
            }
            if (stackForm == null) {
                return Optional.empty();
            }
            if (inputForm == null) {
                inputForm = stackForm;
                materialId = stackMaterial;
            } else if (!inputForm.equals(stackForm) || !materialId.equals(stackMaterial)) {
                return Optional.empty();
            }
            count++;
        }
        if (count != input.ingredientCount() || inputForm == null || materialId == null) {
            return Optional.empty();
        }
        RuntimeConversion conversion = CONVERSIONS.get(new InputKey(inputForm, count));
        if (conversion == null || !CONTENT.supports(materialId, conversion.outputForm())) {
            return Optional.empty();
        }
        return Optional.of(new Match(
            conversion.sourceLine(), materialId, conversion.outputForm(), conversion.outputCount()
        ));
    }

    static int runtimeRuleCount() {
        return HandlerCraftingRuleCatalog.runtimeRules().size();
    }

    private static Optional<String> formPath(ItemStack stack) {
        if (stack.getItem() instanceof MaterialFormItem item) {
            return Optional.of(item.form().path());
        }
        if (stack.getItem() instanceof MaterialFormBlockItem item) {
            return Optional.of(item.form().path());
        }
        return Optional.empty();
    }

    private static Map<InputKey, RuntimeConversion> conversions() {
        LinkedHashMap<InputKey, RuntimeConversion> result = new LinkedHashMap<>();
        for (var rule : HandlerCraftingRuleCatalog.runtimeRules()) {
            for (PrefixConversion conversion : rule.resolvePrefixConversions(CONTENT)) {
                InputKey key = new InputKey(conversion.inputForm(), conversion.inputCount());
                RuntimeConversion previous = result.putIfAbsent(key, new RuntimeConversion(
                    rule.legacySourceLine(), conversion.outputForm(), conversion.outputCount()
                ));
                if (previous != null) {
                    throw new IllegalStateException(
                        "Ambiguous handler crafting runtime input " + key
                            + " at legacy lines " + previous.sourceLine()
                            + " and " + rule.legacySourceLine()
                    );
                }
            }
        }
        return Map.copyOf(result);
    }

    record Match(int sourceLine, MaterialId materialId, String outputForm, int outputCount) {
    }

    private record InputKey(String form, int count) {
    }

    private record RuntimeConversion(int sourceLine, String outputForm, int outputCount) {
    }
}
