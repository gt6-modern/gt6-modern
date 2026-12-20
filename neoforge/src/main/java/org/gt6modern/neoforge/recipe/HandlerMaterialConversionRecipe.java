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
import org.gt6modern.core.content.CatalogFormVocabulary;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.PrefixConversion;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.neoforge.tag.MaterialFormTagResolver;

/** Runtime unambiguous slice of the D086 handler crafting rule catalog. */
public final class HandlerMaterialConversionRecipe extends CustomRecipe {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final Map<InputKey, RuntimeConversion> CONVERSIONS = conversions();
    private static final Map<net.minecraft.world.item.Item, FormIdentity> STARTER_IDENTITIES =
        starterIdentities();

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
        FormIdentity inputIdentity = null;
        int count = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            FormIdentity stackIdentity = identity(stack).orElse(null);
            if (stackIdentity == null
                    || !CONTENT.supports(stackIdentity.materialId(), stackIdentity.formPath())) {
                return Optional.empty();
            }
            if (inputIdentity == null) {
                inputIdentity = stackIdentity;
            } else if (!inputIdentity.equals(stackIdentity)) {
                return Optional.empty();
            }
            count++;
        }
        if (count != input.ingredientCount() || inputIdentity == null) {
            return Optional.empty();
        }
        RuntimeConversion conversion = CONVERSIONS.get(new InputKey(inputIdentity.formPath(), count));
        if (conversion == null
                || !CONTENT.supports(inputIdentity.materialId(), conversion.outputForm())) {
            return Optional.empty();
        }
        return Optional.of(new Match(
            conversion.sourceLine(), inputIdentity.materialId(), conversion.outputForm(), conversion.outputCount()
        ));
    }

    static int runtimeRuleCount() {
        return HandlerCraftingRuleCatalog.runtimeRules().size();
    }

    private static Optional<FormIdentity> identity(ItemStack stack) {
        try {
            if (stack.getItem() instanceof MaterialFormItem item) {
                return Optional.of(new FormIdentity(MaterialFormStacks.material(stack), item.form().path()));
            }
            if (stack.getItem() instanceof MaterialFormBlockItem item) {
                return Optional.of(new FormIdentity(MaterialFormStacks.material(stack), item.form().path()));
            }
            FormIdentity starter = STARTER_IDENTITIES.get(stack.getItem());
            if (starter != null) {
                return Optional.of(starter);
            }
            return MaterialFormTagResolver.resolve(stack).map(variant -> new FormIdentity(
                variant.materialId(), variant.formId().value().path()
            ));
        } catch (IllegalArgumentException exception) {
            // Missing/invalid components and ambiguous common tags fail closed.
            return Optional.empty();
        }
    }

    private static Map<net.minecraft.world.item.Item, FormIdentity> starterIdentities() {
        LinkedHashMap<net.minecraft.world.item.Item, FormIdentity> result = new LinkedHashMap<>();
        for (var registration : StarterRegistrationPlan.materialFormItems()) {
            var supplier = Gt6Items.materialFormItems().get(
                RegistryNames.materialFormItem(registration.variant())
            );
            if (supplier == null) {
                throw new IllegalStateException("Missing starter material-form item " + registration.itemId());
            }
            FormIdentity identity = new FormIdentity(
                registration.variant().materialId(),
                registration.variant().formId().value().path()
            );
            FormIdentity previous = result.putIfAbsent(supplier.get(), identity);
            if (previous != null && !previous.equals(identity)) {
                throw new IllegalStateException("Ambiguous starter material-form item " + registration.itemId());
            }
        }
        return Map.copyOf(result);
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

    private record FormIdentity(MaterialId materialId, String formPath) {
        FormIdentity {
            // Starter and tag-backed stacks can use the registry dialect; rule keys use the catalog dialect.
            formPath = CatalogFormVocabulary.catalogPath(formPath);
        }
    }

    private record InputKey(String form, int count) {
    }

    private record RuntimeConversion(int sourceLine, String outputForm, int outputCount) {
    }
}
