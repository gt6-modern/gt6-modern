// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import java.util.List;
import java.util.Map;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.loot.Gt6LootTables.FormMaterialRef;
import org.gt6modern.core.loot.Gt6LootTables.ModernRef;
import org.gt6modern.core.loot.Gt6LootTables.UnavailableRef;
import org.gt6modern.core.loot.Gt6LootTables.VanillaRef;

/**
 * The GAP-7 vanilla-chest half (pinned legacy {@code 3703e403},
 * {@code Loader_Loot.java} L410-L552): the GT6 items the legacy game injected
 * into the vanilla {@code ChestGenHooks} categories, plus the
 * {@code IncreaseDungeonLoot} roll boosts ({@code GT6_Main.java} L411-L423).
 *
 * <p>D-6: every legacy entry stays in this catalog; guarded entries (MTE coins
 * wired in S8, ThaumCraft research papers, form variants the modern catalog
 * does not carry) are skipped by {@link #resolvable} at roll/generation time.
 * The platform shell merges the per-category pools into the matching vanilla
 * loot tables via global loot modifiers, and the D-4 chest replacement maps
 * the eight replaced categories onto the {@code gt6modern:dungeon_chest}.</p>
 */
public final class Gt6VanillaChestLoot {

    /** One legacy {@code addLoot(ChestGenHooks.<category>, weight, min, max, item)} call. */
    public record Injection(String category, long weight, long minCount, long maxCount,
        Gt6LootTables.LootRef ref, int legacyLine) {
    }

    /** Legacy {@code IncreaseDungeonLoot} roll boost for one vanilla category. */
    public record RollBoost(String category, int addMin, int addMax) {
    }

    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

    /** True when a roll may produce this entry (same guard semantics as {@link Gt6LootTables#resolvable}). */
    public static boolean resolvable(Injection injection) {
        return switch (injection.ref()) {
            case Gt6LootTables.VanillaRef ref -> true;
            case Gt6LootTables.ModernRef ref -> true;
            case Gt6LootTables.FormMaterialRef ref -> CATALOG.supports(
                MaterialId.gt6Modern(ref.material()), ref.form());
            case Gt6LootTables.ExternalModRef ref -> false;
            case Gt6LootTables.UnavailableRef ref -> false;
        };
    }

    /**
     * The legacy category name → the 1.21 vanilla loot table id the platform
     * shell merges the injection pool into. {@code bonusChest} and the jungle
     * dispenser receive GT6 loot but are not chest-replaced (D-4).
     */
    public static final Map<String, String> VANILLA_TABLES = Map.of(
        "bonusChest", "minecraft:chests/bonus",
        "dungeonChest", "minecraft:chests/simple_dungeon",
        "mineshaftCorridor", "minecraft:chests/abandoned_mineshaft",
        "pyramidDesertyChest", "minecraft:chests/desert_pyramid",
        "pyramidJungleChest", "minecraft:chests/jungle_pyramid",
        "pyramidJungleDispenser", "minecraft:chests/jungle_pyramid_dispenser",
        "strongholdCorridor", "minecraft:chests/stronghold_corridor",
        "strongholdCrossing", "minecraft:chests/stronghold_crossing",
        "strongholdLibrary", "minecraft:chests/stronghold_library",
        "villageBlacksmith", "minecraft:chests/village/village_toolsmith");

    /** The eight categories whose chests the legacy game replaced (D-4). */
    public static final List<String> REPLACED = List.of(
        "dungeonChest", "mineshaftCorridor", "strongholdLibrary", "strongholdCrossing",
        "strongholdCorridor", "pyramidDesertyChest", "pyramidJungleChest",
        "villageBlacksmith");

    /** Legacy {@code GT6_Main} IncreaseDungeonLoot boosts (config default true). */
    private static final List<RollBoost> BOOSTS = List.of(
        new RollBoost("bonusChest", 4, 8),
        new RollBoost("dungeonChest", 6, 12),
        new RollBoost("pyramidDesertyChest", 4, 8),
        new RollBoost("pyramidJungleChest", 8, 16),
        new RollBoost("pyramidJungleDispenser", 1, 2),
        new RollBoost("mineshaftCorridor", 2, 4),
        new RollBoost("villageBlacksmith", 6, 12),
        new RollBoost("strongholdCrossing", 4, 8),
        new RollBoost("strongholdCorridor", 3, 6),
        new RollBoost("strongholdLibrary", 8, 16));

    public static List<RollBoost> boosts() {
        return BOOSTS;
    }

    private static final Map<String, List<Injection>> INJECTIONS = Map.of(
        "bonusChest", bonusChest(),
        "dungeonChest", dungeonChest(),
        "mineshaftCorridor", mineshaftCorridor(),
        "pyramidDesertyChest", pyramidDesertyChest(),
        "pyramidJungleChest", pyramidJungleChest(),
        "pyramidJungleDispenser", pyramidJungleDispenser(),
        "strongholdCorridor", strongholdCorridor(),
        "strongholdCrossing", strongholdCrossing(),
        "strongholdLibrary", strongholdLibrary(),
        "villageBlacksmith", villageBlacksmith());

    /** All injection pools keyed by legacy category name. */
    public static Map<String, List<Injection>> injections() {
        return INJECTIONS;
    }

    public static List<Injection> injections(String category) {
        return INJECTIONS.getOrDefault(category, List.of());
    }

    private static List<Injection> bonusChest() {
        return List.of(
            new Injection("bonusChest", 10, 8, 16, new ModernRef("standalone_multi_item_bottles_1600"), 410),
            new Injection("bonusChest", 10, 8, 16, new ModernRef("standalone_multi_item_bottles_2200"), 411),
            new Injection("bonusChest", 10, 8, 16, new ModernRef("standalone_multi_item_bottles_32764"), 412),
            new Injection("bonusChest", 10, 8, 16, new ModernRef("standalone_multi_item_books_32765"), 413),
            new Injection("bonusChest", 10, 8, 16, new ModernRef("standalone_multi_item_random_tools_13000"), 414)
        );
    }

    private static List<Injection> dungeonChest() {
        return List.of(
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("ingot", "steel"), 418),
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("ingot", "bronze"), 419),
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("ingot", "brass"), 420),
            new Injection("dungeonChest", 2, 1, 6, new FormMaterialRef("ingot", "damascus_steel"), 421),
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("plate", "steel"), 422),
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("plate", "bronze"), 423),
            new Injection("dungeonChest", 12, 1, 6, new FormMaterialRef("plate", "brass"), 424),
            new Injection("dungeonChest", 2, 1, 6, new FormMaterialRef("plate", "damascus_steel"), 425),
            new Injection("dungeonChest", 12, 2, 12, new FormMaterialRef("stick", "steel"), 426),
            new Injection("dungeonChest", 12, 2, 12, new FormMaterialRef("stick", "bronze"), 427),
            new Injection("dungeonChest", 12, 2, 12, new FormMaterialRef("stick", "brass"), 428),
            new Injection("dungeonChest", 2, 2, 12, new FormMaterialRef("stick", "damascus_steel"), 429),
            new Injection("dungeonChest", 12, 4, 24, new FormMaterialRef("tool_head_arrow", "steel"), 430),
            new Injection("dungeonChest", 12, 4, 24, new FormMaterialRef("tool_head_arrow", "bronze"), 431),
            new Injection("dungeonChest", 12, 4, 24, new FormMaterialRef("tool_head_arrow", "brass"), 432),
            new Injection("dungeonChest", 2, 4, 24, new FormMaterialRef("tool_head_arrow", "damascus_steel"), 433),
            new Injection("dungeonChest", 40, 16, 64, new UnavailableRef("coin_cu MTE coin wired in S8", "not yet ported; guarded by D-6"), 434),
            new Injection("dungeonChest", 20, 16, 64, new UnavailableRef("coin_ag MTE coin wired in S8", "not yet ported; guarded by D-6"), 435),
            new Injection("dungeonChest", 10, 16, 64, new UnavailableRef("coin_au MTE coin wired in S8", "not yet ported; guarded by D-6"), 436),
            new Injection("dungeonChest", 20, 1, 4, new ModernRef("standalone_multi_item_random_tools_13000"), 437),
            new Injection("dungeonChest", 30, 1, 4, new ModernRef("standalone_multi_item_random_tools_13001"), 438),
            new Injection("dungeonChest", 100, 1, 4, new ModernRef("standalone_multi_item_random_tools_13002"), 439),
            new Injection("dungeonChest", 20, 2, 4, new ModernRef("standalone_multi_item_random_tools_13003"), 440),
            new Injection("dungeonChest", 80, 2, 8, new ModernRef("standalone_multi_item_bottles_32761"), 441),
            new Injection("dungeonChest", 50, 2, 8, new ModernRef("standalone_multi_item_books_32765"), 442),
            new Injection("dungeonChest", 100, 1, 2, new ModernRef("standalone_multi_item_books_32766"), 443)
        );
    }

    private static List<Injection> mineshaftCorridor() {
        return List.of(
            new Injection("mineshaftCorridor", 2, 8, 16, new ModernRef("standalone_multi_item_bottles_2200"), 468),
            new Injection("mineshaftCorridor", 2, 8, 16, new ModernRef("standalone_multi_item_bottles_32764"), 469),
            new Injection("mineshaftCorridor", 4, 16, 64, new VanillaRef("coal_ore"), 470),
            new Injection("mineshaftCorridor", 4, 16, 64, new VanillaRef("iron_ore"), 471),
            new Injection("mineshaftCorridor", 2, 8, 32, new VanillaRef("gold_ore"), 472),
            new Injection("mineshaftCorridor", 2, 8, 32, new VanillaRef("lapis_ore"), 473),
            new Injection("mineshaftCorridor", 2, 8, 32, new VanillaRef("redstone_ore"), 474),
            new Injection("mineshaftCorridor", 1, 4, 16, new VanillaRef("diamond_ore"), 475),
            new Injection("mineshaftCorridor", 1, 4, 16, new VanillaRef("emerald_ore"), 476),
            new Injection("mineshaftCorridor", 5, 1, 4, new FormMaterialRef("tool_head_shovel", "arsenic_bronze"), 477),
            new Injection("mineshaftCorridor", 3, 1, 4, new FormMaterialRef("tool_head_shovel", "steel"), 478),
            new Injection("mineshaftCorridor", 1, 1, 4, new FormMaterialRef("tool_head_shovel", "damascus_steel"), 479),
            new Injection("mineshaftCorridor", 5, 1, 4, new FormMaterialRef("tool_head_pickaxe", "arsenic_bronze"), 480),
            new Injection("mineshaftCorridor", 3, 1, 4, new FormMaterialRef("tool_head_raw_pickaxe", "steel"), 481),
            new Injection("mineshaftCorridor", 1, 1, 4, new FormMaterialRef("tool_head_pickaxe", "damascus_steel"), 482),
            new Injection("mineshaftCorridor", 20, 1, 1, new ModernRef("standalone_multi_item_random_tools_5003"), 483),
            new Injection("mineshaftCorridor", 12, 16, 64, new UnavailableRef("coin_cu MTE coin wired in S8", "not yet ported; guarded by D-6"), 484),
            new Injection("mineshaftCorridor", 10, 3, 9, new ModernRef("standalone_multi_item_random_tools_13002"), 485),
            new Injection("mineshaftCorridor", 10, 1, 2, new ModernRef("standalone_multi_item_random_tools_13003"), 486),
            new Injection("mineshaftCorridor", 6, 1, 2, new ModernRef("standalone_multi_item_books_32766"), 487)
        );
    }

    private static List<Injection> pyramidDesertyChest() {
        return List.of(
            new Injection("pyramidDesertyChest", 2, 4, 8, new ModernRef("standalone_multi_item_bottles_1700"), 445),
            new Injection("pyramidDesertyChest", 1, 4, 16, new FormMaterialRef("tool_head_arrow", "naquadah"), 446),
            new Injection("pyramidDesertyChest", 12, 16, 64, new UnavailableRef("coin_au MTE coin wired in S8", "not yet ported; guarded by D-6"), 447),
            new Injection("pyramidDesertyChest", 1, 16, 64, new UnavailableRef("coin_nq MTE coin wired in S8", "not yet ported; guarded by D-6"), 448),
            new Injection("pyramidDesertyChest", 5, 4, 8, new ModernRef("standalone_multi_item_random_tools_13002"), 449),
            new Injection("pyramidDesertyChest", 5, 1, 2, new ModernRef("standalone_multi_item_random_tools_13003"), 450)
        );
    }

    private static List<Injection> pyramidJungleChest() {
        return List.of(
            new Injection("pyramidJungleChest", 3, 4, 16, new FormMaterialRef("ingot", "arsenic_copper"), 452),
            new Injection("pyramidJungleChest", 3, 4, 16, new FormMaterialRef("plate", "arsenic_copper"), 453),
            new Injection("pyramidJungleChest", 3, 16, 64, new FormMaterialRef("tool_head_arrow", "arsenic_copper"), 454),
            new Injection("pyramidJungleChest", 1, 4, 16, new FormMaterialRef("tool_head_arrow", "trinium"), 455),
            new Injection("pyramidJungleChest", 12, 16, 64, new UnavailableRef("coin_au MTE coin wired in S8", "not yet ported; guarded by D-6"), 456),
            new Injection("pyramidJungleChest", 1, 16, 64, new UnavailableRef("coin_ke MTE coin wired in S8", "not yet ported; guarded by D-6"), 457),
            new Injection("pyramidJungleChest", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13000"), 458),
            new Injection("pyramidJungleChest", 15, 2, 8, new ModernRef("standalone_multi_item_random_tools_13001"), 459),
            new Injection("pyramidJungleChest", 5, 4, 8, new ModernRef("standalone_multi_item_random_tools_13002"), 460),
            new Injection("pyramidJungleChest", 5, 2, 4, new ModernRef("standalone_multi_item_random_tools_13003"), 461)
        );
    }

    private static List<Injection> pyramidJungleDispenser() {
        return List.of(
            new Injection("pyramidJungleDispenser", 30, 2, 8, new VanillaRef("fire_charge"), 463),
            new Injection("pyramidJungleDispenser", 20, 8, 16, new FormMaterialRef("arrow_gt_wood", "damascus_steel"), 464),
            new Injection("pyramidJungleDispenser", 1, 8, 16, new FormMaterialRef("arrow_gt_wood", "trinium"), 465)
        );
    }

    private static List<Injection> strongholdCorridor() {
        return List.of(
            new Injection("strongholdCorridor", 12, 1, 4, new FormMaterialRef("tool_head_sword", "steel"), 546),
            new Injection("strongholdCorridor", 6, 1, 4, new FormMaterialRef("tool_head_sword", "damascus_steel"), 547),
            new Injection("strongholdCorridor", 12, 1, 4, new FormMaterialRef("tool_head_axe_double", "steel"), 548),
            new Injection("strongholdCorridor", 6, 1, 4, new FormMaterialRef("tool_head_axe_double", "damascus_steel"), 549),
            new Injection("strongholdCorridor", 6, 16, 48, new FormMaterialRef("arrow_gt_wood", "damascus_steel"), 550),
            new Injection("strongholdCorridor", 6, 8, 24, new FormMaterialRef("arrow_gt_wood", "sterling_silver"), 551),
            new Injection("strongholdCorridor", 12, 16, 64, new UnavailableRef("coin_ag MTE coin wired in S8", "not yet ported; guarded by D-6"), 552)
        );
    }

    private static List<Injection> strongholdCrossing() {
        return List.of(
            new Injection("strongholdCrossing", 2, 4, 8, new FormMaterialRef("crate_gt_dust", "damascus_steel"), 528),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_dust", "steel"), 529),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_dust", "bronze"), 530),
            new Injection("strongholdCrossing", 4, 4, 8, new FormMaterialRef("crate_gt_dust", "brass"), 531),
            new Injection("strongholdCrossing", 2, 4, 8, new FormMaterialRef("crate_gt_ingot", "damascus_steel"), 532),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_ingot", "steel"), 533),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_ingot", "bronze"), 534),
            new Injection("strongholdCrossing", 4, 4, 8, new FormMaterialRef("crate_gt_ingot", "brass"), 535),
            new Injection("strongholdCrossing", 2, 4, 8, new FormMaterialRef("crate_gt_plate", "damascus_steel"), 536),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_plate", "steel"), 537),
            new Injection("strongholdCrossing", 4, 8, 16, new FormMaterialRef("crate_gt_plate", "bronze"), 538),
            new Injection("strongholdCrossing", 4, 4, 8, new FormMaterialRef("crate_gt_plate", "brass"), 539),
            new Injection("strongholdCrossing", 12, 16, 64, new UnavailableRef("coin_ag MTE coin wired in S8", "not yet ported; guarded by D-6"), 540),
            new Injection("strongholdCrossing", 5, 2, 8, new ModernRef("standalone_multi_item_random_tools_13000"), 541),
            new Injection("strongholdCrossing", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13001"), 542),
            new Injection("strongholdCrossing", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13003"), 543),
            new Injection("strongholdCrossing", 30, 2, 8, new ModernRef("standalone_multi_item_bottles_32761"), 544)
        );
    }

    private static List<Injection> strongholdLibrary() {
        return List.of(
            new Injection("strongholdLibrary", 1, 1, 9, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 515),
            new Injection("strongholdLibrary", 1, 1, 8, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 516),
            new Injection("strongholdLibrary", 1, 1, 7, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 517),
            new Injection("strongholdLibrary", 1, 1, 6, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 518),
            new Injection("strongholdLibrary", 1, 1, 5, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 519),
            new Injection("strongholdLibrary", 1, 1, 4, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 520),
            new Injection("strongholdLibrary", 1, 1, 3, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 521),
            new Injection("strongholdLibrary", 1, 1, 2, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 522),
            new Injection("strongholdLibrary", 1, 1, 1, new UnavailableRef("Paper_Magic_Research ThaumCraft content", "not yet ported; guarded by D-6"), 523),
            new Injection("strongholdLibrary", 40, 4, 8, new ModernRef("standalone_multi_item_books_32765"), 524),
            new Injection("strongholdLibrary", 20, 4, 16, new ModernRef("standalone_multi_item_books_32766"), 525)
        );
    }

    private static List<Injection> villageBlacksmith() {
        return List.of(
            new Injection("villageBlacksmith", 4, 8, 16, new ModernRef("standalone_multi_item_bottles_2200"), 489),
            new Injection("villageBlacksmith", 4, 8, 16, new ModernRef("standalone_multi_item_bottles_32764"), 490),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("ingot", "steel"), 491),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("plate", "steel"), 492),
            new Injection("villageBlacksmith", 2, 8, 24, new FormMaterialRef("stick", "steel"), 493),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("gear_gt_small", "steel"), 494),
            new Injection("villageBlacksmith", 2, 16, 48, new FormMaterialRef("tool_head_arrow", "steel"), 495),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("ingot", "bronze"), 496),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("plate", "bronze"), 497),
            new Injection("villageBlacksmith", 2, 8, 24, new FormMaterialRef("stick", "bronze"), 498),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("gear_gt_small", "bronze"), 499),
            new Injection("villageBlacksmith", 2, 16, 48, new FormMaterialRef("tool_head_arrow", "bronze"), 500),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("ingot", "brass"), 501),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("plate", "brass"), 502),
            new Injection("villageBlacksmith", 2, 8, 24, new FormMaterialRef("stick", "brass"), 503),
            new Injection("villageBlacksmith", 2, 4, 12, new FormMaterialRef("gear_gt_small", "brass"), 504),
            new Injection("villageBlacksmith", 2, 16, 48, new FormMaterialRef("tool_head_arrow", "brass"), 505),
            new Injection("villageBlacksmith", 1, 4, 12, new FormMaterialRef("ingot", "damascus_steel"), 506),
            new Injection("villageBlacksmith", 12, 16, 64, new UnavailableRef("coin_cu MTE coin wired in S8", "not yet ported; guarded by D-6"), 507),
            new Injection("villageBlacksmith", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13000"), 508),
            new Injection("villageBlacksmith", 15, 2, 8, new ModernRef("standalone_multi_item_random_tools_13001"), 509),
            new Injection("villageBlacksmith", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13002"), 510),
            new Injection("villageBlacksmith", 10, 2, 8, new ModernRef("standalone_multi_item_random_tools_13003"), 511),
            new Injection("villageBlacksmith", 40, 4, 8, new ModernRef("standalone_multi_item_books_32765"), 512),
            new Injection("villageBlacksmith", 20, 1, 2, new ModernRef("standalone_multi_item_books_32766"), 513)
        );
    }

    private Gt6VanillaChestLoot() {
    }
}
