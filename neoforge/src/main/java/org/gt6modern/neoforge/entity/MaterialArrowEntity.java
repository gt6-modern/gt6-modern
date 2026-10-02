// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.entity.Gt6ArrowSpecs;

/**
 * Material arrow: the modern port of {@code EntityArrow_Material}.
 *
 * <p>The carried payload stack ({@code mArrow}) rides on the vanilla
 * {@code pickupItemStack} machinery (persisted as the {@code item} NBT key,
 * returned on pickup). Picking the arrow up from the ground returns the
 * carried stack. The legacy
 * {@code roundUp(sqrt(v^2) * (getDamage() + max(0, quality - 1)))} damage is
 * assembled from the vanilla {@code ceil(velocity * baseDamage)} hit math by
 * folding the quality bonus into {@code baseDamage} at launch time.
 */
public class MaterialArrowEntity extends AbstractArrow {
    public MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level) {
        super(type, level);
    }

    public MaterialArrowEntity(Level level, LivingEntity shooter, ItemStack payload) {
        this(Gt6EntityTypes.MATERIAL_ARROW.get(), level, shooter, payload);
    }

    public MaterialArrowEntity(Level level, double x, double y, double z, ItemStack payload) {
        this(Gt6EntityTypes.MATERIAL_ARROW.get(), level, x, y, z, payload);
    }

    protected MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level,
        LivingEntity shooter, ItemStack payload) {
        super(type, shooter, level, payload, null);
    }

    protected MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level,
        double x, double y, double z, ItemStack payload) {
        super(type, x, y, z, level, payload, null);
    }

    /** The carried projectile payload (legacy {@code getArrowItem()}). */
    public ItemStack payload() {
        return getPickupItemStackOrigin();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        // payloads are always supplied through the constructor; an entity
        // restored without the item NBT key has nothing to recover.
        return ItemStack.EMPTY;
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        // legacy: (isBurning()?5:0) + 4 * fireAspect, applied in ticks
        int fireAspect = enchantLevel("fire_aspect");
        if (isOnFire() || fireAspect > 0) {
            target.igniteForTicks(Gt6ArrowSpecs.fireDamage(isOnFire(), fireAspect));
        }
    }

    protected int enchantLevel(String enchantmentPath) {
        ItemStack stack = payload();
        if (stack.isEmpty()) return 0;
        RegistryAccess access = level().registryAccess();
        return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .listElements()
            .filter(holder -> holder.key().location().getPath().equals(enchantmentPath))
            .findFirst()
            .map(holder -> stack.getEnchantmentLevel(holder))
            .orElse(0);
    }

    @Override
    public void tick() {
        super.tick();
        // legacy: mTicksAlive++ == 3000 -> setDead()
        if (!level().isClientSide && tickCount >= Gt6ArrowSpecs.ARROW_MAX_LIFETIME_TICKS) {
            discard();
        }
    }
}
