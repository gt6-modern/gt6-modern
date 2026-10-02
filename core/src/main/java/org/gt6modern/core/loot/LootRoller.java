// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Pure weighted roller for the GT6 loot tables, porting the legacy
 * {@code ChestGenHooks.getOneItem} semantics (weighted entry pick over the
 * resolvable entries, then a uniform stack size in the entry's
 * {@code [minCount, maxCount]} band).
 *
 * <p>D-6: guarded entries ({@code ExternalModRef}, {@code UnavailableRef},
 * material-missing form refs) are filtered at roll time — they stay in the
 * {@link Gt6LootTables} data — so the roll distribution is exactly the legacy
 * weight distribution restricted to the items that exist in this install.</p>
 */
public final class LootRoller {

    /**
     * One weighted pick from the table; empty when the table has no
     * resolvable entries on this install.
     */
    public static List<Gt6LootTables.Roll> rollTable(Gt6LootTables.LootTable table,
        RandomGenerator random) {
        List<Gt6LootTables.LootEntry> pool = table.entries().stream()
            .filter(Gt6LootTables::resolvable)
            .toList();
        if (pool.isEmpty()) {
            return List.of();
        }
        long totalWeight = pool.stream().mapToLong(Gt6LootTables.LootEntry::weight).sum();
        Gt6LootTables.LootEntry picked = pick(pool, totalWeight, random.nextDouble());
        long band = picked.maxCount() - picked.minCount() + 1;
        int count = (int) (picked.minCount() + (long) (random.nextDouble() * band));
        return List.of(new Gt6LootTables.Roll(table.name(), picked.ref(), count));
    }

    /**
     * The bag behavior ({@code Behavior_Drop_Loot}): one roll per mapped
     * table, in the order the legacy constructor listed them.
     */
    public static List<Gt6LootTables.Roll> rollBag(RandomGenerator random,
        Gt6LootTables.LootTable... tables) {
        List<Gt6LootTables.Roll> rolls = new ArrayList<>();
        for (Gt6LootTables.LootTable table : tables) {
            rolls.addAll(rollTable(table, random));
        }
        return List.copyOf(rolls);
    }

    private static Gt6LootTables.LootEntry pick(List<Gt6LootTables.LootEntry> pool,
        long totalWeight, double uniform) {
        long threshold = (long) (uniform * totalWeight);
        long cumulative = 0;
        for (Gt6LootTables.LootEntry entry : pool) {
            cumulative += entry.weight();
            if (threshold < cumulative) {
                return entry;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private LootRoller() {
    }
}
