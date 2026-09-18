// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Obsidian callbacks from the pinned OreDict loader lines 80-83. */
public final class OreDictionaryObsidianRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}

    /** Platform-owned integrations performed by the legacy pulverizing helper. */
    public record Pulverizing(int sourceLine, String eventId, RecipeItemStack input,
        RecipeItemStack primaryOutput, RecipeItemStack secondaryOutput,
        int secondaryChance, boolean overwrite) {}

    private OreDictionaryObsidianRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            RecipeMaterialOutputs.FormResolver forms,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Emission> machineOutput, Consumer<Pulverizing> pulverizingOutput) {
        registry.listen(SOURCE_PATH + ":80", List.of("blockSolidObsidian"), event -> {
            RecipeItemStack primary = items.apply("IL.RC_Crushed_Obsidian")
                .or(() -> items.apply("IL.HBM_Crushed_Obsidian"))
                .orElseGet(() -> required(forms, "dust", 8));
            RecipeItemStack secondary = required(forms, "dust", 1);
            emit(81, event, "hammer", 64, List.of(primary), List.of(10000),
                energyTypes, machineOutput);
            emit(82, event, "crusher", 600, List.of(primary, secondary),
                List.of(10000, 2500), energyTypes, machineOutput);
            pulverizingOutput.accept(new Pulverizing(83, event.eventId(), event.stack(),
                primary, secondary, 25, true));
        });
    }

    private static RecipeItemStack required(RecipeMaterialOutputs.FormResolver forms,
            String form, long count) {
        return forms.resolve(MaterialId.gt6Modern("obsidian"), form, count)
            .orElseThrow(() -> new IllegalStateException(
                "Missing OreDict Obsidian output form: " + form));
    }

    private static void emit(int line, OreDictionaryRuleRegistry.Registration event,
            String mapPath, long ticks, List<RecipeItemStack> outputs, List<Integer> chances,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        var identity = new TreeMap<>(event.stack().components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        var ingredient = new RecipeIngredient(new RecipeItemSelector.Item(
            event.stack().itemId(), identity, legacyNbt), event.stack().itemCount());
        String eventIdentity = HexFormat.of().formatHex(
            event.eventId().getBytes(StandardCharsets.UTF_8));
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/obsidian/" + line + "/" + eventIdentity), map,
            List.of(ingredient), outputs, chances, List.of(), List.of(), ticks,
            new EnergyRequirement(energyTypes.apply(map), 16), 0,
            new RecipeFlags(false, legacyNbt.isEmpty(), true));
        output.accept(new Emission(line, event.eventId(), recipe));
    }
}
