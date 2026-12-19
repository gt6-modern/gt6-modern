// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Pinned RecipeMapFurnace dry, ordinary baseline: two named native ore inputs only. */
public final class B02OvenSmeltingNativeDomain {
    private static final String DOMAIN = "b02_oven_ordinary_smelting";
    private static boolean registered;

    private B02OvenSmeltingNativeDomain() {}

    static synchronized void register() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerReloadingDomain(DOMAIN, ignored -> List.of());
        // Observe the final staged smelting table, after the source native edits.
        NativeRecipeEdits.registerDomain(DOMAIN, Integer.MAX_VALUE,
            () -> List.of(B02OvenSmeltingNativeDomain::stage));
        registered = true;
    }

    /** Read-only staging operation; also used by the two-generation server test. */
    public static void stage(NativeRecipeEdits.Editor editor) {
        var adapter = new ItemStackRecipeAdapter();
        var result = List.of(Items.RAW_IRON, Items.RAW_COPPER).stream().flatMap(item -> {
            var id = NamespacedId.parse(BuiltInRegistries.ITEM.getKey(item).toString());
            return editor.ordinarySmeltingResult(new ItemStack(item))
                .flatMap(stack -> adapter.toRecipeInput(stack, editor.registryAccess()))
                .map(stack -> new UniversalProcessingRecipe(RecipeId.gt6Modern("b02/oven/ordinary/" + id.path()),
                    StarterRecipeMaps.FURNACE, List.of(new RecipeIngredient(new RecipeItemSelector.Item(id, Map.of()), 1)),
                    List.of(stack), List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0, new RecipeFlags(false, true, true)))
                .stream();
        }).toList();
        editor.stageReloadingDomain(DOMAIN, result);
    }
}
