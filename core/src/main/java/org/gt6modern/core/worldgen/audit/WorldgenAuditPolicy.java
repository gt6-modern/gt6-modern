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
    public static final NamespacedId NETHER_GOLD_ORE = NamespacedId.parse(
        "minecraft:nether_gold_ore"
    );
    public static final Set<NamespacedId> VANILLA_NOISE_VEIN_RAW_BLOCKS = ids(
        "minecraft:raw_copper_block",
        "minecraft:raw_iron_block"
    );
    public static final Set<NamespacedId> GT6_REPLACEMENT_ORES = ids(
        "gt6modern:copper_ore",
        "gt6modern:deepslate_copper_ore",
        "gt6modern:iron_ore",
        "gt6modern:deepslate_iron_ore",
        "gt6modern:gold_ore",
        "gt6modern:deepslate_gold_ore",
        "gt6modern:tin_ore",
        "gt6modern:deepslate_tin_ore",
        // T127G W-A1 (D088): ore.large.lignite/coal/bauxite placement materials.
        "gt6modern:lignite_ore",
        "gt6modern:deepslate_lignite_ore",
        "gt6modern:coal_ore",
        "gt6modern:deepslate_coal_ore",
        "gt6modern:bauxite_ore",
        "gt6modern:deepslate_bauxite_ore",
        "gt6modern:ilmenite_ore",
        "gt6modern:deepslate_ilmenite_ore"
    );
    public static final Set<NamespacedId> ALL_TRACKED_ORES;

    static {
        TreeSet<NamespacedId> all = new TreeSet<>(VANILLA_OVERWORLD_METAL_ORES);
        all.addAll(VANILLA_OVERWORLD_COAL_ORES);
        all.add(NETHER_GOLD_ORE);
        all.addAll(VANILLA_NOISE_VEIN_RAW_BLOCKS);
        all.addAll(GT6_REPLACEMENT_ORES);
        ALL_TRACKED_ORES = Set.copyOf(all);
    }

    private WorldgenAuditPolicy() {
    }

    public static List<String> violations(WorldgenDistributionSnapshot snapshot) {
        TreeSet<String> violations = new TreeSet<>();
        if (!snapshot.dimensionId().equals(NamespacedId.parse("minecraft:overworld"))) {
            violations.add("audit_dimension_must_be_minecraft_overworld");
        }
        if (snapshot.blockTotal(List.of(NETHER_GOLD_ORE)) != 0) {
            violations.add("nether_gold_ore_present_in_overworld_bounds");
        }
        long vanillaTotal = snapshot.blockTotal(VANILLA_OVERWORLD_METAL_ORES);
        long vanillaNoiseVeinRawTotal = snapshot.blockTotal(
            VANILLA_NOISE_VEIN_RAW_BLOCKS
        );
        long gt6Total = snapshot.blockTotal(GT6_REPLACEMENT_ORES);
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
                if (vanillaTotal != 0) {
                    violations.add("replacement_contains_vanilla_overworld_metal_ore");
                }
                if (snapshot.blockTotal(VANILLA_OVERWORLD_COAL_ORES) != 0) {
                    violations.add("replacement_contains_vanilla_overworld_coal_ore");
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
}
