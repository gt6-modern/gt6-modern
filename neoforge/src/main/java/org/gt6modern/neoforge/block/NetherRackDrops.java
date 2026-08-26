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
import org.gt6modern.core.worldgen.SurfaceRockHarvest;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/**
 * T127G-W-I3b (D102): maps the reviewed Nether surface-rack payloads to their
 * carried item drops. The rack is DECORATIVE CONTENT (R6 boundary, D098): its
 * drops are loose cosmetic items, never an ore registration lane.
 *
 * <p>Nether Quartz unifies to the vanilla quartz item; Glowstone and
 * Gloomstone use their reviewed {@code gem} forms. Obsidian / Basalt /
 * Blackstone / Ancient Debris use the
 * existing component-backed {@code rock_gt} form, while the reviewed debris
 * raw-ore branch uses {@code ore_raw}. Flint uses its vanilla item identity.
 * These decorative payloads do not create an ore-worldgen registration lane.
 */
public final class NetherRackDrops {
    private static final MaterialId GLOWSTONE = MaterialId.gt6Modern("glowstone");
    private static final MaterialId GLOOMSTONE = MaterialId.gt6Modern("gloomstone");
    private static final MaterialId OBSIDIAN = MaterialId.gt6Modern("obsidian");
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");
    private static final MaterialId BLACKSTONE = MaterialId.gt6Modern("blackstone");
    private static final MaterialId ANCIENT_DEBRIS =
        MaterialId.gt6Modern("ancient_debris");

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
        return breakStack(variant, fortuneLevel, random.nextInt(1 + fortuneLevel));
    }

    /** Deterministic seam for legacy {@code 1 + rng(1 + Fortune)}. */
    public static ItemStack breakStack(
        NetherRackVariant variant,
        int fortuneLevel,
        int randomRoll
    ) {
        return stack(
            variant,
            SurfaceRockHarvest.breakDropCount(fortuneLevel, randomRoll)
        );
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
            throw new IllegalArgumentException("Nether-rack payload count must be positive");
        }
        return switch (variant) {
            // Legacy OP.gem/MT.NetherQuartz unifies to the vanilla quartz item;
            // the reviewed catalog deliberately has no nether_quartz/gem form.
            case NETHER_QUARTZ_GEM -> new ItemStack(Items.QUARTZ, count);
            case GLOWSTONE_GEM -> MaterialFormStacks.create(GLOWSTONE, "gem", count);
            case GLOOMSTONE_GEM -> MaterialFormStacks.create(GLOOMSTONE, "gem", count);
            case OBSIDIAN_ROCK -> MaterialFormStacks.create(OBSIDIAN, "rock_gt", count);
            case BASALT_ROCK -> MaterialFormStacks.create(BASALT, "rock_gt", count);
            case BLACKSTONE_ROCK -> MaterialFormStacks.create(BLACKSTONE, "rock_gt", count);
            case FLINT -> new ItemStack(Items.FLINT, count);
            case ANCIENT_DEBRIS_RAW_ORE ->
                MaterialFormStacks.create(ANCIENT_DEBRIS, "ore_raw", count);
            case ANCIENT_DEBRIS_ROCK ->
                MaterialFormStacks.create(ANCIENT_DEBRIS, "rock_gt", count);
            case EMPTY -> ItemStack.EMPTY;
        };
    }
}
