// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.entity.Gt6ArrowSpecs;

/**
 * Material arrow: the modern port of {@code EntityArrow_Material}.
 *
 * <p>The carried arrow stack ({@code mArrow}) is the projectile payload; the
 * material quality bonus is folded into {@code baseDamage} by the launcher
 * (Gt6ArrowItem), matching the legacy
 * {@code roundUp(sqrt(v^2) * (getDamage() + max(0, quality - 1)))} formula.
 * Picking the arrow up from the ground returns the carried stack.
 */
public class MaterialArrowEntity extends AbstractArrow {
    protected ItemStack arrowStack = ItemStack.EMPTY;

    public MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level) {
        super(type, level);
    }

    public MaterialArrowEntity(Level level, LivingEntity shooter, ItemStack arrowStack) {
        this(Gt6EntityTypes.MATERIAL_ARROW.get(), level, shooter, arrowStack);
    }

    public MaterialArrowEntity(Level level, double x, double y, double z) {
        this(Gt6EntityTypes.MATERIAL_ARROW.get(), level, x, y, z);
    }

    protected MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level,
        LivingEntity shooter, ItemStack arrowStack) {
        super(type, shooter, level);
        setArrowStack(arrowStack);
    }

    protected MaterialArrowEntity(EntityType<? extends MaterialArrowEntity> type, Level level,
        double x, double y, double z) {
        super(type, x, y, z, level);
    }

    public void setArrowStack(ItemStack stack) {
        this.arrowStack = stack == null ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public ItemStack getArrowStack() {
        return arrowStack;
    }

    @Override
    protected ItemStack getPickupItem() {
        return arrowStack.copy();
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
        if (arrowStack.isEmpty()) return 0;
        RegistryAccess access = level().registryAccess();
        return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .listElements()
            .filter(holder -> holder.key().location().getPath().equals(enchantmentPath))
            .findFirst()
            .map(holder -> arrowStack.getEnchantmentLevel(holder.value()))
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!arrowStack.isEmpty()) {
            Tag stackTag = arrowStack.save(registryAccess());
            tag.put("mArrow", stackTag);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("mArrow")) {
            arrowStack = ItemStack.parseOptional(registryAccess(), tag.getCompound("mArrow"));
        } else {
            arrowStack = ItemStack.EMPTY;
        }
    }
}
