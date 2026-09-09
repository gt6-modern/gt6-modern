// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.junit.jupiter.api.Test;

class FoodCannedNameLocalizationTest {
    @Test
    void theSameRealCanNameResolvesBothLanguagesWithoutChangingItemIdentity() {
        // A literal custom_name or a missing language-catalog hook breaks client-language switching.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        // custom_name is a codec JSON string containing the serialized text component.
        // Obtain the platform representation from the native codec, not an object-shaped approximation.
        var encodedName = DataComponents.CUSTOM_NAME.codec().encodeStart(
            registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),
            Component.translatable("item.gt6modern.canned_food.meat")).getOrThrow().toString();
        var output = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_cans_12"), 1,
            Set.of(), Map.of(), new RecipeComponentPatch(Map.of(NamespacedId.parse("minecraft:custom_name"),
                encodedName), Set.of()), Optional.empty());
        var stack = new ItemStackRecipeAdapter().toMinecraftOutput(output, registries);
        var name = stack.getHoverName();
        Language previous = Language.getInstance();
        try {
            Language.inject(new CatalogLanguage(StarterTranslations.catalog("en_us")));
            assertEquals("Canned Meat", name.getString());
            Language.inject(new CatalogLanguage(StarterTranslations.catalog("zh_cn")));
            assertEquals("罐装肉", name.getString());
            assertEquals("gt6modern:standalone_multi_item_cans_12", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            assertEquals(1, stack.getCount());
        } finally {
            Language.inject(previous);
        }
    }

    private static final class CatalogLanguage extends Language {
        private final Map<String, String> values;
        private CatalogLanguage(Map<String, String> values) { this.values = Map.copyOf(values); }
        @Override public String getOrDefault(String key, String fallback) { return values.getOrDefault(key, fallback); }
        @Override public boolean has(String key) { return values.containsKey(key); }
        @Override public boolean isDefaultRightToLeft() { return false; }
        @Override public FormattedCharSequence getVisualOrder(FormattedText text) {
            return FormattedCharSequence.forward(text.getString(), Style.EMPTY);
        }
    }
}
