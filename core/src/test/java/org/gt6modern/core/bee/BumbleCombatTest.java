// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.bee.BumbleCombat.Attack;
import org.gt6modern.core.bee.BumbleCombat.Target;
import org.junit.jupiter.api.Test;

/**
 * Locks the pinned-legacy attack matrix ({@code MultiItemBumbles.bumbleAttack},
 * legacy revision 3703e403): base damage 1+tier, family multipliers, fire for nether
 * bees and the skeleton/snow-golem/iron-golem/player immunity rules.
 */
class BumbleCombatTest {
    private static final Target PLAIN = Target.NOTHING;
    private static final Target SKELETON = new Target(false, true, false, false, false);
    private static final Target SNOW_GOLEM = new Target(false, false, true, false, false);
    private static final Target IRON_GOLEM = new Target(false, false, false, true, false);
    private static final Target PLAYER = new Target(false, false, false, false, true);
    private static final Target HAZMAT = new Target(true, false, false, false, false);

    @Test
    void plainBeesDealBaseDamage() {
        assertEquals(new Attack(1, 0), BumbleCombat.attack(0, PLAIN));
        assertEquals(new Attack(2, 0), BumbleCombat.attack(10, PLAIN));
        assertEquals(new Attack(3, 0), BumbleCombat.attack(20, PLAIN));
    }

    @Test
    void golemFamilyImmunitiesFollowLegacy() {
        // Default families: skeleton, snow golem and iron golem are all immune.
        assertEquals(Attack.NONE, BumbleCombat.attack(0, SKELETON));
        assertEquals(Attack.NONE, BumbleCombat.attack(0, SNOW_GOLEM));
        assertEquals(Attack.NONE, BumbleCombat.attack(0, IRON_GOLEM));
        // Nether bees only ignore skeletons and iron golems, not snow golems.
        assertEquals(new Attack(2, 200), BumbleCombat.attack(300, SNOW_GOLEM));
        assertEquals(Attack.NONE, BumbleCombat.attack(300, SKELETON));
        assertEquals(Attack.NONE, BumbleCombat.attack(300, IRON_GOLEM));
    }

    @Test
    void familyMultipliersMatchLegacy() {
        // Sandy (9): x2.
        assertEquals(new Attack(2, 0), BumbleCombat.attack(900, PLAIN));
        // Jungle (6): x4.
        assertEquals(new Attack(4, 0), BumbleCombat.attack(600, PLAIN));
        // Mushroom (8): no attack at all.
        assertEquals(Attack.NONE, BumbleCombat.attack(800, PLAIN));
        // Nether (3): x2 plus (1+tier)*10 seconds of fire, expressed as 20 ticks/second.
        assertEquals(new Attack(2, 200), BumbleCombat.attack(300, PLAIN));
        assertEquals(new Attack(8, 800), BumbleCombat.attack(330, PLAIN));
    }

    @Test
    void militaryAndElementalTiersHitTenTimesButSkipPlayers() {
        assertEquals(new Attack(10, 0), BumbleCombat.attack(10500, PLAIN));
        assertEquals(new Attack(10, 0), BumbleCombat.attack(20000, PLAIN));
        assertEquals(new Attack(20, 0), BumbleCombat.attack(20110, PLAIN));
        assertEquals(Attack.NONE, BumbleCombat.attack(10500, PLAYER));
        assertEquals(Attack.NONE, BumbleCombat.attack(20300, PLAYER));
        // Ordinary bees do sting players.
        assertEquals(new Attack(1, 0), BumbleCombat.attack(0, PLAYER));
    }

    @Test
    void insectHazmatBlocksEveryAttack() {
        assertEquals(Attack.NONE, BumbleCombat.attack(0, HAZMAT));
        assertEquals(Attack.NONE, BumbleCombat.attack(300, HAZMAT));
        assertEquals(Attack.NONE, BumbleCombat.attack(10500, HAZMAT));
    }

    @Test
    void resultsWithoutDamageDoNotApply() {
        assertFalse(Attack.NONE.applies());
        assertTrue(BumbleCombat.attack(0, PLAIN).applies());
    }
}
