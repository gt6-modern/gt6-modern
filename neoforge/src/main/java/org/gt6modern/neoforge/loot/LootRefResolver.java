// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.loot.Gt6LootTables;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * Runtime resolution of a pure {@link Gt6LootTables.LootRef} onto the live
 * registry. Returns {@code null} when the referenced item does not exist on
 * this install — the D-6 load-time guard: guarded entries stay in the core
 * catalog data and are simply skipped when rolling or generating.
 */
public final class LootRefResolver {

    /** Resolves the ref to a fresh stack of count 1, or null when unresolvable. */
    public static ItemStack resolve(Gt6LootTables.LootRef ref) {
        return switch (ref) {
            case Gt6LootTables.VanillaRef vanilla -> item("minecraft", vanilla.path());
            case Gt6LootTables.ModernRef modern -> item(Gt6ModernCore.MOD_ID, modern.path());
            case Gt6LootTables.FormMaterialRef form -> formMaterial(form);
            case Gt6LootTables.ExternalModRef external -> null;
            case Gt6LootTables.UnavailableRef unavailable -> null;
        };
    }

    private static ItemStack item(String namespace, String path) {
        var item = BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath(namespace, path));
        if (item == null || item == Items.AIR) {
            return null;
        }
        return new ItemStack(item);
    }

    private static ItemStack formMaterial(Gt6LootTables.FormMaterialRef ref) {
        var supplier = Gt6Items.catalogFormItems().get(ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, MaterialFormKeys.FORM_PATH_PREFIX + ref.form()));
        if (supplier == null) {
            return null;
        }
        ItemStack stack = new ItemStack(supplier.get());
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + ref.material());
        return stack;
    }

    private LootRefResolver() {
    }
}
