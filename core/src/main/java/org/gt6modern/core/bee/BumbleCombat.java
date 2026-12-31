// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

/**
 * Pure bumblebee attack math.
 *
 * <p>Behavioral port of {@code gregtech.items.MultiItemBumbles.bumbleAttack} (pinned
 * legacy {@code 3703e403}). The legacy damage source bypasses armor; the platform side
 * owns applying the damage and the armor bypass.</p>
 */
public final class BumbleCombat {
    /** Result of one attack attempt; {@link #damage()} is 0 when the bee does not attack. */
    public record Attack(int damage, int fireTicks) {
        public static final Attack NONE = new Attack(0, 0);

        public boolean applies() {
            return damage > 0;
        }
    }

    /** Flags of the attacked entity that matter for legacy immunity rules. */
    public record Target(boolean wearingInsectHazmat, boolean skeletonLike, boolean snowGolem,
            boolean ironGolem, boolean player) {
        public static final Target NOTHING = new Target(false, false, false, false, false);
    }

    private BumbleCombat() {
    }

    /**
     * @param meta bumblebee item meta (family and tier drive the result)
     */
    public static Attack attack(int meta, Target target) {
        if (target.wearingInsectHazmat()) return Attack.NONE;
        int base = 1 + BumbleMeta.tier(meta);
        boolean skeletonImmune = target.skeletonLike() || target.snowGolem() || target.ironGolem();
        boolean netherImmune = target.skeletonLike() || target.ironGolem();
        int family = BumbleMeta.family(meta);
        return switch (family) {
            // Sandy bees sting twice.
            case 9 -> skeletonImmune ? Attack.NONE : new Attack(base * 2, 0);
            // Jungle bees sting four times.
            case 6 -> skeletonImmune ? Attack.NONE : new Attack(base * 4, 0);
            // Mushroom bees do not attack at all.
            case 8 -> Attack.NONE;
            // Nether bees sting twice and set the target on fire for (1 + tier) * 10 seconds
            // (legacy 1.7.10 EntityLivingBase.setFire takes seconds): ticks = base * 200.
            case 3 -> netherImmune ? Attack.NONE : new Attack(base * 2, base * 200);
            // Military and elemental-tier bees sting ten times but leave players alone.
            case 105, 200, 201, 202, 203 ->
                target.player() ? Attack.NONE : new Attack(base * 10, 0);
            // Every other family stings once.
            default -> skeletonImmune ? Attack.NONE : new Attack(base, 0);
        };
    }
}
