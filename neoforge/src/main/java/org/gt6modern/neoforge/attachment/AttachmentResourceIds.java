// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.registry.NamespacedId;

/** Converts current registry identities into platform-neutral filter subjects. */
public final class AttachmentResourceIds {
    private AttachmentResourceIds() {
    }

    public static NamespacedId item(ItemStack stack) {
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot identify an empty ItemStack");
        }
        return namespaced(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static NamespacedId fluid(FluidStack stack) {
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot identify an empty FluidStack");
        }
        return namespaced(BuiltInRegistries.FLUID.getKey(stack.getFluid()));
    }

    private static NamespacedId namespaced(ResourceLocation id) {
        return new NamespacedId(id.getNamespace(), id.getPath());
    }
}
