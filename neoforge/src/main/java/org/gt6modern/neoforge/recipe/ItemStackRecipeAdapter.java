// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.gt6modern.neoforge.tag.MaterialFormTagResolver;

/** Translates live Minecraft item/tag state to and from pure-core recipe stacks. */
public final class ItemStackRecipeAdapter {
    private final Function<ItemStack, Optional<MaterialFormVariant>> inputResolver;
    private final Function<MaterialFormVariant, Optional<? extends Item>> outputResolver;

    public ItemStackRecipeAdapter() {
        this(MaterialFormTagResolver::resolve, ItemStackRecipeAdapter::findStarterItem);
    }

    ItemStackRecipeAdapter(
        Function<ItemStack, Optional<MaterialFormVariant>> inputResolver,
        Function<MaterialFormVariant, Optional<? extends Item>> outputResolver
    ) {
        this.inputResolver = Objects.requireNonNull(inputResolver, "inputResolver");
        this.outputResolver = Objects.requireNonNull(outputResolver, "outputResolver");
    }

    public Optional<MaterialFormStack> toCoreInput(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        int count = stack.getCount();
        if (count <= 0) {
            throw new IllegalArgumentException("Minecraft input stack count must be positive");
        }
        return inputResolver.apply(stack).map(variant -> new MaterialFormStack(variant, count));
    }

    public ItemStack toMinecraftOutput(MaterialFormStack output) {
        Objects.requireNonNull(output, "output");
        Item item = outputResolver.apply(output.variant()).orElseThrow(
            () -> new IllegalArgumentException(
                "No starter Minecraft Item for recipe output "
                    + output.variant().materialId() + '/' + output.variant().formId()
            )
        );
        long count = output.itemCount();
        if (count > Integer.MAX_VALUE || count > item.getDefaultMaxStackSize()) {
            throw new IllegalArgumentException(
                "Recipe output count " + count + " exceeds Item stack limit "
                    + item.getDefaultMaxStackSize()
            );
        }
        return new ItemStack(item, Math.toIntExact(count));
    }

    private static Optional<? extends Item> findStarterItem(MaterialFormVariant variant) {
        ResourceLocation itemId = RegistryNames.materialFormItem(variant);
        Supplier<? extends Item> supplier = Gt6Items.materialFormItems().get(itemId);
        return supplier == null ? Optional.empty() : Optional.of(supplier.get());
    }
}
