// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.registry.NamespacedId;

/** Hard baseline/replacement invariants shared by automated and future T103 runs. */
public final class WorldgenAuditPolicy {
    public static final Set<NamespacedId> VANILLA_OVERWORLD_METAL_ORES = ids(
        "minecraft:copper_ore",
        "minecraft:deepslate_copper_ore",
        "minecraft:iron_ore",
        "minecraft:deepslate_iron_ore",
        "minecraft:gold_ore",
        "minecraft:deepslate_gold_ore"
    );
    /**
     * T127G W-A1 (D088): the two vanilla Overworld coal placed features
     * (ore_coal_upper / ore_coal_lower) are removed together with enabling the
     * legacy coal-family large veins, so their blocks must be absent too.
     */
    public static final Set<NamespacedId> VANILLA_OVERWORLD_COAL_ORES = ids(
        "minecraft:coal_ore",
        "minecraft:deepslate_coal_ore"
    );
    /**
     * T127G task 4 (D089): the vanilla Overworld diamond, lapis and redstone
     * placed features are removed together with enabling the legacy
     * ore.large.diamond / lapis / redstone veins, so their blocks must be absent.
     */
    public static final Set<NamespacedId> VANILLA_OVERWORLD_GEM_ORES = ids(
        "minecraft:diamond_ore",
        "minecraft:deepslate_diamond_ore",
        "minecraft:lapis_ore",
        "minecraft:deepslate_lapis_ore",
        "minecraft:redstone_ore",
        "minecraft:deepslate_redstone_ore"
    );
    /** D139: only Loader_Worldgen L163-L173's nine sites may use these eight targets. */
    public static final Set<NamespacedId> STONE_LAYER_EXPLICIT_TARGETS = ids(
        "minecraft:emerald_ore", "minecraft:diamond_ore", "minecraft:lapis_ore",
        "minecraft:redstone_ore", "minecraft:gold_ore", "minecraft:iron_ore",
        "minecraft:coal_ore", "minecraft:infested_stone"
    );
    public static final NamespacedId NETHER_GOLD_ORE = NamespacedId.parse(
        "minecraft:nether_gold_ore"
    );
    public static final Set<NamespacedId> VANILLA_NOISE_VEIN_RAW_BLOCKS = ids(
        "minecraft:raw_copper_block",
        "minecraft:raw_iron_block"
    );
    /**
     * Every host-aware ore block derived from the core material registry
     * (all ORE_FORMS materials, stone + deepslate host variants) plus the
     * T127G task 6 (D092) small-ore family for the Overworld small-ore
     * catalog primaries (the same family the bedrock-ore trails place), plus
     * the exact gravel/sand alternate carriers for every primary emitted by
     * a current vanilla-dimension SMALL_ORE producer, the exact-Netherrack
     * carriers (D099/D100), and
     * the exact-End-Stone carriers (D122).
     * Derived instead of hand-listed since T127G task 4 (D089): a static
     * list would silently drift.
     */
    public static final Set<NamespacedId> GT6_REPLACEMENT_ORES = gt6OreBlocks();
    /**
     * T127G task 9 (D096): the six GT-owned fluid-spring body blocks
     * (four oils, natural gas, geothermal water; the lava spring uses the
     * vanilla block). Tracked so the audit counts rows (and the digest
     * covers) the spring bodies - the ore digest alone is not evidence
     * that springs generated.
     */
    public static final Set<NamespacedId> GT6_SPRING_FLUID_BODIES = ids(
        "gt6modern:liquid_extra_heavy_oil",
        "gt6modern:liquid_heavy_oil",
        "gt6modern:liquid_medium_oil",
        "gt6modern:liquid_light_oil",
        "gt6modern:gas_natural_gas",
        "gt6modern:watergeothermal"
    );
    /**
     * T127G task 10 (D097): the decoration blocks of the W-G/H batch -
     * the three surface-water fluid blocks, the prismarine pylon pair,
     * the three GT sand variants, peat, the four ground logs, the nine
     * tree log/leaves pairs, and the sticks/glowtus/bush plant blocks,
     * plus red clay from W-I3a, the Nether rack from W-I3b and the twelve
     * Nether indicator/crystal carriers — 48 blocks in total. Tracked so
     * the audit digest covers the decoration
     * placements; counted separately from ore by the qa scripts.
     */
    public static final Set<NamespacedId> GT6_DECOR_BLOCKS = ids(
        "gt6modern:sea_water",
        "gt6modern:riverwater",
        "gt6modern:water_dirty",
        "gt6modern:prismarine_dark",
        "gt6modern:prismarine_light",
        "gt6modern:sand_magnetite",
        "gt6modern:sand_basaltic_mineral",
        "gt6modern:sand_granitic_mineral",
        "gt6modern:peat",
        "gt6modern:log_dry",
        "gt6modern:log_rotten",
        "gt6modern:log_mossy",
        "gt6modern:log_frozen",
        "gt6modern:rubber_log",
        "gt6modern:rubber_leaves",
        "gt6modern:maple_log",
        "gt6modern:maple_leaves",
        "gt6modern:willow_log",
        "gt6modern:willow_leaves",
        "gt6modern:bluemahoe_log",
        "gt6modern:bluemahoe_leaves",
        "gt6modern:hazel_log",
        "gt6modern:hazel_leaves",
        "gt6modern:cinnamon_log",
        "gt6modern:cinnamon_leaves",
        "gt6modern:coconut_log",
        "gt6modern:coconut_leaves",
        "gt6modern:rainbowood_log",
        "gt6modern:rainbowood_leaves",
        "gt6modern:bluespruce_log",
        "gt6modern:bluespruce_leaves",
        "gt6modern:sticks",
        "gt6modern:glowtus",
        "gt6modern:bush",
        "gt6modern:red_clay",
        "gt6modern:nether_rock_indicator",
        "gt6modern:nether_crystal_arsenopyrite",
        "gt6modern:nether_crystal_chalcopyrite",
        "gt6modern:nether_crystal_cinnabar",
        "gt6modern:nether_crystal_cobaltite",
        "gt6modern:nether_crystal_galena",
        "gt6modern:nether_crystal_kesterite",
        "gt6modern:nether_crystal_molybdenite",
        "gt6modern:nether_crystal_pyrite",
        "gt6modern:nether_crystal_sphalerite",
        "gt6modern:nether_crystal_stannite",
        "gt6modern:nether_crystal_stibnite",
        "gt6modern:nether_crystal_tetrahedrite"
    );
    public static final Set<NamespacedId> ALL_TRACKED_ORES;
    /**
     * T127G-W-I2 (D100): dimensions the fixed-seed audit lane accepts. The
     * Overworld keeps the full replacement assertions; the Nether window
     * redefines the vanilla stance (vanilla nether quartz/gold/debris are
     * untracked and allowed - legacy was additive on top of vanilla) and
     * requires only that the Overworld vanilla families stay absent and the
     * GT6 carriers appear in GT6_REPLACEMENT mode.
     */
    public static final Set<NamespacedId> AUDITED_DIMENSIONS = Set.of(
        NamespacedId.parse("minecraft:overworld"),
        NamespacedId.parse("minecraft:the_nether"),
        // T127G-W-END (D122): the End dimension audit window (main island).
        NamespacedId.parse("minecraft:the_end")
    );
    public static final NamespacedId NETHER_DIMENSION = NamespacedId.parse(
        "minecraft:the_nether"
    );
    /** T127G-W-END (D122): the End audit window dimension. */
    public static final NamespacedId END_DIMENSION = NamespacedId.parse(
        "minecraft:the_end"
    );

    static {
        TreeSet<NamespacedId> all = new TreeSet<>(VANILLA_OVERWORLD_METAL_ORES);
        all.addAll(VANILLA_OVERWORLD_COAL_ORES);
        all.addAll(VANILLA_OVERWORLD_GEM_ORES);
        all.addAll(STONE_LAYER_EXPLICIT_TARGETS);
        all.add(NETHER_GOLD_ORE);
        all.addAll(VANILLA_NOISE_VEIN_RAW_BLOCKS);
        all.addAll(GT6_REPLACEMENT_ORES);
        all.addAll(GT6_SPRING_FLUID_BODIES);
        all.addAll(GT6_DECOR_BLOCKS);
        ALL_TRACKED_ORES = Set.copyOf(all);
    }

    private WorldgenAuditPolicy() {
    }

    public static List<String> violations(WorldgenDistributionSnapshot snapshot) {
        TreeSet<String> violations = new TreeSet<>();
        boolean nether = snapshot.dimensionId().equals(NETHER_DIMENSION);
        // T127G-W-END (D122): the End window follows the D100 Nether stance
        // (no vanilla Overworld ore families may leak) plus the D122 vein
        // stance (ORE_END identities exist, so replacement mode must carry
        // at least one vein identity).
        boolean end = snapshot.dimensionId().equals(END_DIMENSION);
        if (!AUDITED_DIMENSIONS.contains(snapshot.dimensionId())) {
            violations.add("audit_dimension_unsupported");
        }
        if (!nether && !end && snapshot.blockTotal(List.of(NETHER_GOLD_ORE)) != 0) {
            violations.add("nether_gold_ore_present_in_overworld_bounds");
        }
        long vanillaTotal = snapshot.blockTotal(VANILLA_OVERWORLD_METAL_ORES);
        long vanillaNoiseVeinRawTotal = snapshot.blockTotal(
            VANILLA_NOISE_VEIN_RAW_BLOCKS
        );
        long gt6Total = snapshot.blockTotal(GT6_REPLACEMENT_ORES);
        if (nether || end) {
            // D100 Nether stance: vanilla Nether ores (quartz/gold/debris)
            // are deliberately untracked and allowed (legacy additive
            // semantics); only the Overworld vanilla families must never
            // leak into the Nether window and the GT6 carriers must appear
            // in GT6_REPLACEMENT mode. Nether windows carry no large-vein
            // identities (no ORE_NETHER vein list was migrated), so the
            // overworld vein assertions do not apply.
            if (vanillaTotal != 0) {
                violations.add("nether_contains_vanilla_overworld_metal_ore");
            }
            if (snapshot.blockTotal(VANILLA_OVERWORLD_COAL_ORES) != 0) {
                violations.add("nether_contains_vanilla_overworld_coal_ore");
            }
            if (snapshot.blockTotal(VANILLA_OVERWORLD_GEM_ORES) != 0) {
                violations.add("nether_contains_vanilla_overworld_gem_ore");
            }
            if (vanillaNoiseVeinRawTotal != 0) {
                violations.add("nether_contains_vanilla_noise_vein_raw_block");
            }
            switch (snapshot.mode()) {
                case VANILLA_BASELINE -> {
                    if (gt6Total != 0) {
                        violations.add("vanilla_baseline_contains_gt6_replacement_ore");
                    }
                }
                case GT6_REPLACEMENT -> {
                    if (gt6Total == 0) {
                        violations.add("replacement_contains_no_gt6_ore");
                    }
                    // D122: unlike the Nether, the End carries migrated
                    // ORE_END vein identities, so a replacement window over
                    // the main island must record at least one.
                    if (end && snapshot.veins().isEmpty()) {
                        violations.add("replacement_contains_no_gt6_vein_identity");
                    }
                }
            }
            return List.copyOf(violations);
        }
        switch (snapshot.mode()) {
            case VANILLA_BASELINE -> {
                if (vanillaTotal == 0) {
                    violations.add("vanilla_baseline_contains_no_tracked_metal_ore");
                }
                if (gt6Total != 0) {
                    violations.add("vanilla_baseline_contains_gt6_replacement_ore");
                }
                if (!snapshot.veins().isEmpty()) {
                    violations.add("vanilla_baseline_contains_gt6_vein_identities");
                }
            }
            case GT6_REPLACEMENT -> {
                // D139 keeps all five vanilla feature-removal modifiers.
                // Their absence is verified against runtime biome feature
                // lists; stone-layer-owned explicit normal targets are not
                // proof of a vanilla-feature leak. Copper/deep variants stay
                // forbidden, and the Nether/End branch above is unchanged.
                if (unexpectedVanillaTotal(snapshot, VANILLA_OVERWORLD_METAL_ORES) != 0) {
                    violations.add("replacement_contains_vanilla_overworld_metal_ore");
                }
                if (unexpectedVanillaTotal(snapshot, VANILLA_OVERWORLD_COAL_ORES) != 0) {
                    violations.add("replacement_contains_vanilla_overworld_coal_ore");
                }
                if (unexpectedVanillaTotal(snapshot, VANILLA_OVERWORLD_GEM_ORES) != 0) {
                    violations.add("replacement_contains_vanilla_overworld_gem_ore");
                }
                if (vanillaNoiseVeinRawTotal != 0) {
                    violations.add("replacement_contains_vanilla_noise_vein_raw_block");
                }
                if (gt6Total == 0) {
                    violations.add("replacement_contains_no_gt6_ore");
                }
                if (snapshot.veins().isEmpty()) {
                    violations.add("replacement_contains_no_gt6_vein_identity");
                }
            }
        }
        return List.copyOf(violations);
    }

    private static long unexpectedVanillaTotal(WorldgenDistributionSnapshot snapshot,
        Set<NamespacedId> family) {
        return snapshot.blockTotal(family.stream()
            .filter(id -> !STONE_LAYER_EXPLICIT_TARGETS.contains(id)).toList());
    }

    public static void requireValid(WorldgenDistributionSnapshot snapshot) {
        List<String> violations = violations(snapshot);
        if (!violations.isEmpty()) {
            throw new IllegalStateException(
                "Worldgen audit invariant failure: " + String.join(",", violations)
            );
        }
    }

    private static Set<NamespacedId> ids(String... values) {
        TreeSet<NamespacedId> ids = new TreeSet<>();
        for (String value : values) {
            ids.add(NamespacedId.parse(value));
        }
        return Set.copyOf(ids);
    }

    private static Set<NamespacedId> gt6OreBlocks() {
        TreeSet<NamespacedId> ids = new TreeSet<>();
        java.util.Set<String> smallOrePaths = new java.util.HashSet<>();
        java.util.Set<String> activeSmallOrePaths = new java.util.HashSet<>();
        for (var definition
                : org.gt6modern.core.worldgen.OverworldSmallOres.catalog().definitions()) {
            smallOrePaths.add(definition.primaryMaterial().value().path());
            activeSmallOrePaths.add(definition.primaryMaterial().value().path());
        }
        for (var definition
                : org.gt6modern.core.worldgen.NetherSmallOres.catalog().definitions()) {
            activeSmallOrePaths.add(definition.primaryMaterial().value().path());
        }
        for (var definition
                : org.gt6modern.core.worldgen.EndSmallOres.catalog().definitions()) {
            activeSmallOrePaths.add(definition.primaryMaterial().value().path());
        }
        for (var definition
                : org.gt6modern.core.worldgen.OverworldBedrockOres.catalog().definitions()) {
            activeSmallOrePaths.add(definition.primaryMaterial().value().path());
        }
        for (var definition
                : org.gt6modern.core.worldgen.NetherBedrockOres.catalog().definitions()) {
            activeSmallOrePaths.add(definition.primaryMaterial().value().path());
        }
        org.gt6modern.core.material.StoneLayerOreMaterials.siteOnlySmallCarrierIds()
            .forEach(id -> smallOrePaths.add(id.value().path()));
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.StarterMaterials.createRegistry().values()) {
            if (!material.hasTag(org.gt6modern.core.material.MaterialTags.ORE_FORMS)) {
                continue;
            }
            String path = material.id().value().path();
            ids.add(NamespacedId.parse("gt6modern:" + path + "_ore"));
            ids.add(NamespacedId.parse("gt6modern:deepslate_" + path + "_ore"));
            if (smallOrePaths.contains(path)) {
                ids.add(NamespacedId.parse("gt6modern:small_" + path + "_ore"));
                ids.add(NamespacedId.parse("gt6modern:deepslate_small_" + path + "_ore"));
            }
        }
        for (String path : activeSmallOrePaths) {
            ids.add(NamespacedId.parse("gt6modern:gravel_small_" + path + "_ore"));
            ids.add(NamespacedId.parse("gt6modern:sand_small_" + path + "_ore"));
        }
        for (var definition : org.gt6modern.core.worldgen.StarterOverworldOreVeins
            .catalog().definitions()) {
            for (var material : definition.materials().distinctMaterials()) {
                String path = material.value().path();
                ids.add(NamespacedId.parse("gt6modern:gravel_" + path + "_ore"));
                ids.add(NamespacedId.parse("gt6modern:sand_" + path + "_ore"));
            }
        }
        for (var definition
                : org.gt6modern.core.worldgen.NetherSmallOres.catalog().definitions()) {
            String path = definition.primaryMaterial().value().path();
            ids.add(NamespacedId.parse("gt6modern:netherrack_small_" + path + "_ore"));
        }
        // T127G-W-I2 (D100): the Nether bedrock-ore catalog primaries carry
        // both netherrack small carriers (muffin scatter + trails) and the
        // normal netherrack carriers (muffin ore blob, legacy
        // BlocksGT.oreNetherrack lane).
        for (var definition
                : org.gt6modern.core.worldgen.NetherBedrockOres.catalog().definitions()) {
            String path = definition.primaryMaterial().value().path();
            ids.add(NamespacedId.parse("gt6modern:netherrack_small_" + path + "_ore"));
            ids.add(NamespacedId.parse("gt6modern:netherrack_" + path + "_ore"));
        }
        // T127G-W-END (D122; renumbers the void predeclared D103): the
        // endstone carrier lanes (the legacy BlocksGT.oreEndstone /
        // oreSmallEndstone families).
        for (var definition
                : org.gt6modern.core.worldgen.EndSmallOres.catalog().definitions()) {
            String path = definition.primaryMaterial().value().path();
            ids.add(NamespacedId.parse("gt6modern:end_stone_small_" + path + "_ore"));
        }
        java.util.Set<String> endOrePaths = new java.util.HashSet<>();
        for (var definition
                : org.gt6modern.core.worldgen.EndLargeOreVeins.catalog().definitions()) {
            definition.materials().distinctMaterials().forEach(material
                -> endOrePaths.add(material.value().path()));
        }
        for (String path : endOrePaths) {
            ids.add(NamespacedId.parse("gt6modern:end_stone_" + path + "_ore"));
        }
        org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()
            .forEach(entry -> ids.add(entry.id()));
        return Set.copyOf(ids);
    }
}
