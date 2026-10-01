// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import javax.annotation.Nullable;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.entity.Gt6ArrowSpecs;
import org.gt6modern.neoforge.entity.MaterialArrowEntity;
import org.gt6modern.neoforge.entity.PotionArrowEntity;

/**
 * Launchable GT arrow item: the modern port of {@code Behavior_Arrow}'s
 * projectile half. Implements {@link ProjectileItem} so the vanilla
 * {@code ProjectileDispenseBehavior} applies the legacy dispenser launch
 * numbers directly — its DEFAULT config carries power 1.1 (legacy
 * {@code speed * 1.10F}) and uncertainty 6.0 (legacy precision 6.0).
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
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter,
        @Nullable ItemStack weapon) {
        if (potion) {
            return new PotionArrowEntity(level, shooter, ammo.copyWithCount(1), List.of());
        }
        return new MaterialArrowEntity(level, shooter, ammo.copyWithCount(1));
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack ammo, Direction direction) {
        MaterialArrowEntity arrow = potion
            ? new PotionArrowEntity(level, position.x(), position.y(), position.z(),
                ammo.copyWithCount(1), List.of())
            : new MaterialArrowEntity(level, position.x(), position.y(), position.z(),
                ammo.copyWithCount(1));
        arrow.setBaseDamage(spec.baseDamage());
        return arrow;
    }
}
