// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/**
 * T127G-W-I3 (D101): maps the reviewed Nether surface-rack payloads to their
 * carried item drops. The rack is DECORATIVE CONTENT (R6 boundary, D098): its
 * drops are loose cosmetic items, never an ore registration lane.
 *
 * <p>Three payloads resolve to GT material forms (nether_quartz / glowstone /
 * gloomstone gems). Obsidian / Basalt / Blackstone drop their vanilla blocks.
 * Flint drops the vanilla item. The AncientDebris payloads carry no registered
 * GT material (ancient_debris is parity-by-absence per D098) and therefore drop
 * nothing - the debris content is purely cosmetic loose rock within the rack.
 */
public final class NetherRackDrops {
    private static final MaterialId NETHER_QUARTZ = MaterialId.gt6Modern("nether_quartz");
    private static final MaterialId GLOWSTONE = MaterialId.gt6Modern("glowstone");
    private static final MaterialId GLOOMSTONE = MaterialId.gt6Modern("gloomstone");

    private NetherRackDrops() {
    }

    public static ItemStack single(NetherRackVariant variant) {
        return stack(variant, 1);
    }

    public static ItemStack breakStack(
        NetherRackVariant variant,
        int fortuneLevel,
        RandomSource random
    ) {
        Objects.requireNonNull(random, "random");
        if (fortuneLevel < 0) {
            throw new IllegalArgumentException("Fortune level must not be negative");
        }
        return stack(variant, 1 + random.nextInt(1 + fortuneLevel));
    }

    public static int fortuneLevel(ItemStack tool, RegistryAccess registryAccess) {
        Objects.requireNonNull(tool, "tool");
        Objects.requireNonNull(registryAccess, "registryAccess");
        var fortune = registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FORTUNE);
        return tool.getEnchantmentLevel(fortune);
    }

    public static ItemStack stack(NetherRackVariant variant, int count) {
        Objects.requireNonNull(variant, "variant");
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        return switch (variant) {
            case NETHER_QUARTZ_GEM -> MaterialFormStacks.create(NETHER_QUARTZ, "gem", count);
            case GLOWSTONE_GEM -> MaterialFormStacks.create(GLOWSTONE, "gem", count);
            case GLOOMSTONE_GEM -> MaterialFormStacks.create(GLOOMSTONE, "gem", count);
            case OBSIDIAN_ROCK -> new ItemStack(Items.OBSIDIAN, count);
            case BASALT_ROCK -> new ItemStack(Items.BASALT, count);
            case BLACKSTONE_ROCK -> new ItemStack(Items.BLACKSTONE, count);
            case FLINT -> new ItemStack(Items.FLINT, count);
            case ANCIENT_DEBRIS_RAW_ORE, ANCIENT_DEBRIS_ROCK, EMPTY -> ItemStack.EMPTY;
        };
    }
}
