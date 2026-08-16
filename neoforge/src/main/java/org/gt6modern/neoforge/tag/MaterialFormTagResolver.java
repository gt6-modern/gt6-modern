// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.form.MaterialFormVariant;

/** Resolves current tag membership to a stable core recipe identity. */
public final class MaterialFormTagResolver {
    private MaterialFormTagResolver() {
    }

    public static Optional<MaterialFormVariant> resolve(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return resolve(stack::is);
    }

    public static Optional<MaterialFormVariant> resolve(
        Predicate<TagKey<Item>> membership
    ) {
        Objects.requireNonNull(membership, "membership");
        MaterialFormVariant match = null;
        for (MaterialFormItemTag entry : StarterMaterialFormTags.entries()) {
            if (!membership.test(entry.tag())) {
                continue;
            }
            if (match != null) {
                throw new IllegalArgumentException(
                    "Item belongs to multiple starter material/form tags: "
                        + match + " and " + entry.registration().variant()
                );
            }
            match = entry.registration().variant();
        }
        return Optional.ofNullable(match);
    }
}
