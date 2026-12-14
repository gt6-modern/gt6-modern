// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Shared Fortune resolution and drop-count roll for the ground-indicator block
 * families (surface rock, stone-layer indicator rock, nether rack, surface stick).
 */
final class GroundIndicatorDrops {
    private GroundIndicatorDrops() {
    }

    static int fortuneLevel(ItemStack tool, RegistryAccess registryAccess) {
        Objects.requireNonNull(tool, "tool");
        Objects.requireNonNull(registryAccess, "registryAccess");
        var fortune = registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FORTUNE);
        return tool.getEnchantmentLevel(fortune);
    }

    /** A null tool is the bare hand: no Fortune. */
    static int fortuneOrZero(ItemStack tool, RegistryAccess registryAccess) {
        return tool == null ? 0 : fortuneLevel(tool, registryAccess);
    }

    /**
     * Rolls the legacy {@code rng(1 + Fortune)} bound. The caller then feeds the
     * roll into {@code SurfaceRockHarvest.breakDropCount(fortuneLevel, roll)}.
     */
    static int roll(RandomSource random, int fortuneLevel) {
        Objects.requireNonNull(random, "random");
        if (fortuneLevel < 0) {
            throw new IllegalArgumentException("Fortune level must not be negative");
        }
        return random.nextInt(fortuneLevel + 1);
    }
}
