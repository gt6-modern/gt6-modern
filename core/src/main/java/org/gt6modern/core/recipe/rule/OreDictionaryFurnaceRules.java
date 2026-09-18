// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Native furnace callbacks at Loader_Recipes_OreDict.java44-72. */
public final class OreDictionaryFurnaceRules {
    public static final String SOURCE_PATH = "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public record Emission(int sourceLine, String eventId, RecipeItemStack input,
            RecipeItemStack output, float experience, boolean removeExisting,
            boolean smoker, boolean blast) {}

    private OreDictionaryFurnaceRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            RecipeMaterialOutputs.FormResolver forms,
            Function<String, Optional<RecipeItemStack>> items,
            Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":44", List.of(
            "dustGlass", "dustSand", "dustRedSand", "dustEndSandWhite", "dustEndSandBlack"
        ), event -> emit(45, event, required(items, "minecraft:glass_pane"), false, output));
        registry.listen(SOURCE_PATH + ":47", List.of(
            "blockDustGlass", "blockDustSand", "blockDustRedSand",
            "blockDustEndSandWhite", "blockDustEndSandBlack"
        ), event -> emit(48, event, required(items, "minecraft:glass"), false, output));
        registry.listen(SOURCE_PATH + ":50", List.of("dustStone"), event ->
            forms.resolve(MaterialId.gt6Modern("stone"), "plate", 1)
                .ifPresent(result -> emit(51, event, result, true, output)));
        registry.listen(SOURCE_PATH + ":53", List.of("blockDustStone"), event ->
            emit(54, event, required(items, "minecraft:stone"), true, output));
        registry.listen(SOURCE_PATH + ":56", List.of("blockDustConcrete"), event ->
            emit(57, event, items.apply("external:concrete")
                .orElseGet(() -> required(items, "minecraft:stone")), false, output));
        installArcane(registry, forms, output, "dustDiv72", "dust_div72", 59, 60);
        installArcane(registry, forms, output, "dustTiny", "dust_tiny", 62, 63);
        installArcane(registry, forms, output, "dustSmall", "dust_small", 65, 66);
        installArcane(registry, forms, output, "dust", "dust", 68, 69);
        installArcane(registry, forms, output, "blockDust", "block_dust", 71, 72);
    }

    private static void installArcane(OreDictionaryRuleRegistry registry,
            RecipeMaterialOutputs.FormResolver forms, Consumer<Emission> output,
            String legacyForm, String formPath, int listenerLine, int sourceLine) {
        registry.listen(SOURCE_PATH + ":" + listenerLine,
            List.of(legacyForm + "ArcaneCompound"), event ->
                forms.resolve(MaterialId.gt6Modern("arcane_ashes"), formPath, 2)
                    .ifPresent(result -> emit(sourceLine, event, result, false, output)));
    }

    private static RecipeItemStack required(Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).orElseThrow(() -> new IllegalStateException(
            "Missing OreDict furnace item: " + key));
    }

    private static void emit(int sourceLine, OreDictionaryRuleRegistry.Registration event,
            RecipeItemStack result, boolean removeExisting, Consumer<Emission> output) {
        output.accept(new Emission(sourceLine, event.eventId(), event.stack(), result,
            0.0F, removeExisting, false, false));
    }
}
