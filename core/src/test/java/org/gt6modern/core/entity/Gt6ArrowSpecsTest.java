// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

/** Legacy fidelity tests for the GT6 projectile specs (EntityArrow_Material, Behavior_Arrow). */
public class Gt6ArrowSpecsTest {
    private static final class FixedRandom implements RandomGenerator {
        private final int value;
        FixedRandom(int value) { this.value = value; }
        @Override public int nextInt(int bound) {
            if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
            return value % bound;
        }
        @Override public void setSeed(long seed) {}
    }

    @Test
    public void woodenArrowKeepsLegacySpeedAndPrecision() {
        assertEquals(1.00, Gt6ArrowSpecs.WOODEN.speedMultiplier(), 1e-9);
        assertEquals(6.0, Gt6ArrowSpecs.WOODEN.precision(), 1e-9);
        assertFalse(Gt6ArrowSpecs.WOODEN.breaksOnImpact());
    }

    @Test
    public void plasticArrowKeepsLegacySpeedBoost() {
        assertEquals(1.50, Gt6ArrowSpecs.PLASTIC.speedMultiplier(), 1e-9);
        assertEquals(6.0, Gt6ArrowSpecs.PLASTIC.precision(), 1e-9);
        assertFalse(Gt6ArrowSpecs.PLASTIC.breaksOnImpact());
    }

    @Test
    public void potionArrowBreaksOnImpact() {
        assertTrue(Gt6ArrowSpecs.POTION.breaksOnImpact());
        assertEquals(1.00, Gt6ArrowSpecs.POTION.speedMultiplier(), 1e-9);
    }

    @Test
    public void dispenserLaunchesAtLegacySpeedMultiplier() {
        // legacy Behavior_Arrow.onDispense: mSpeedMultiplier * 1.10F
        assertEquals(1.10, Gt6ArrowSpecs.DISPENSE_SPEED_BOOST, 1e-9);
        assertEquals(1.10 * Gt6ArrowSpecs.WOODEN.speedMultiplier(),
            Gt6ArrowSpecs.dispenseSpeed(Gt6ArrowSpecs.WOODEN), 1e-9);
        assertEquals(1.65, Gt6ArrowSpecs.dispenseSpeed(Gt6ArrowSpecs.PLASTIC), 1e-9);
    }

    @Test
    public void materialDamageMatchesLegacyFormula() {
        // legacy EntityArrow_Material L178:
        // roundUp(sqrt(motion^2) * (getDamage() + max(0, toolQuality - 1)))
        // speed 3.0, base damage 2.0, no quality bonus -> ceil(6.0) = 6
        assertEquals(6.0, Gt6ArrowSpecs.materialDamage(3.0, 2.0, 0), 1e-9);
        // quality 2 adds one level -> ceil(3.0 * 3.0) = 9
        assertEquals(9.0, Gt6ArrowSpecs.materialDamage(3.0, 2.0, 2), 1e-9);
        // quality 1 contributes nothing -> ceil(3.0 * 2.0) = 6
        assertEquals(6.0, Gt6ArrowSpecs.materialDamage(3.0, 2.0, 1), 1e-9);
        // fractional speeds still round up -> ceil(0.5 * 3.0) = 2
        assertEquals(2.0, Gt6ArrowSpecs.materialDamage(0.5, 2.0, 1), 1e-9);
    }

    @Test
    public void criticalBonusBoundsMatchLegacy() {
        // legacy L180: tDamage += rand.nextInt((int)(tDamage / 2.0 + 2.0))
        // damage 1 -> nextInt(3) -> [0, 2]
        assertEquals(0, Gt6ArrowSpecs.criticalBonus(1.0, new FixedRandom(0)));
        assertEquals(1, Gt6ArrowSpecs.criticalBonus(1.0, new FixedRandom(1)));
        assertEquals(2, Gt6ArrowSpecs.criticalBonus(1.0, new FixedRandom(2)));
        // damage 10 -> nextInt(7) -> 6 wraps to 0
        assertEquals(6, Gt6ArrowSpecs.criticalBonus(10.0, new FixedRandom(6)));
    }

    @Test
    public void fireDamageMatchesLegacyFormula() {
        // legacy L184: (isBurning()?5:0) + 4 * fireAspect
        assertEquals(0, Gt6ArrowSpecs.fireDamage(false, 0));
        assertEquals(5, Gt6ArrowSpecs.fireDamage(true, 0));
        assertEquals(8, Gt6ArrowSpecs.fireDamage(false, 2));
        assertEquals(17, Gt6ArrowSpecs.fireDamage(true, 3));
    }

    @Test
    public void fallingBlockDamageMatchesLegacyFormula() {
        // legacy PrefixBlockFallingEntity.fall: i = ceil(fallDistance - 1);
        // damage = min(i * 2, 40) when i > 0
        assertEquals(0, Gt6ArrowSpecs.fallDamage(0.5F));
        assertEquals(0, Gt6ArrowSpecs.fallDamage(1.0F));
        assertEquals(2, Gt6ArrowSpecs.fallDamage(1.5F));
        assertEquals(8, Gt6ArrowSpecs.fallDamage(5.0F));
        assertEquals(40, Gt6ArrowSpecs.fallDamage(25.0F));
        assertEquals(40, Gt6ArrowSpecs.fallDamage(100.0F));
    }

    @Test
    public void fallingBlockHurtsEntitiesWithLegacyMultiplier() {
        // legacy damage source is multiplied by TFC_DAMAGE_MULTIPLIER (80);
        // vanilla-style fall damage is min(i * perDistance, maxDamage), so
        // perDistance = 160 and max = 3200 is exactly 80 * min(i * 2, 40).
        assertEquals(160.0F, Gt6ArrowSpecs.FALLING_DAMAGE_PER_DISTANCE, 1e-6F);
        assertEquals(3200.0F, Gt6ArrowSpecs.FALLING_MAX_DAMAGE, 1e-6F);
    }

    @Test
    public void arrowAndFallingLifetimesMatchLegacy() {
        // legacy EntityArrow_Material L108: mTicksAlive == 3000 -> setDead
        assertEquals(3000, Gt6ArrowSpecs.ARROW_MAX_LIFETIME_TICKS);
        // legacy PrefixBlockFallingEntity L90: field > 600 -> drop + setDead
        assertEquals(600, Gt6ArrowSpecs.FALLING_MAX_LIFETIME_TICKS);
    }

    @Test
    public void potionChanceUsesLegacyRoll() {
        // legacy EntityArrow_Potion L82: RNGSUS.nextInt(100) < chance
        assertTrue(Gt6ArrowSpecs.shouldApplyPotion(100, new FixedRandom(0)));
        assertTrue(Gt6ArrowSpecs.shouldApplyPotion(1, new FixedRandom(0)));
        assertFalse(Gt6ArrowSpecs.shouldApplyPotion(0, new FixedRandom(0)));
        // nextInt(100) == 50 with chance 51 applies; with chance 50 it does not
        assertTrue(Gt6ArrowSpecs.shouldApplyPotion(51, new FixedRandom(50)));
        assertFalse(Gt6ArrowSpecs.shouldApplyPotion(50, new FixedRandom(50)));
    }

    @Test
    public void potionQuartetCarriesLegacyFields() {
        // legacy: (id, duration ticks, level, chance 1-100) flattened in fours
        Gt6ArrowSpecs.PotionQuartet quartet =
            new Gt6ArrowSpecs.PotionQuartet(1, 200, 2, 75);
        assertEquals(1, quartet.effectId());
        assertEquals(200, quartet.durationTicks());
        assertEquals(2, quartet.level());
        assertEquals(75, quartet.chancePercent());
    }
}
