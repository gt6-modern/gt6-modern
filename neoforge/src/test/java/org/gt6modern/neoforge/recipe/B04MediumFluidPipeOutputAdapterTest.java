// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B04: the native pipe_medium form resolver output must adapt to the real medium pipe item
 * with count 2 and no material data component.
 */
public final class B04MediumFluidPipeOutputAdapterTest {

    private static final String[] PIPE_IDS = new String[]{
            "gt6modern:transport/fluid_pipe/26162",
            "gt6modern:transport/fluid_pipe/26202",
            "gt6modern:transport/fluid_pipe/26302",
            "gt6modern:transport/fluid_pipe/26382",
    };

    @Test
    public void mediumPipeResolverOutputsAdaptToRealItems() {
        RegistryAccess access =
                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        record Target(MaterialId material, NamespacedId id){}
        List<Target> targets=List.of(
            new Target(MaterialId.gt6Modern("stainless_steel"),NamespacedId.parse("gt6modern:transport/fluid_pipe/26162")),
            new Target(MaterialId.gt6Modern("tungsten"),NamespacedId.parse("gt6modern:transport/fluid_pipe/26202")),
            new Target(MaterialId.gt6Modern("adamantium"),NamespacedId.parse("gt6modern:transport/fluid_pipe/26302")),
            new Target(MaterialId.gt6Modern("draconium"),NamespacedId.parse("gt6modern:transport/fluid_pipe/26382")));
        for (var target : targets) {
            String id = target.id().toString();
            ResourceLocation key = ResourceLocation.parse(id);
            MaterialId material = target.material();
            var resolved = CatalogRecipeFormResolver
                    .resolve(material, "pipe_medium", 2)
                    .orElseThrow();
            ItemStack adapted = new ItemStackRecipeAdapter()
                    .toMinecraftOutput(resolved, access);

            Item expected = BuiltInRegistries.ITEM.get(key);
            assertTrue(expected != null && expected != net.minecraft.world.item.Items.AIR,
                    "missing registered item " + id);
            assertEquals(expected, adapted.getItem(), "item mismatch for " + id);
            assertEquals(2, adapted.getCount(), "count mismatch for " + id);
            assertFalse(adapted.has(Gt6DataComponents.MATERIAL_ID.get()),
                    "unexpected material component for " + id);
        }
    }
}
