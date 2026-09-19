// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Codec boundary for metadata-bearing outputs in the fixed vanilla machine slice. */
class VanillaFixedMachineSerializationTest {
    @Test
    void unboxedLegacyPlankVariantReachesTheMinecraftOutputPatch() {
        var source = VanillaFixedMachineRuleDefinitions.all().stream()
            .filter(recipe -> recipe.id().value().path().contains("source_0965/unboxinator"))
            .findFirst().orElseThrow().itemOutputs().stream()
            .filter(output -> output.itemId().equals(NamespacedId.parse("gt6modern:planks")))
            .findFirst().orElseThrow();
        var blockState = NamespacedId.parse("minecraft:block_state");
        assertEquals("{\"variant\":\"9\"}", source.componentPatch().added().get(blockState));

        // Exercise the real output adapter with a built-in carrier so this focused test does not
        // depend on NeoForge's deferred GT item registration lifecycle.
        var serializable = new RecipeItemStack(NamespacedId.parse("minecraft:oak_planks"),
            source.itemCount(), Set.of(), source.components(), source.componentPatch(), Optional.empty());
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var live = new ItemStackRecipeAdapter().toMinecraftOutput(serializable, registries);
        assertEquals(Items.OAK_PLANKS, live.getItem());
        assertEquals(new BlockItemStateProperties(java.util.Map.of("variant", "9")),
            live.get(DataComponents.BLOCK_STATE));
    }
}
