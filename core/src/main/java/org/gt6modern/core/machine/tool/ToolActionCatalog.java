// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.Map;

/** Actual Behavior_Tool registrations, distinct from crafting/ore-dictionary tool membership. */
public final class ToolActionCatalog {
    private ToolActionCatalog() { }
    public static Map<String, Long> actions(String toolVisualId) {
        // Loader_Tools' concrete classes and their onStatsAddedToTool inheritance.
        // An override without super (notably Chainsaw and Club) replaces base roles.
        return switch (toolVisualId) {
            case "shovel", "spade" -> Map.of("shovel", 100L);
            case "axe", "double_axe" -> Map.of("axe", 100L);
            case "hoe" -> Map.of("hoe", 100L);
            case "saw", "pocket_saw", "buzzsaw_lv" -> Map.of("saw", 100L);
            case "chainsaw_lv", "chainsaw_mv", "chainsaw_hv" -> Map.of("saw", 200L);
            case "hardhammer" -> Map.of("hammer", 100L, "prospector", 10L);
            case "softhammer" -> Map.of("softhammer", 100L);
            case "wrench", "wrench_lv", "wrench_mv", "wrench_hv" -> Map.of("wrench", 100L);
            case "crowbar" -> Map.of("crowbar", 100L);
            case "screwdriver", "pocket_screwdriver", "screwdriver_lv" -> Map.of("screwdriver", 100L);
            case "wirecutter", "pocket_wirecutter" -> Map.of("cutter", 100L);
            case "scoop" -> Map.of("scoop", 100L);
            case "universalspade" -> Map.of("crowbar", 200L, "shovel", 100L);
            case "knife", "pocket_knife", "scissors", "pocket_scissors" -> Map.of("knife", 100L);
            case "sense" -> Map.of("sense", 100L);
            case "plow" -> Map.of("shovel", 10L);
            case "plunger" -> Map.of("plunger", 100L);
            case "chisel", "pocket_chisel" -> Map.of("chisel", 25L);
            case "monkey_wrench", "monkey_wrench_lv", "monkey_wrench_mv", "monkey_wrench_hv" ->
                Map.of("monkeywrench", 100L);
            case "magnifying_glass" -> Map.of("magnifyingglass", 100L);
            case "pincers" -> Map.of("pincers", 100L);
            case "hand_drill", "drill_lv" -> Map.of("drill", 100L);
            case "builderwand" -> Map.of("builderwand", 100L);
            case "mixer_lv" -> Map.of("mixer", 100L);
            // This catalog is deliberately Behavior_Tool only. FlintAndTinder and
            // guns have distinct callbacks; crafting tags are not right-click roles.
            default -> Map.of();
        };
    }
}
