// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.entity;

import java.util.random.RandomGenerator;

/**
 * Legacy-fidelity projectile specs for the GT6 arrow family.
 *
 * <p>Source of truth: {@code gregtech/items/behaviors/Behavior_Arrow.java}
 * (wooden speed 1.00x, plastic speed 1.50x, precision 6.0, dispenser launch
 * at {@code speed * 1.10}), {@code gregtech/entities/projectiles/
 * EntityArrow_Material.java} (material damage, fire, knockback, lifetimes) and
 * {@code gregtech/entities/projectiles/EntityArrow_Potion.java} (potion
 * quartet and the {@code nextInt(100) < chance} application roll).
 */
public final class Gt6ArrowSpecs {
    public record ArrowSpec(String id, double speedMultiplier, double precision,
        double baseDamage, boolean breaksOnImpact) {}

    /** Behavior_Arrow.DEFAULT_WOODEN. */
    public static final ArrowSpec WOODEN =
        new ArrowSpec("wooden", 1.00, 6.0, 2.0, false);
    /** Behavior_Arrow.DEFAULT_PLASTIC. */
    public static final ArrowSpec PLASTIC =
        new ArrowSpec("plastic", 1.50, 6.0, 2.0, false);
    /** EntityArrow_Potion: breaks on impact and deals the reduced 1-half-heart regular hit. */
    public static final ArrowSpec POTION =
        new ArrowSpec("potion", 1.00, 6.0, 0.5, true);

    /** legacy onDispense: {@code mSpeedMultiplier * 1.10F}. */
    public static final double DISPENSE_SPEED_BOOST = 1.10;

    /** legacy CS.TFC_DAMAGE_MULTIPLIER. */
    public static final double TFC_DAMAGE_MULTIPLIER = 80.0;

    /** Falling block damage tuned so vanilla {@code min(i * perDistance, max)}
     *  reproduces {@code 80 * min(i * 2, 40)}. */
    public static final float FALLING_DAMAGE_PER_DISTANCE = 160.0F;
    public static final float FALLING_MAX_DAMAGE = 3200.0F;

    /** legacy EntityArrow_Material: {@code mTicksAlive == 3000 -> setDead()}. */
    public static final int ARROW_MAX_LIFETIME_TICKS = 3000;
    /** legacy PrefixBlockFallingEntity: {@code field > 600 -> drop + setDead()}. */
    public static final int FALLING_MAX_LIFETIME_TICKS = 600;

    /** Dispenser launch speed for an arrow spec. */
    public static double dispenseSpeed(ArrowSpec spec) {
        return spec.speedMultiplier() * DISPENSE_SPEED_BOOST;
    }

    /**
     * legacy EntityArrow_Material L178:
     * {@code roundUp(sqrt(motion^2) * (getDamage() + max(0, toolQuality - 1)))}.
     * The quality bonus is folded into {@code baseDamage} upstream, so this
     * only applies the speed factor and the round-up.
     */
    public static double materialDamage(double speed, double baseDamage) {
        return Math.ceil(speed * baseDamage);
    }

    /** legacy L180: {@code tDamage += rand.nextInt((int)(tDamage / 2.0 + 2.0))}. */
    public static int criticalBonus(double damage, RandomGenerator random) {
        return random.nextInt((int) (damage / 2.0 + 2.0));
    }

    /** legacy L184: {@code (isBurning()?5:0) + 4 * fireAspect}. */
    public static int fireDamage(boolean burning, int fireAspectLevel) {
        return (burning ? 5 : 0) + 4 * fireAspectLevel;
    }

    /** legacy PrefixBlockFallingEntity.fall: {@code min(i * 2, 40)}, i = ceil(d - 1). */
    public static int fallDamage(float fallDistance) {
        int i = (int) Math.ceil(fallDistance - 1.0F);
        return i > 0 ? Math.min(i * 2, 40) : 0;
    }

    /** legacy EntityArrow_Potion L82: {@code RNGSUS.nextInt(100) < chance}. */
    public static boolean shouldApplyPotion(int chancePercent, RandomGenerator random) {
        return random.nextInt(100) < chancePercent;
    }

    /**
     * legacy EntityArrow_Potion payload quartet, flattened in fours:
     * effect id, duration in ticks, level, and the 1-100 application chance.
     */
    public record PotionQuartet(int effectId, int durationTicks, int level, int chancePercent) {}

    private Gt6ArrowSpecs() {}
}
