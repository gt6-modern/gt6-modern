// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.OreDictionaryBookRules;
import org.gt6modern.core.recipe.rule.OreDictionaryRuleRegistry;
import org.gt6modern.core.registry.NamespacedId;

/** Reload-owned modern snapshot of the legacy book/record texture-tier side effect. */
public final class OreDictionaryBookRegistry {
    /** Non-OreDict entries are currently empty; every prepare starts from this authority. */
    private static final Map<NamespacedId, Integer> BASE_ENTRIES = Map.of();
    private static volatile Map<NamespacedId, Integer> entries = BASE_ENTRIES;

    private OreDictionaryBookRegistry() {}

    static Prepared prepare(HolderLookup.Provider registries) {
        var adapter = new ItemStackRecipeAdapter();
        List<RecipeItemStack> records = BuiltInRegistries.ITEM.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(Map.Entry::getValue)
            .map(ItemStack::new)
            .filter(stack -> stack.has(DataComponents.JUKEBOX_PLAYABLE))
            .map(stack -> adapter.toRecipeInput(stack, registries).orElseThrow())
            .toList();
        return prepareSource(records, BASE_ENTRIES);
    }

    static Prepared prepareSource(Collection<RecipeItemStack> records,
            Map<NamespacedId, Integer> baseEntries) {
        var proposed = new TreeMap<NamespacedId, Integer>(Map.copyOf(baseEntries));
        var source = new OreDictionaryRuleRegistry();
        OreDictionaryBookRules.install(source,
            stack -> proposed.containsKey(stack.itemId()),
            registration -> proposed.putIfAbsent(
                registration.stack().itemId(), registration.tier()));
        for (RecipeItemStack record : List.copyOf(records)) {
            source.register("music-disc:" + record.itemId(), "record", record);
        }
        return new Prepared(proposed);
    }

    static void publish(Prepared prepared) {
        entries = prepared.entries();
    }

    public static OptionalInt tier(ItemStack stack) {
        if (stack.isEmpty()) return OptionalInt.empty();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Integer tier = entries.get(NamespacedId.parse(id.toString()));
        return tier == null ? OptionalInt.empty() : OptionalInt.of(tier);
    }

    static OptionalInt tier(RecipeItemStack stack) {
        Integer tier = entries.get(stack.itemId());
        return tier == null ? OptionalInt.empty() : OptionalInt.of(tier);
    }

    record Prepared(Map<NamespacedId, Integer> entries) {
        Prepared { entries = Map.copyOf(entries); }
    }
}
