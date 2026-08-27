// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Exact {@code BlockCrystalOres} L68-L76 raw-ore and XP rules. */
public final class NetherCrystalOreDrops {
    private NetherCrystalOreDrops() { }
    public static int count(int fortune, int roll) {
        if (fortune < 0 || roll < 0 || (fortune > 0 && roll >= fortune * 2 + 2)) {
            throw new IllegalArgumentException("Invalid crystal Fortune roll");
        }
        return fortune == 0 ? 2 : 2 + roll;
    }
    public static int count(int fortune, RandomSource random) {
        Objects.requireNonNull(random, "random");
        return fortune == 0 ? 2 : count(fortune, random.nextInt(fortune * 2 + 2));
    }
    public static int xp(int roll) {
        if (roll < 0 || roll >= 4) throw new IllegalArgumentException("Invalid crystal XP roll");
        return 3 + roll;
    }
    public static ItemStack rawOre(String material, int fortune, RandomSource random) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), "ore_raw", count(fortune, random));
    }
}
