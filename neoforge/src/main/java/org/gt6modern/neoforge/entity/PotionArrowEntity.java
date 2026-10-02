// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.entity.Gt6ArrowSpecs;

/**
 * Potion arrow: the modern port of {@code EntityArrow_Potion}.
 *
 * <p>Carries the legacy quartet array (effect id, duration ticks, level,
 * chance 1-100) and applies each effect on entity hit with the legacy
 * {@code nextInt(100) < chance} roll. The arrow breaks on impact (legacy
 * {@code breaksOnImpact() == true}) and is never recovered whole. Effect ids
 * are the modern MobEffect registry ids (a documented deviation from the
 * legacy 1.7-era numeric ids).
 */
public class PotionArrowEntity extends MaterialArrowEntity {
    private List<Gt6ArrowSpecs.PotionQuartet> potions = List.of();

    public PotionArrowEntity(EntityType<? extends PotionArrowEntity> type, Level level) {
        super(type, level);
    }

    public PotionArrowEntity(Level level, LivingEntity shooter, ItemStack payload,
        List<Gt6ArrowSpecs.PotionQuartet> potions) {
        super(Gt6EntityTypes.POTION_ARROW.get(), level, shooter, payload);
        this.potions = List.copyOf(potions);
    }

    public PotionArrowEntity(Level level, double x, double y, double z, ItemStack payload,
        List<Gt6ArrowSpecs.PotionQuartet> potions) {
        super(Gt6EntityTypes.POTION_ARROW.get(), level, x, y, z, payload);
        this.potions = List.copyOf(potions);
    }

    public List<Gt6ArrowSpecs.PotionQuartet> getPotions() {
        return potions;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        // legacy breaksOnImpact(): the arrow dies on the first block hit
        discard();
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        for (Gt6ArrowSpecs.PotionQuartet quartet : potions) {
            // legacy EntityArrow_Potion L82: RNGSUS.nextInt(100) < chance
            // (inlined: RandomSource does not extend java.util.random.RandomGenerator)
            if (random.nextInt(100) < quartet.chancePercent()) {
                applyEffect(target, quartet);
            }
        }
    }

    private void applyEffect(LivingEntity target, Gt6ArrowSpecs.PotionQuartet quartet) {
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.byId(quartet.effectId());
        if (effect != null) {
            target.addEffect(new MobEffectInstance(
                Holder.direct(effect), quartet.durationTicks(), quartet.level()));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        int[] flattened = new int[potions.size() * 4];
        for (int i = 0; i < potions.size(); i++) {
            Gt6ArrowSpecs.PotionQuartet quartet = potions.get(i);
            flattened[i * 4] = quartet.effectId();
            flattened[i * 4 + 1] = quartet.durationTicks();
            flattened[i * 4 + 2] = quartet.level();
            flattened[i * 4 + 3] = quartet.chancePercent();
        }
        tag.putIntArray("mPotions", flattened);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int[] flattened = tag.getIntArray("mPotions");
        List<Gt6ArrowSpecs.PotionQuartet> loaded = new ArrayList<>();
        for (int i = 0; i + 3 < flattened.length; i += 4) {
            loaded.add(new Gt6ArrowSpecs.PotionQuartet(
                flattened[i], flattened[i + 1], flattened[i + 2], flattened[i + 3]));
        }
        potions = loaded;
    }
}
