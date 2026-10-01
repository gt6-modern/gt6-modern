// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.entity.Gt6ArrowSpecs;
import org.gt6modern.neoforge.entity.MaterialArrowEntity;
import org.gt6modern.neoforge.entity.PotionArrowEntity;

/**
 * Launchable GT arrow item: the modern port of {@code Behavior_Arrow}'s
 * projectile half. The spec carries the legacy speed multiplier, precision
 * and base damage; the dispenser behavior (ProjectileDispenseBehavior)
 * supplies the legacy 1.10x boost and 6.0 inaccuracy.
 */
public class Gt6ArrowItem extends ArrowItem {
    private final Gt6ArrowSpecs.ArrowSpec spec;
    private final boolean potion;

    public Gt6ArrowItem(Gt6ArrowSpecs.ArrowSpec spec, boolean potion, Properties properties) {
        super(properties);
        this.spec = spec;
        this.potion = potion;
    }

    public Gt6ArrowSpecs.ArrowSpec spec() {
        return spec;
    }

    public boolean isPotionArrow() {
        return potion;
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        if (potion) {
            return new PotionArrowEntity(level, shooter, stack, java.util.List.of());
        }
        return new MaterialArrowEntity(level, shooter, stack);
    }
}
