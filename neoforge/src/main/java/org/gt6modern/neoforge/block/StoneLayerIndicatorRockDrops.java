// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.SurfaceRockHarvest;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Validated material-backed payload boundary for stone-layer indicator rocks. */
public final class StoneLayerIndicatorRockDrops {
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();
    private static final String ROCK_FORM = "rock_gt";

    private StoneLayerIndicatorRockDrops() {
    }

    public static boolean supports(MaterialId material) {
        return material != null && CATALOG.supports(material, ROCK_FORM);
    }

    public static ItemStack single(MaterialId material) {
        return stack(material, 1);
    }

    public static ItemStack breakStack(
        MaterialId material,
        int fortuneLevel,
        RandomSource random
    ) {
        Objects.requireNonNull(random, "random");
        if (fortuneLevel < 0) {
            throw new IllegalArgumentException("Fortune level must not be negative");
        }
        return breakStack(material, fortuneLevel, random.nextInt(fortuneLevel + 1));
    }

    static ItemStack breakStack(MaterialId material, int fortuneLevel, int randomRoll) {
        return stack(material, SurfaceRockHarvest.breakDropCount(fortuneLevel, randomRoll));
    }

    public static int fortuneLevel(ItemStack tool, RegistryAccess registryAccess) {
        Objects.requireNonNull(tool, "tool");
        Objects.requireNonNull(registryAccess, "registryAccess");
        var fortune = registryAccess.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FORTUNE);
        return tool.getEnchantmentLevel(fortune);
    }

    static ItemStack stack(MaterialId material, int count) {
        Objects.requireNonNull(material, "material");
        if (!supports(material)) {
            throw new IllegalArgumentException("Unsupported indicator-rock material: " + material);
        }
        if (count <= 0) {
            throw new IllegalArgumentException("Indicator-rock payload count must be positive");
        }
        return MaterialFormStacks.create(material, ROCK_FORM, count);
    }
}
