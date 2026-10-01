// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;

/**
 * Data catalog of the GAP-5/11 mob-drop override half (pinned legacy
 * {@code 3703e403}, {@code gregtech/entities/Override_Drops.handleDrops}),
 * restricted to the vanilla entities reachable in the modern port.
 *
 * <p>D-6 ruling (DECISIONS D164) applies unchanged: unavailable legacy items
 * (crimson sticks, {@code rockGt} debris, GT arrows, the loot bottle, the
 * chocolate raisin cookies) stay in the data as {@link Gt6LootTables.UnavailableRef}
 * and are skipped at roll time by {@link #resolvable}. Nothing is culled.</p>
 *
 * <p>Roll semantics: {@code rolls} independent attempts of
 * {@code RNG.nextInt(denominator) < chance + looting * lootingChance}; the
 * winner picks one option uniformly (legacy {@code UT.Code.select}), skipping
 * guarded-out refs. {@code chance == 1, denominator == n} reproduces the
 * legacy {@code nextInt(n) == 0} idiom.</p>
 *
 * <p>The legacy {@code tRandomNumber == 0} rare rolls collapse to a fixed
 * 1/36 (the no-looting denominator {@code max(36, 144 - looting*3)}), an
 * explicit deviation. The AMOUNT-mode branches (horse family, sheep, wolves,
 * the GT6 special zombies) and all non-vanilla mod entity branches are
 * deferred to the entity slice (S6).</p>
 */
public final class Gt6MobDrops {

    /** One legacy drop roll. */
    public record DropRule(String target, int rolls, int denominator, int chance,
        int lootingChance, boolean playerKillOnly, boolean noPlayerKillOnly,
        List<Gt6LootTables.LootRef> options, int minCount, int maxCount, int legacyLine) {
    }

    public static boolean resolvable(DropRule rule) {
        return rule.options().stream().anyMatch(ref -> resolvableRef(ref));
    }

    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    private static final List<DropRule> RULES = List.of(
        // EntityPigZombie (legacy L360-L372), MOBS_DROP_JUNK.
        rule("zombified_piglin", 1, 2, 1, 0, false, false,
            unavailable("stick:crimson", "no modern crimson-wood stick"), 1, 1, 364),
        rule("zombified_piglin", 1, 4, 1, 0, true, false,
            unavailable("rockGt:Netherrack", "rockGt has no modern form"), 1, 1, 367),
        rule("zombified_piglin", 1, 4, 1, 0, true, false,
            vanilla("flint"), 1, 1, 367),
        rule("zombified_piglin", 1, 5, 1, 0, true, false,
            vanilla("bone"), 1, 1, 368),
        rule("zombified_piglin", 1, 10, 1, 0, true, false,
            unavailable("rockGt:Au", "rockGt has no modern form"), 1, 1, 369),
        rule("zombified_piglin", 1, 20, 1, 0, true, false,
            modern("standalone_multi_item_random_tools_5000"), 1, 1, 370),

        // EntityZombie (legacy L373-L400), MOBS_DROP_JUNK.
        rule("zombie", 1, 50, 1, 0, true, false,
            modern("standalone_multi_item_random_tools_13000"), 1, 1, 377),
        rule("zombie", 1, 50, 1, 0, true, false,
            modern("standalone_multi_item_random_tools_13001"), 1, 1, 378),
        rule("zombie", 1, 4, 1, 0, true, false,
            unavailable("rockGt:Stone", "rockGt has no modern form"), 1, 1, 381),
        rule("zombie", 1, 4, 1, 0, true, false,
            vanilla("flint"), 1, 1, 381),
        rule("zombie", 1, 5, 1, 0, true, false,
            vanilla("stick"), 1, 1, 382),
        rule("zombie", 1, 10, 1, 0, true, false,
            modern("standalone_multi_item_food_12300"), 1, 1, 383),
        rule("zombie", 1, 20, 1, 0, true, false,
            modern("standalone_multi_item_random_tools_5000"), 1, 1, 384),
        rule("zombie", 1, 36, 1, 0, true, false,
            List.<Gt6LootTables.LootRef>of(
                modern("standalone_multi_item_food_101"),
                modern("standalone_multi_item_food_61"),
                modern("standalone_multi_item_food_71"),
                modern("standalone_multi_item_food_64"),
                modern("standalone_multi_item_food_67"),
                modern("standalone_multi_item_food_101")),
            1, 1, 387),

        // EntityZombie villager books (legacy L396-L399), MOBS_DROP_BOOK.
        rule("zombie_villager", 1, 1, 1, 0, true, false,
            modern("standalone_multi_item_books_32765"), 1, 3, 397),
        rule("zombie_villager", 1, 1, 1, 0, true, false,
            modern("standalone_multi_item_books_32002"), 1, 3, 398),

        // EntitySpider (legacy L401-L418): the non-player eye drop plus the
        // rare cookie select (chocolate variant unavailable in the modern port).
        rule("spider", 1, 4, 1, 0, false, true,
            vanilla("spider_eye"), 1, 1, 405),
        rule("spider", 1, 36, 1, 0, true, false,
            List.<Gt6LootTables.LootRef>of(
                unavailable("Food_Cookie_Chocolate_Raisins", "not in the modern catalog"),
                modern("standalone_multi_item_food_2003"),
                unavailable("Food_Cookie_Chocolate_Raisins", "not in the modern catalog")),
            1, 1, 412),

        // EntitySkeleton rare gift (legacy L419-L436): milk bottles plus the
        // four GT arrow variants (all unavailable).
        rule("skeleton", 1, 36, 1, 0, true, false,
            List.<Gt6LootTables.LootRef>of(
                modern("standalone_multi_item_bottles_1100"),
                modern("standalone_multi_item_bottles_1100"),
                modern("standalone_multi_item_bottles_1100"),
                modern("standalone_multi_item_bottles_1100"),
                unavailable("arrowGtWood:Bronze", "GT arrows have no modern form"),
                unavailable("arrowGtWood:Bronze", "GT arrows have no modern form"),
                unavailable("arrowGtWood:Bronze", "GT arrows have no modern form"),
                unavailable("arrowGtWood:DamascusSteel", "GT arrows have no modern form")),
            1, 1, 425),

        // EntityWitch loot bottle (legacy L437-L441): player kill or the rare
        // 1/36 roll; the item itself is not ported yet.
        rule("witch", 1, 1, 1, 0, true, false,
            unavailable("Bottle_Loot", "not in the modern catalog"), 1, 1, 440),
        rule("witch", 1, 36, 1, 0, false, true,
            unavailable("Bottle_Loot", "not in the modern catalog"), 1, 1, 440),

        // EntityHoglin / EntityZoglin tusks (legacy L442-L451).
        rule("hoglin", 2, 100, 25, 5, false, false,
            modern("standalone_multi_item_food_12401"), 1, 1, 443),
        rule("zoglin", 2, 200, 25, 5, false, false,
            modern("standalone_multi_item_food_12401"), 1, 1, 448),

        // EntityRabbit bonus carrot (legacy L615-L618).
        rule("rabbit", 1, 100, 10, 1, false, false,
            vanilla("carrot"), 1, 1, 616),

        // EntityCow / EntityMooshroom hooves and horns (legacy L649-L664).
        rule("cow", 4, 100, 25, 5, false, false,
            modern("standalone_multi_item_food_12501"), 1, 1, 659),
        rule("cow", 2, 100, 25, 5, false, false,
            modern("standalone_multi_item_food_12601"), 1, 1, 661),
        rule("mooshroom", 4, 100, 25, 5, false, false,
            modern("standalone_multi_item_food_12501"), 1, 1, 651),
        rule("mooshroom", 2, 100, 25, 5, false, false,
            modern("standalone_multi_item_food_12601"), 1, 1, 654));

    public static List<DropRule> rules() {
        return RULES;
    }

    public static List<DropRule> rules(String target) {
        return RULES.stream().filter(rule -> rule.target().equals(target))
            .collect(Collectors.toUnmodifiableList());
    }

    private static DropRule rule(String target, int rolls, int denominator, int chance,
        int lootingChance, boolean playerKillOnly, boolean noPlayerKillOnly,
        List<Gt6LootTables.LootRef> options, int minCount, int maxCount, int legacyLine) {
        return new DropRule(target, rolls, denominator, chance, lootingChance,
            playerKillOnly, noPlayerKillOnly, List.copyOf(options), minCount, maxCount, legacyLine);
    }

    private static List<Gt6LootTables.LootRef> unavailable(String legacyName, String reason) {
        return List.of(new Gt6LootTables.UnavailableRef(legacyName, reason));
    }

    private static List<Gt6LootTables.LootRef> vanilla(String path) {
        return List.of(new Gt6LootTables.VanillaRef(path));
    }

    private static List<Gt6LootTables.LootRef> modern(String path) {
        return List.of(new Gt6LootTables.ModernRef(path));
    }

    // --- post-processing rules (legacy L674-L751), executed by the platform
    // shell over the existing drop stacks. ---

    /** Non-player-killed wooden/stone tools collapse to sticks (L679-L683). */
    public static Map<String, Integer> toolToStick() {
        return Map.of(
            "wooden_sword", 1, "wooden_pickaxe", 1, "wooden_shovel", 1, "wooden_axe", 1, "wooden_hoe", 1,
            "stone_sword", 2, "stone_pickaxe", 2, "stone_shovel", 2, "stone_axe", 2, "stone_hoe", 2);
    }

    /** Iron/steel stacks turn to lead, same form (legacy L690-L702). */
    public static List<Gt6LootTables.FormMaterialRef> ironSteelToLead() {
        return List.of(
            new Gt6LootTables.FormMaterialRef("plate", "lead"),
            new Gt6LootTables.FormMaterialRef("ingot", "lead"),
            new Gt6LootTables.FormMaterialRef("chunk", "lead"),
            new Gt6LootTables.FormMaterialRef("nugget", "lead"));
    }

    /** Pig drops gain the ham and bacon cuts (legacy L710-L720). */
    public static List<Gt6LootTables.ModernRef> porkVariants() {
        return List.of(
            new Gt6LootTables.ModernRef("standalone_multi_item_food_1100"),
            new Gt6LootTables.ModernRef("standalone_multi_item_food_1112"));
    }

    /** Cow drops gain the rib and rib-eye cuts (legacy L722-L731). */
    public static List<Gt6LootTables.ModernRef> beefVariants() {
        return List.of(
            new Gt6LootTables.ModernRef("standalone_multi_item_food_1200"),
            new Gt6LootTables.ModernRef("standalone_multi_item_food_1210"));
    }

    /** The intestines overflow item (legacy L751). */
    public static Gt6LootTables.ModernRef scrapMeat() {
        return new Gt6LootTables.ModernRef("standalone_multi_item_food_1998");
    }
}
