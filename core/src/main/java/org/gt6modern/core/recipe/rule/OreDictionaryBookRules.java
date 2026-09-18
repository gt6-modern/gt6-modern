// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Record-to-book registration side effect from the pinned OreDict lines 167-168. */
public final class OreDictionaryBookRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public record Registration(int sourceLine, String eventId,
        RecipeItemStack stack, int tier) {}

    private OreDictionaryBookRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> alreadyRegistered,
            Consumer<Registration> registration) {
        registry.listen(SOURCE_PATH + ":167", List.of("record"), event -> {
            if (!alreadyRegistered.test(event.stack())) {
                registration.accept(new Registration(
                    168, event.eventId(), event.stack(), 30));
            }
        });
    }
}
