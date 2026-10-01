// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.worldgen.OverworldTrees;

/**
 * Data catalog of the eight GT6-owned loot tables (GAP-6, pinned legacy
 * {@code 3703e403}, {@code gregtech/loaders/c/Loader_Loot.java} L81-L407) plus
 * the loot-table mapping of the four loot bags (GAP-8,
 * {@code MultiItemRandomTools.java} L583-L586).
 *
 * <p>D-6 ruling (DECISIONS D164): every legacy entry stays in this catalog —
 * external-mod (PHASE_13) entries carry their owning legacy mod id and
 * not-yet-ported entries name their legacy item — and {@link #resolvable}
 * guards them at roll/generation time. Nothing is culled from the data.</p>
 *
 * <p>Vanilla item paths use the 1.21 identifiers (legacy {@code Items.record_13}
 * → {@code music_disc_13}, {@code Blocks.tallgrass} → {@code short_grass},
 * {@code Items.reeds} → {@code sugar_cane}, {@code Blocks.waterlily} →
 * {@code lily_pad}). Vanilla-covered gems ({@code OP.gem.mat(MT.Diamond)},
 * {@code MT.Emerald}, {@code OP.dust.mat(MT.Redstone)}) resolve to the vanilla
 * items, matching the modern content catalog, which deliberately carries no
 * duplicate variants for them.</p>
 */
public final class Gt6LootTables {

    /** Reference to the item one loot entry may produce. */
    public sealed interface LootRef {
    }

    /** A vanilla item path (1.21 id). */
    public record VanillaRef(String path) implements LootRef {
    }

    /** A registered modern item path inside {@code gt6modern:}. */
    public record ModernRef(String path) implements LootRef {
    }

    /** A catalog material-form item ({@code form_<form>} + material component). */
    public record FormMaterialRef(String form, String material) implements LootRef {
    }

    /** A PHASE_13 external-mod entry (D-6): kept in data, guarded by mod id. */
    public record ExternalModRef(String modId, String legacyName) implements LootRef {
    }

    /** A GT6-owned entry whose modern item does not exist yet. */
    public record UnavailableRef(String legacyName, String reason) implements LootRef {
    }

    /** One legacy {@code addLoot(table, weight, min, max, item)} call. */
    public record LootEntry(String table, long weight, long minCount, long maxCount,
        LootRef ref, int legacyLine) {
    }

    /** One resolved bag/chest pick. */
    public record Roll(String table, LootRef ref, int count) {
    }

    public record LootTable(String name, long minRolls, long maxRolls,
        List<LootEntry> entries) {
    }

    private static final Set<String> MATERIAL_PATHS = MaterialCatalog.loadDefault()
        .entries().stream()
        .map(entry -> entry.id().value().path())
        .collect(Collectors.toUnmodifiableSet());

    /** True when a roll may produce this entry (D-6 load/roll-time guard). */
    public static boolean resolvable(LootEntry entry) {
        return switch (entry.ref()) {
            case VanillaRef ref -> true;
            case ModernRef ref -> true;
            case FormMaterialRef ref -> MATERIAL_PATHS.contains(ref.material());
            case ExternalModRef ref -> false;
            case UnavailableRef ref -> false;
        };
    }

    private static final List<LootTable> TABLES = List.of(
        flawless(), gems(), misc(), saplings(), seeds(), books(), matdicts(), bottles());

    public static List<LootTable> tables() {
        return TABLES;
    }

    public static LootTable table(String name) {
        return TABLES.stream().filter(candidate -> candidate.name().equals(name))
            .findFirst().orElseThrow();
    }

    private static LootEntry entry(String table, int line, long weight, long min, long max,
        LootRef ref) {
        return new LootEntry(table, weight, min, max, ref, line);
    }

    private static LootEntry form(String table, int line, long weight, long min, long max,
        String form, String material) {
        return entry(table, line, weight, min, max, new FormMaterialRef(form, material));
    }

    private static LootEntry vanilla(String table, int line, long weight, long min, long max,
        String path) {
        return entry(table, line, weight, min, max, new VanillaRef(path));
    }

    private static LootEntry modern(String table, int line, long weight, long min, long max,
        String path) {
        return entry(table, line, weight, min, max, new ModernRef(path));
    }

    private static LootEntry external(String table, int line, long weight, long min, long max,
        String modId, String legacyName) {
        return entry(table, line, weight, min, max, new ExternalModRef(modId, legacyName));
    }

    private static LootEntry missing(String table, int line, long weight, long min, long max,
        String legacyName, String reason) {
        return entry(table, line, weight, min, max, new UnavailableRef(legacyName, reason));
    }

    // Loader_Loot.java L81-L103.
    private static LootTable flawless() {
        String t = "gt.flawless";
        return new LootTable(t, 8, 24, List.of(
            form(t, 84, 2160, 1, 1, "gem_flawless", "diamond"),
            form(t, 85, 144, 1, 1, "gem_flawless", "diamond_pink"),
            form(t, 86, 1152, 1, 1, "gem_flawless", "emerald"),
            form(t, 87, 432, 1, 1, "gem_flawless", "aquamarine"),
            form(t, 88, 144, 1, 1, "gem_flawless", "morganite"),
            form(t, 89, 144, 1, 1, "gem_flawless", "heliodor"),
            form(t, 90, 144, 1, 1, "gem_flawless", "goshenite"),
            form(t, 91, 144, 1, 1, "gem_flawless", "bixbite"),
            form(t, 92, 144, 1, 1, "gem_flawless", "maxixe"),
            form(t, 93, 720, 1, 1, "gem_flawless", "ruby"),
            form(t, 94, 576, 1, 1, "gem_flawless", "blue_sapphire"),
            form(t, 95, 576, 1, 1, "gem_flawless", "green_sapphire"),
            form(t, 96, 144, 1, 1, "gem_flawless", "purple_sapphire"),
            form(t, 97, 144, 1, 1, "gem_flawless", "yellow_sapphire"),
            form(t, 98, 144, 1, 1, "gem_flawless", "orange_sapphire"),
            form(t, 99, 144, 1, 1, "gem_flawless", "craponite"),
            form(t, 100, 576, 1, 1, "gem_flawless", "amethyst"),
            form(t, 101, 576, 1, 1, "gem_flawless", "amber"),
            form(t, 102, 576, 1, 1, "gem_flawless", "jade"),
            form(t, 103, 432, 1, 1, "gem_flawless", "redstone")));
    }

    /** Legacy {@code OreDictMaterial.MATERIAL_ARRAY} scan for RANDOM_SMALL_GEM_ORE. */
    private static List<String> randomSmallGemOreMaterials() {
        return MaterialCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.propertyCallExpressions().stream()
                .anyMatch(expression -> expression.contains("RANDOM_SMALL_GEM_ORE")))
            .map(entry -> entry.id().value().path())
            .sorted()
            .toList();
    }

    // Loader_Loot.java L106-L126.
    private static LootTable gems() {
        String t = "gt.gems";
        java.util.List<LootEntry> entries = new java.util.ArrayList<>(List.of(
            // Diamond and Emerald plain gems are vanilla-covered items.
            vanilla(t, 109, 9216, 1, 4, "emerald"),
            vanilla(t, 110, 2160, 1, 4, "diamond"),
            form(t, 111, 2160, 2, 8, "gem_flawed", "diamond"),
            form(t, 112, 2160, 4, 16, "gem_chipped", "diamond"),
            form(t, 113, 144, 1, 4, "gem", "diamond_pink"),
            form(t, 114, 144, 2, 8, "gem_flawed", "diamond_pink"),
            form(t, 115, 144, 4, 16, "gem_chipped", "diamond_pink"),
            form(t, 116, 144, 1, 4, "gem", "craponite"),
            form(t, 117, 144, 2, 8, "gem_flawed", "craponite"),
            form(t, 118, 144, 4, 16, "gem_chipped", "craponite"),
            form(t, 119, 144, 1, 4, "gem", "amber"),
            form(t, 120, 144, 2, 8, "gem_flawed", "amber"),
            form(t, 121, 144, 4, 16, "gem_chipped", "amber")));
        for (String material : randomSmallGemOreMaterials()) {
            entries.add(form(t, 123, 144, 1, 4, "gem", material));
            entries.add(form(t, 124, 144, 2, 8, "gem_flawed", material));
            entries.add(form(t, 125, 144, 4, 16, "gem_chipped", material));
        }
        return new LootTable(t, 8, 24, List.copyOf(entries));
    }

    // Loader_Loot.java L129-L177.
    private static LootTable misc() {
        String t = "gt.misc";
        return new LootTable(t, 8, 24, List.of(
            vanilla(t, 132, 144, 1, 4, "name_tag"),
            vanilla(t, 133, 144, 2, 8, "leather"),
            vanilla(t, 134, 144, 2, 8, "flint"),
            vanilla(t, 135, 13, 1, 1, "music_disc_13"),
            vanilla(t, 136, 13, 1, 1, "music_disc_cat"),
            vanilla(t, 137, 13, 1, 1, "music_disc_blocks"),
            vanilla(t, 138, 13, 1, 1, "music_disc_chirp"),
            vanilla(t, 139, 13, 1, 1, "music_disc_far"),
            vanilla(t, 140, 13, 1, 1, "music_disc_mall"),
            vanilla(t, 141, 13, 1, 1, "music_disc_mellohi"),
            vanilla(t, 142, 13, 1, 1, "music_disc_stal"),
            vanilla(t, 143, 13, 1, 1, "music_disc_strad"),
            vanilla(t, 144, 13, 1, 1, "music_disc_ward"),
            vanilla(t, 145, 13, 1, 1, "music_disc_11"),
            vanilla(t, 146, 13, 1, 1, "music_disc_wait"),
            form(t, 147, 144, 3, 12, "billet", "neodymium"),
            form(t, 148, 144, 3, 12, "billet", "chromium"),
            form(t, 149, 144, 3, 12, "billet", "manganese"),
            form(t, 150, 144, 3, 12, "billet", "nickel"),
            form(t, 151, 144, 3, 12, "billet", "antimony"),
            form(t, 152, 144, 3, 12, "billet", "tin"),
            form(t, 153, 144, 3, 12, "billet", "zinc"),
            form(t, 154, 144, 3, 12, "billet", "copper"),
            form(t, 155, 144, 3, 12, "billet", "silver"),
            form(t, 156, 144, 3, 12, "billet", "gold"),
            form(t, 157, 144, 3, 12, "billet", "platinum"),
            form(t, 158, 144, 3, 12, "billet", "lead"),
            // Vanilla-covered redstone dust.
            vanilla(t, 159, 144, 3, 12, "redstone"),
            form(t, 160, 144, 3, 12, "rock_gt", "sky_stone"),
            form(t, 161, 144, 1, 2, "dust", "zeolite"),
            form(t, 162, 72, 1, 4, "rock_gt", "meteoric_iron"),
            form(t, 163, 72, 1, 1, "ore_raw", "meteoric_iron"),
            form(t, 164, 36, 2, 8, "stick", "blizz"),
            form(t, 165, 36, 2, 8, "stick", "blitz"),
            form(t, 166, 36, 2, 8, "stick", "basalz"),
            form(t, 167, 36, 2, 8, "stick", "breeze"),
            modern(t, 168, 48, 2, 8, "standalone_multi_item_cans_6"),
            modern(t, 169, 48, 2, 8, "standalone_multi_item_cans_46"),
            modern(t, 170, 48, 2, 8, "standalone_multi_item_cans_74"),
            // MTE 32713 has no modern port yet (D-6 guarded).
            missing(t, 171, 144, 3, 12, "IL.Dynamite", "MTE 32713 not ported"),
            modern(t, 172, 144, 1, 4, "standalone_multi_item_random_tools_5003"),
            modern(t, 173, 33, 1, 1, "standalone_multi_item_random_tools_5006"),
            modern(t, 174, 3, 1, 1, "standalone_multi_item_random_tools_5009"),
            missing(t, 175, 36, 1, 1, "IL.Porcelain_Cup", "MTE 32719 not ported"),
            modern(t, 176, 36, 2, 4, "standalone_multi_item_food_31999"),
            missing(t, 177, 36, 1, 2, "OP.chemtube.mat(MT.Mcg)",
                "material Mcg not ported")));
    }

    // Loader_Loot.java L180-L213.
    private static LootTable saplings() {
        String t = "gt.saplings";
        java.util.List<LootEntry> entries = new java.util.ArrayList<>(List.of(
            vanilla(t, 184, 288, 1, 4, "dead_bush"),
            vanilla(t, 185, 288, 1, 4, "short_grass"),
            // double_plant metas 0-5 (L187-L192).
            vanilla(t, 187, 144, 1, 1, "sunflower"),
            vanilla(t, 188, 144, 1, 1, "lilac"),
            vanilla(t, 189, 144, 1, 1, "tall_grass"),
            vanilla(t, 190, 144, 1, 1, "large_fern"),
            vanilla(t, 191, 144, 1, 1, "rose_bush"),
            vanilla(t, 192, 144, 1, 1, "peony"),
            vanilla(t, 193, 144, 1, 1, "brown_mushroom"),
            vanilla(t, 194, 144, 1, 1, "red_mushroom"),
            vanilla(t, 195, 144, 1, 1, "cactus"),
            vanilla(t, 196, 144, 1, 1, "sugar_cane"),
            // The MD.MC-owned vanilla saplings (L199).
            vanilla(t, 199, 144, 1, 1, "oak_sapling"),
            vanilla(t, 199, 144, 1, 1, "spruce_sapling"),
            vanilla(t, 199, 144, 1, 1, "birch_sapling"),
            vanilla(t, 199, 144, 1, 1, "jungle_sapling"),
            vanilla(t, 199, 144, 1, 1, "acacia_sapling"),
            vanilla(t, 199, 144, 1, 1, "dark_oak_sapling")));
        // The MD.GT-owned saplings: every modern OverworldTrees species (L201).
        for (OverworldTrees.Species species : OverworldTrees.SPECIES) {
            entries.add(modern(t, 201, 144, 1, 1, species.saplingBlock().path()));
        }
        return new LootTable(t, 8, 24, List.copyOf(entries));
    }

    // Loader_Loot.java L216-L334.
    private static LootTable seeds() {
        String t = "gt.seeds";
        java.util.List<LootEntry> entries = new java.util.ArrayList<>(List.of(
            vanilla(t, 220, 144, 4, 12, "potato"),
            vanilla(t, 221, 144, 4, 12, "carrot"),
            vanilla(t, 222, 144, 4, 12, "cocoa_beans"),
            // BlocksGT.Glowtus 16 colors (L223-L224) collapse onto the one
            // modern 16-variant glowtus block item; the aggregate weight of
            // 144 matches legacy exactly.
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            modern(t, 224, 9, 8, 24, "glowtus"),
            vanilla(t, 225, 144, 8, 24, "lily_pad"),
            vanilla(t, 227, 144, 16, 48, "wheat_seeds"),
            vanilla(t, 228, 144, 16, 48, "pumpkin_seeds"),
            vanilla(t, 229, 144, 16, 48, "melon_seeds"),
            // PHASE_13 external-mod seeds (L230-L334), guarded per legacy mod.
            external(t, 230, 144, 16, 48, "MD.EtFu", "EtFu_Beet_Seeds"),
            external(t, 231, 144, 16, 48, "MD.GaSu", "IL.GaSu_Beet_Seeds"),
            external(t, 232, 144, 16, 48, "MD.BoP", "IL.BoP_Turnip_Seeds"),
            external(t, 233, 144, 16, 48, "MD.GaSu", "camelliaSeeds"),
            external(t, 234, 144, 16, 48, "MD.GaNe", "witherShrubSeeds"),
            external(t, 235, 144, 16, 48, "MD.GaNe", "ghostSeeds"),
            external(t, 236, 144, 16, 48, "MD.GaNe", "quarzBerrySeeds"),
            external(t, 237, 144, 16, 48, "MD.GaNe", "hellBushSeeds"),
            external(t, 238, 144, 16, 48, "MD.ChocoCraft", "Loverly_Gysahl"),
            external(t, 239, 144, 16, 48, "MD.ChocoCraft", "Red_Gysahl"),
            external(t, 240, 144, 16, 48, "MD.ChocoCraft", "Golden_Gysahl"),
            external(t, 241, 144, 16, 48, "MD.RoC", "rotarycraft_item_canola"),
            external(t, 242, 144, 16, 48, "MD.GrC_Milk", "grcmilk.SeedThistle"),
            external(t, 243, 144, 16, 48, "MD.SC2", "ItemTeaSeed"),
            external(t, 244, 144, 16, 48, "MD.ERE", "cabbageSeeds"),
            external(t, 245, 144, 16, 48, "MD.Bamboo", "seedrice"),
            external(t, 246, 144, 16, 48, "MD.EBXL", "extrabiomes.seed"),
            external(t, 247, 144, 16, 48, "MD.WTCH", "seedsmandrake"),
            external(t, 248, 144, 16, 48, "MD.WTCH", "seedswormwood"),
            external(t, 249, 144, 16, 48, "MD.WTCH", "seedssnowbell"),
            external(t, 250, 144, 16, 48, "MD.WTCH", "seedsartichoke"),
            external(t, 251, 144, 16, 48, "MD.WTCH", "seedswolfsbane"),
            external(t, 252, 144, 16, 48, "MD.WTCH", "seedsbelladonna"),
            external(t, 253, 144, 16, 48, "MD.NeLi", "GhastlyGourdSeeds"),
            external(t, 254, 144, 16, 48, "MD.NeLi", "AbyssalOatSeeds"),
            external(t, 255, 144, 16, 48, "MD.NeLi", "DevilishMaizeSeeds"),
            external(t, 256, 144, 16, 48, "MD.NeLi", "HellderBerrySeeds"),
            external(t, 257, 144, 16, 48, "MD.PMP", "seedBeet"),
            external(t, 258, 144, 16, 48, "MD.PMP", "seedBellPepperOrange"),
            external(t, 259, 144, 16, 48, "MD.PMP", "seedBellPepperRed"),
            external(t, 260, 144, 16, 48, "MD.PMP", "seedBellPepperYellow"),
            external(t, 261, 144, 16, 48, "MD.PMP", "seedBroccoli"),
            external(t, 262, 144, 16, 48, "MD.PMP", "seedCassava"),
            external(t, 263, 144, 16, 48, "MD.PMP", "seedCelery"),
            external(t, 264, 144, 16, 48, "MD.PMP", "seedCorn"),
            external(t, 265, 144, 16, 48, "MD.PMP", "seedCucumber"),
            external(t, 266, 144, 16, 48, "MD.PMP", "seedEggplant"),
            external(t, 267, 144, 16, 48, "MD.PMP", "seedGreenBean"),
            external(t, 268, 144, 16, 48, "MD.PMP", "seedLeek"),
            external(t, 269, 144, 16, 48, "MD.PMP", "seedLettuce"),
            external(t, 270, 144, 16, 48, "MD.PMP", "seedOnion"),
            external(t, 271, 144, 16, 48, "MD.PMP", "seedSorrel"),
            external(t, 272, 144, 16, 48, "MD.PMP", "seedSpinach"),
            external(t, 273, 144, 16, 48, "MD.PMP", "seedTomato"),
            external(t, 274, 144, 16, 48, "MD.PMP", "foodQuinoaSeeds"),
            external(t, 275, 144, 16, 48, "MD.HaC", "artichokeseedItem"),
            external(t, 276, 144, 16, 48, "MD.HaC", "asparagusseedItem"),
            external(t, 277, 144, 16, 48, "MD.HaC", "bambooshootseedItem"),
            external(t, 278, 144, 16, 48, "MD.HaC", "barleyseedItem"),
            external(t, 279, 144, 16, 48, "MD.HaC", "beanseedItem"),
            external(t, 280, 144, 16, 48, "MD.HaC", "beetseedItem"),
            external(t, 281, 144, 16, 48, "MD.HaC", "bellpepperseedItem"),
            external(t, 282, 144, 16, 48, "MD.HaC", "blackberryseedItem"),
            external(t, 283, 144, 16, 48, "MD.HaC", "blueberryseedItem"),
            external(t, 284, 144, 16, 48, "MD.HaC", "broccoliseedItem"),
            external(t, 285, 144, 16, 48, "MD.HaC", "brusselsproutseedItem"),
            external(t, 286, 144, 16, 48, "MD.HaC", "cabbageseedItem"),
            external(t, 287, 144, 16, 48, "MD.HaC", "cactusfruitseedItem"),
            external(t, 288, 144, 16, 48, "MD.HaC", "candleberryseedItem"),
            external(t, 289, 144, 16, 48, "MD.HaC", "cantaloupeseedItem"),
            external(t, 290, 144, 16, 48, "MD.HaC", "cauliflowerseedItem"),
            external(t, 291, 144, 16, 48, "MD.HaC", "celeryseedItem"),
            external(t, 292, 144, 16, 48, "MD.HaC", "chilipepperseedItem"),
            external(t, 293, 144, 16, 48, "MD.HaC", "coffeeseedItem"),
            external(t, 294, 144, 16, 48, "MD.HaC", "cornseedItem"),
            external(t, 295, 144, 16, 48, "MD.HaC", "cottonseedItem"),
            external(t, 296, 144, 16, 48, "MD.HaC", "cranberryseedItem"),
            external(t, 297, 144, 16, 48, "MD.HaC", "cucumberseedItem"),
            external(t, 298, 144, 16, 48, "MD.HaC", "curryleafseedItem"),
            external(t, 299, 144, 16, 48, "MD.HaC", "eggplantseedItem"),
            external(t, 300, 144, 16, 48, "MD.HaC", "garlicseedItem"),
            external(t, 301, 144, 16, 48, "MD.HaC", "gingerseedItem"),
            external(t, 302, 144, 16, 48, "MD.HaC", "grapeseedItem"),
            external(t, 303, 144, 16, 48, "MD.HaC", "kiwiseedItem"),
            external(t, 304, 144, 16, 48, "MD.HaC", "leekseedItem"),
            external(t, 305, 144, 16, 48, "MD.HaC", "lettuceseedItem"),
            external(t, 306, 144, 16, 48, "MD.HaC", "mustardseedItem"),
            external(t, 307, 144, 16, 48, "MD.HaC", "oatsseedItem"),
            external(t, 308, 144, 16, 48, "MD.HaC", "okraseedItem"),
            external(t, 309, 144, 16, 48, "MD.HaC", "onionseedItem"),
            external(t, 310, 144, 16, 48, "MD.HaC", "parsnipseedItem"),
            external(t, 311, 144, 16, 48, "MD.HaC", "peanutseedItem"),
            external(t, 312, 144, 16, 48, "MD.HaC", "peasseedItem"),
            external(t, 313, 144, 16, 48, "MD.HaC", "pineappleseedItem"),
            external(t, 314, 144, 16, 48, "MD.HaC", "radishseedItem"),
            external(t, 315, 144, 16, 48, "MD.HaC", "raspberryseedItem"),
            external(t, 316, 144, 16, 48, "MD.HaC", "rhubarbseedItem"),
            external(t, 317, 144, 16, 48, "MD.HaC", "riceseedItem"),
            external(t, 318, 144, 16, 48, "MD.HaC", "rutabagaseedItem"),
            external(t, 319, 144, 16, 48, "MD.HaC", "ryeseedItem"),
            external(t, 320, 144, 16, 48, "MD.HaC", "scallionseedItem"),
            external(t, 321, 144, 16, 48, "MD.HaC", "seaweedseedItem"),
            external(t, 322, 144, 16, 48, "MD.HaC", "sesameseedsseedItem"),
            external(t, 323, 144, 16, 48, "MD.HaC", "soybeanseedItem"),
            external(t, 324, 144, 16, 48, "MD.HaC", "spiceleafseedItem"),
            external(t, 325, 144, 16, 48, "MD.HaC", "spinachseedItem"),
            external(t, 326, 144, 16, 48, "MD.HaC", "strawberryseedItem"),
            external(t, 327, 144, 16, 48, "MD.HaC", "sweetpotatoseedItem"),
            external(t, 328, 144, 16, 48, "MD.HaC", "teaseedItem"),
            external(t, 329, 144, 16, 48, "MD.HaC", "tomatoseedItem"),
            external(t, 330, 144, 16, 48, "MD.HaC", "turnipseedItem"),
            external(t, 331, 144, 16, 48, "MD.HaC", "waterchestnutseedItem"),
            external(t, 332, 144, 16, 48, "MD.HaC", "whitemushroomseedItem"),
            external(t, 333, 144, 16, 48, "MD.HaC", "wintersquashseedItem"),
            external(t, 334, 144, 16, 48, "MD.HaC", "zucchiniseedItem")));
        return new LootTable(t, 8, 24, List.copyOf(entries));
    }

    // Loader_Loot.java L337-L356: the seventeen GT6 manuals have no modern
    // items yet; the entries stay in data (D-6).
    private static LootTable books() {
        String t = "gt.books";
        String[] manuals = {
            "Manual_Hunting_Creeper", "Manual_Hunting_Skeleton", "Manual_Hunting_Zombie",
            "Manual_Hunting_Spider", "Manual_Hunting_End", "Manual_Hunting_Blaze",
            "Manual_Hunting_Witch", "Manual_Elements", "Manual_Alloys",
            "Manual_Smeltery", "Manual_Extenders", "Manual_Printer", "Manual_Steam",
            "Manual_Random", "Manual_Tools", "Manual_Enchantments", "Manual_Reactors"};
        java.util.List<LootEntry> entries = new java.util.ArrayList<>();
        for (int i = 0; i < manuals.length; i++) {
            entries.add(missing(t, 340 + i, 144, 1, 1, "ST.book(" + manuals[i] + ")",
                "manual book not ported"));
        }
        return new LootTable(t, 8, 24, List.copyOf(entries));
    }

    // Loader_Loot.java L359-L364. Legacy rolls one dictionary book per
    // material (mDictionaryBook); the modern port carries the two static
    // dictionary books, so the table rolls those two (documented deviation).
    private static LootTable matdicts() {
        String t = "gt.matdicts";
        return new LootTable(t, 8, 24, List.of(
            modern(t, 364, 144, 1, 1, "standalone_multi_item_books_32002"),
            modern(t, 364, 144, 1, 1, "standalone_multi_item_books_32003")));
    }

    // Loader_Loot.java L367-L407.
    private static LootTable bottles() {
        String t = "gt.bottles";
        return new LootTable(t, 8, 24, List.of(
            vanilla(t, 370, 288, 1, 1, "experience_bottle"),
            missing(t, 371, 144, 1, 1, "IL.Bottle_Empty",
                "no modern empty-bottle form variant"),
            modern(t, 372, 144, 1, 1, "standalone_multi_item_bottles_1100"),
            modern(t, 373, 144, 1, 1, "standalone_multi_item_bottles_1102"),
            modern(t, 374, 144, 1, 1, "standalone_multi_item_bottles_1200"),
            // L375: EtFu honey bottle falls back to the GT honey bottle; the
            // fallback is the always-present modern item.
            modern(t, 375, 144, 1, 1, "standalone_multi_item_bottles_1300"),
            modern(t, 376, 144, 1, 1, "standalone_multi_item_bottles_32763"),
            modern(t, 377, 144, 1, 1, "standalone_multi_item_bottles_2200"),
            modern(t, 378, 36, 1, 1, "standalone_multi_item_bottles_2201"),
            modern(t, 379, 36, 1, 1, "standalone_multi_item_bottles_2202"),
            modern(t, 380, 144, 1, 1, "standalone_multi_item_bottles_32762"),
            modern(t, 381, 144, 1, 1, "standalone_multi_item_bottles_32766"),
            modern(t, 382, 144, 1, 1, "standalone_multi_item_bottles_32764"),
            // L383: HBM mercury bottle falls back to the GT mercury bottle.
            modern(t, 383, 144, 1, 1, "standalone_multi_item_bottles_32765"),
            modern(t, 384, 144, 1, 1, "standalone_multi_item_bottles_1700"),
            modern(t, 385, 144, 1, 1, "standalone_multi_item_bottles_32000"),
            modern(t, 386, 144, 1, 1, "standalone_multi_item_bottles_32001"),
            modern(t, 387, 144, 1, 1, "standalone_multi_item_bottles_701"),
            modern(t, 388, 144, 1, 1, "standalone_multi_item_bottles_1600"),
            modern(t, 389, 144, 1, 1, "standalone_multi_item_bottles_3500"),
            modern(t, 391, 36, 1, 1, "standalone_multi_item_bottles_3700"),
            missing(t, 392, 36, 1, 1, "FL.Med_Heal", "medical bottle not ported"),
            modern(t, 393, 36, 1, 1, "standalone_multi_item_bottles_30001"),
            modern(t, 394, 36, 1, 1, "standalone_multi_item_bottles_204"),
            // L396-L407: the twelve basic potion bottles have no modern item.
            potion(t, 396, "Speed_1"),
            potion(t, 397, "Slowness_1S"),
            potion(t, 398, "Strength_1"),
            potion(t, 399, "Weakness_1S"),
            potion(t, 400, "Regen_1"),
            potion(t, 401, "Heal_1S"),
            potion(t, 402, "Poison_1S"),
            potion(t, 403, "Harm_1S"),
            potion(t, 404, "FireResistance_1"),
            potion(t, 405, "NightVision_1"),
            potion(t, 406, "WaterBreathing_1"),
            potion(t, 407, "Invisibility_1")));
    }

    private static LootEntry potion(String table, int line, String legacyFluid) {
        return missing(table, line, 144, 1, 1, "FL.Potion_" + legacyFluid,
            "basic potion bottle not ported");
    }

    private Gt6LootTables() {
    }

    static {
        // Fail fast if a material-path filter was written with a namespace
        // prefix by mistake; the paths above are namespace-free on purpose.
        for (String path : MATERIAL_PATHS) {
            if (path.contains(":")) {
                throw new IllegalStateException("material path leak: " + path);
            }
        }
    }
}
