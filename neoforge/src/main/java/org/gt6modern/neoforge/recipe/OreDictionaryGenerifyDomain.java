// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.OreDictionaryGenerifyRecipe;
import org.gt6modern.core.recipe.rule.OreDictionaryRuleRegistry;

/** Lowers source-defined wood entries to the canonical GT wood-palette Generifier targets. */
public final class OreDictionaryGenerifyDomain {
    private static final ResourceLocation PLANKS = ResourceLocation.parse("gt6modern:planks");
    private static final ResourceLocation PLANKS_SLAB =
        ResourceLocation.parse("gt6modern:planks_slab");
    private static final BlockItemStateProperties WOOD_VARIANT =
        new BlockItemStateProperties(Map.of("variant", "9"));

    private OreDictionaryGenerifyDomain() {}

    /** Pure projection for a caller-owned prepared-domain listener. */
    public static Optional<UniversalProcessingRecipe> project(
            OreDictionaryRuleRegistry.Registration registration,
            HolderLookup.Provider registries, EnergyTypeId energyType) {
        if (registration == null || registries == null || energyType == null) {
            return Optional.empty();
        }
        Target target = switch (registration.name()) {
            case "plankWood" -> new Target(PLANKS, 211);
            case "slabWood" -> new Target(PLANKS_SLAB, 295);
            default -> null;
        };
        if (target == null) return Optional.empty();

        return BuiltInRegistries.ITEM.getOptional(target.itemId())
            .filter(item -> item != Items.AIR)
            .flatMap(item -> {
                var targetStack = new ItemStack(item);
                targetStack.set(DataComponents.BLOCK_STATE, WOOD_VARIANT);
                return new ItemStackRecipeAdapter().toRecipeInput(targetStack, registries);
            })
            .flatMap(targetStack -> OreDictionaryGenerifyRecipe.project(
                registration.stack(), targetStack, target.sourceLine(),
                registration.eventId(), energyType));
    }

    private record Target(ResourceLocation itemId, int sourceLine) {}
}
