// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.SurfaceRockHarvest;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Maps the four persisted surface-rock variants to their exact carried item payloads. */
public final class SurfaceRockDrops {
    private static final MaterialId STONE = MaterialId.gt6Modern("stone");
    private static final MaterialId METEORIC_IRON =
        MaterialId.gt6Modern("meteoric_iron");

    private SurfaceRockDrops() {
    }

    public static ItemStack single(SurfaceRockVariant variant) {
        return stack(variant, 1);
    }

    public static ItemStack breakStack(
        SurfaceRockVariant variant,
        int fortuneLevel,
        RandomSource random
    ) {
        Objects.requireNonNull(random, "random");
        if (fortuneLevel < 0) {
            throw new IllegalArgumentException("Fortune level must not be negative");
        }
        return breakStack(variant, fortuneLevel, random.nextInt(fortuneLevel + 1));
    }

    /** Deterministic seam used to lock the legacy {@code 1 + rng(1 + Fortune)} rule. */
    public static ItemStack breakStack(
        SurfaceRockVariant variant,
        int fortuneLevel,
        int randomRoll
    ) {
        return stack(
            variant,
            SurfaceRockHarvest.breakDropCount(fortuneLevel, randomRoll)
        );
    }

    public static int fortuneLevel(
        ItemStack tool,
        RegistryAccess registryAccess
    ) {
        Objects.requireNonNull(tool, "tool");
        Objects.requireNonNull(registryAccess, "registryAccess");
        var fortune = registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FORTUNE);
        return tool.getEnchantmentLevel(fortune);
    }

    public static ItemStack stack(SurfaceRockVariant variant, int count) {
        Objects.requireNonNull(variant, "variant");
        if (count <= 0) {
            throw new IllegalArgumentException("Surface-rock payload count must be positive");
        }
        return switch (variant) {
            case STONE_ROCK -> MaterialFormStacks.create(STONE, "rock_gt", count);
            case FLINT -> new ItemStack(Items.FLINT, count);
            case METEORIC_IRON_ROCK ->
                MaterialFormStacks.create(METEORIC_IRON, "rock_gt", count);
            case METEORIC_IRON_RAW_ORE ->
                MaterialFormStacks.create(METEORIC_IRON, "ore_raw", count);
        };
    }
}
