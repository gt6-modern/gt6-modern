// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.gt6modern.core.loot.Gt6LootTables;
import org.gt6modern.core.loot.Gt6VanillaChestLoot;

/**
 * Global loot modifier porting the GAP-7 injection half (pinned legacy
 * {@code 3703e403}, {@code Loader_Loot.java} L410-L552): every vanilla chest
 * table that legacy fed through a {@code ChestGenHooks} category now also
 * rolls the matching GT6 injection pool ({@link Gt6VanillaChestLoot}).
 *
 * <p>Legacy semantics: the GT6 entries shared the single category pool with
 * the vanilla entries; the modern tables are multiple fixed pools, so this
 * modifier appends a separate pool of one to two GT6 picks per chest (the
 * {@code IncreaseDungeonLoot} roll boosts fold into these rolls — see the S4
 * report for the explicit deviation).</p>
 *
 * <p>D-6: guarded entries (MTE coins, ThaumCraft papers, missing form
 * variants) stay in the data and are skipped here at roll time, exactly like
 * the bag rolls.</p>
 */
public final class Gt6ChestInjectionModifier extends LootModifier {

    /** The number of GT6 picks appended per chest (legacy pool-share approximation). */
    static final int MIN_ROLLS = 1;
    static final int MAX_ROLLS = 2;

    public static final MapCodec<Gt6ChestInjectionModifier> CODEC = RecordCodecBuilder.mapCodec(
        instance -> codecStart(instance)
            .and(Codec.STRING.fieldOf("category").forGetter(m -> m.category))
            .apply(instance, Gt6ChestInjectionModifier::new));

    private final String category;

    public Gt6ChestInjectionModifier(LootItemCondition[] conditions, String category) {
        super(conditions);
        this.category = category;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(
        ObjectArrayList<ItemStack> loot, LootContext context) {
        var pool = Gt6VanillaChestLoot.injections(category);
        if (pool.stream().noneMatch(Gt6VanillaChestLoot::resolvable)) {
            // D-6: an empty pool and an all-guarded pool both have nothing to roll.
            return loot;
        }
        RandomSource random = context.getRandom();
        int rolls = MIN_ROLLS + random.nextInt(MAX_ROLLS - MIN_ROLLS + 1);
        for (int roll = 0; roll < rolls; roll++) {
            Gt6LootTables.Roll picked = pick(category, pool, random);
            if (picked == null) {
                continue;
            }
            ItemStack stack = LootRefResolver.resolve(picked.ref());
            if (stack != null) {
                stack.setCount(picked.count());
                loot.add(stack);
            }
        }
        return loot;
    }

    /**
     * One weighted pick over the resolvable injections with the legacy count band.
     *
     * @return the roll, or {@code null} when every entry of the pool is guarded (D-6)
     *     — the caller skips that roll rather than failing the loot table
     */
    static Gt6LootTables.Roll pick(String category,
        java.util.List<Gt6VanillaChestLoot.Injection> pool, RandomSource random) {
        java.util.List<Gt6VanillaChestLoot.Injection> resolvable = pool.stream()
            .filter(Gt6VanillaChestLoot::resolvable).toList();
        if (resolvable.isEmpty()) {
            return null;
        }
        long totalWeight = 0;
        for (Gt6VanillaChestLoot.Injection injection : resolvable) {
            totalWeight += injection.weight();
        }
        long threshold = (long) (random.nextDouble() * totalWeight);
        long cumulative = 0;
        Gt6VanillaChestLoot.Injection chosen = resolvable.get(resolvable.size() - 1);
        for (Gt6VanillaChestLoot.Injection injection : resolvable) {
            cumulative += injection.weight();
            if (threshold < cumulative) {
                chosen = injection;
                break;
            }
        }
        long band = chosen.maxCount() - chosen.minCount() + 1;
        int count = (int) (chosen.minCount() + (long) (random.nextDouble() * band));
        return new Gt6LootTables.Roll(category, chosen.ref(), count);
    }

    /** The vanilla table ids this modifier family is bound to (for tests). */
    public static ResourceLocation vanillaTable(String category) {
        return ResourceLocation.parse(Gt6VanillaChestLoot.VANILLA_TABLES.get(category));
    }
}
