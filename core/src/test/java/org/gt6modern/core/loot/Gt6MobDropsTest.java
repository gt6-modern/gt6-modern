// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Data lock for the GAP-5/11 mob-drop override half (pinned legacy
 * {@code 3703e403}, {@code Override_Drops.handleDrops}) for the vanilla
 * entities reachable in the modern port. The ROLL-mode rules only; the
 * AMOUNT-mode branches (horse family, sheep, wolves) stay deferred to the
 * entity slice, and the non-vanilla mod entity branches stay unported.
 */
class Gt6MobDropsTest {

    @Test
    void theVanillaTargetsCarryTheLegacyRuleCounts() {
        var rules = Gt6MobDrops.rules();
        assertEquals(6, count(rules, "zombified_piglin"));
        assertEquals(8, count(rules, "zombie"));
        assertEquals(2, count(rules, "zombie_villager"));
        assertEquals(2, count(rules, "spider"));
        assertEquals(1, count(rules, "skeleton"));
        assertEquals(2, count(rules, "witch"));
        assertEquals(1, count(rules, "hoglin"));
        assertEquals(1, count(rules, "zoglin"));
        assertEquals(1, count(rules, "rabbit"));
        assertEquals(2, count(rules, "cow"));
        assertEquals(2, count(rules, "mooshroom"));
    }

    private static long count(List<Gt6MobDrops.DropRule> rules, String target) {
        return rules.stream().filter(rule -> rule.target().equals(target)).count();
    }

    @Test
    void everyRollCarriesPositiveChanceAndACountBand() {
        for (Gt6MobDrops.DropRule rule : Gt6MobDrops.rules()) {
            assertTrue(rule.denominator() > 0, rule.toString());
            assertTrue(rule.chance() >= 0 && rule.chance() < rule.denominator(), rule.toString());
            assertTrue(rule.lootingChance() >= 0, rule.toString());
            assertTrue(rule.minCount() >= 1 && rule.minCount() <= rule.maxCount(), rule.toString());
            assertTrue(!rule.options().isEmpty(), rule.toString());
        }
    }

    @Test
    void guardedEntriesStayInTheDataAndAreSkippedByTheGuard() {
        int total = 0;
        int resolvable = 0;
        int unavailable = 0;
        for (Gt6MobDrops.DropRule rule : Gt6MobDrops.rules()) {
            total++;
            if (Gt6MobDrops.resolvable(rule)) {
                resolvable++;
            }
            for (Gt6LootTables.LootRef ref : rule.options()) {
                if (ref instanceof Gt6LootTables.UnavailableRef) {
                    unavailable++;
                    break;
                }
            }
        }
        assertEquals(28, total);
        assertEquals(22, resolvable);
        // Rules carrying at least one UnavailableRef option keep rolling but
        // skip that option: crimson stick, rockGt debris, gold rock, arrows,
        // the loot bottle and the chocolate raisin cookies.
        assertEquals(8, unavailable);
    }

    @Test
    void theZombieLootBagRollsMatchTheLegacyOneInFiftyChance() {
        List<Gt6MobDrops.DropRule> zombie = Gt6MobDrops.rules("zombie");
        Gt6MobDrops.DropRule bags = zombie.stream()
            .filter(rule -> rule.denominator() == 50).findFirst().orElseThrow();
        assertEquals(1, bags.chance());
        assertTrue(bags.playerKillOnly());
        assertEquals("gt6modern:standalone_multi_item_random_tools_13000",
            ((Gt6LootTables.ModernRef) bags.options().get(0)).path());
    }

    @Test
    void theHoglinAndZoglinRollTwiceWithLootingScaledChance() {
        Gt6MobDrops.DropRule hoglin = Gt6MobDrops.rules("hoglin").get(0);
        assertEquals(2, hoglin.rolls());
        assertEquals(100, hoglin.denominator());
        assertEquals(25, hoglin.chance());
        assertEquals(5, hoglin.lootingChance());
        Gt6MobDrops.DropRule zoglin = Gt6MobDrops.rules("zoglin").get(0);
        assertEquals(200, zoglin.denominator());
        assertEquals(25, zoglin.chance());
        assertEquals(5, zoglin.lootingChance());
    }

    @Test
    void theRareSelectTablesMatchTheLegacyUniformPools() {
        Gt6MobDrops.DropRule zombieRaisins = Gt6MobDrops.rules("zombie").stream()
            .filter(rule -> rule.denominator() == 36).findFirst().orElseThrow();
        assertEquals(6, zombieRaisins.options().size());
        assertEquals("gt6modern:standalone_multi_item_food_101",
            ((Gt6LootTables.ModernRef) zombieRaisins.options().get(0)).path());
        assertEquals("gt6modern:standalone_multi_item_food_67",
            ((Gt6LootTables.ModernRef) zombieRaisins.options().get(5)).path());

        Gt6MobDrops.DropRule skeletonGift = Gt6MobDrops.rules("skeleton").get(0);
        assertEquals(8, skeletonGift.options().size());
        long milk = skeletonGift.options().stream()
            .filter(ref -> ref instanceof Gt6LootTables.ModernRef modern
                && modern.path().equals("standalone_multi_item_bottles_1100")).count();
        assertEquals(4, milk);

        Gt6MobDrops.DropRule spiderCookie = Gt6MobDrops.rules("spider").stream()
            .filter(rule -> rule.denominator() == 36).findFirst().orElseThrow();
        assertEquals(3, spiderCookie.options().size());
        assertEquals(1, spiderCookie.options().stream()
            .filter(ref -> ref instanceof Gt6LootTables.ModernRef).count());
    }

    @Test
    void theCowAndMooshroomCarryTheSameHoofAndHornRolls() {
        for (String target : new String[] {"cow", "mooshroom"}) {
            List<Gt6MobDrops.DropRule> rules = Gt6MobDrops.rules(target);
            Gt6MobDrops.DropRule hooves = rules.stream()
                .filter(rule -> rule.rolls() == 4).findFirst().orElseThrow();
            assertEquals(100, hooves.denominator());
            assertEquals(25, hooves.chance());
            assertEquals("gt6modern:standalone_multi_item_food_12501",
                ((Gt6LootTables.ModernRef) hooves.options().get(0)).path());
            Gt6MobDrops.DropRule horns = rules.stream()
                .filter(rule -> rule.rolls() == 2).findFirst().orElseThrow();
            assertEquals("gt6modern:standalone_multi_item_food_12601",
                ((Gt6LootTables.ModernRef) horns.options().get(0)).path());
        }
    }

    @Test
    void theWitchDropsTheLootBottleAsAGuardedRef() {
        for (Gt6MobDrops.DropRule rule : Gt6MobDrops.rules("witch")) {
            assertTrue(rule.options().get(0) instanceof Gt6LootTables.UnavailableRef);
            assertTrue(rule.playerKillOnly() || rule.noPlayerKillOnly());
        }
    }

    @Test
    void thePostProcessingRulesMatchTheLegacyDropSanitising() {
        // Wood/stone tools collapse to sticks on non-player kills
        // (legacy L679-L683), iron/steel stacks turn to lead
        // (L690-L702) and the pork/beef cuts gain ham/bacon and
        // rib/ribeye variants plus scrap-meat intestines (L705-L751).
        assertEquals(2, Gt6MobDrops.toolToStick().size());
        assertEquals(4, Gt6MobDrops.ironSteelToLead().size());
        assertEquals(2, Gt6MobDrops.porkVariants().size());
        assertEquals(2, Gt6MobDrops.beefVariants().size());
        assertEquals("gt6modern:standalone_multi_item_food_1100",
            Gt6MobDrops.porkVariants().get(0).path());
        assertEquals("gt6modern:standalone_multi_item_food_1112",
            Gt6MobDrops.porkVariants().get(1).path());
        assertEquals("gt6modern:standalone_multi_item_food_1200",
            Gt6MobDrops.beefVariants().get(0).path());
        assertEquals("gt6modern:standalone_multi_item_food_1210",
            Gt6MobDrops.beefVariants().get(1).path());
        assertEquals("gt6modern:standalone_multi_item_food_1998",
            Gt6MobDrops.scrapMeat().path());
    }
}
