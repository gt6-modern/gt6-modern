// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** L102/L134 aMachine wrench and material-quality harvest contract, using existing tool state. */
final class MechanicalSafeHarvest {
    private MechanicalSafeHarvest() { }
    record Tool(String action, long wear, int quality) { }

    static Tool tool(ItemStack stack, float hardness) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("gt6modern")) return null;
        int damagePerHardness;
        int qualityBonus;
        String action;
        switch (id.getPath()) {
            case "standalone_tool_wrench", "standalone_tool_wrench_lv" -> {
                damagePerHardness = 50; qualityBonus = 0; action = "wrench";
            }
            case "standalone_tool_monkey_wrench", "standalone_tool_monkey_wrench_lv" -> {
                damagePerHardness = 50; qualityBonus = 0; action = "monkeywrench";
            }
            case "standalone_tool_wrench_mv" -> { damagePerHardness = 200; qualityBonus = 1; action = "wrench"; }
            case "standalone_tool_monkey_wrench_mv" -> { damagePerHardness = 200; qualityBonus = 1; action = "monkeywrench"; }
            case "standalone_tool_wrench_hv" -> { damagePerHardness = 800; qualityBonus = 1; action = "wrench"; }
            case "standalone_tool_monkey_wrench_hv" -> { damagePerHardness = 800; qualityBonus = 1; action = "monkeywrench"; }
            default -> { return null; }
        }
        var current = ToolItemStateAdapter.read(stack);
        if (current.isEmpty() || !ToolItemStateAdapter.supportsAction(stack, action)) return null;
        var state = current.orElseThrow();
        boolean electric = id.getPath().endsWith("_lv") || id.getPath().endsWith("_mv") || id.getPath().endsWith("_hv");
        long wear = (long) Math.ceil(damagePerHardness * (double) hardness);
        if (state.electric() != electric || wear <= 0 || state.use(wear, true).isEmpty()) return null;
        try {
            return new Tool(action, wear, RuleMaterialProfiles.require(state.primaryMaterialId()).toolQuality() + qualityBonus);
        } catch (IllegalArgumentException unknownMaterial) {
            return null;
        }
    }

    static boolean canHarvest(MachineCatalogEntry entry, ItemStack stack, float hardness) {
        Tool tool = tool(stack, hardness);
        return tool != null && tool.quality() >= Math.clamp(
            RuleMaterialProfiles.require(MaterialId.parse(entry.materialId())).toolQuality(), 0, 15);
    }

    static void pay(ItemStack stack, Tool tool, RandomSource random) {
        if (tool == null) return;
        ToolItemStateAdapter.prepareUse(stack, tool.action(), Math.multiplyExact(tool.wear(), 100L), random)
            .ifPresent(paid -> ToolItemStateAdapter.write(stack, paid));
    }
}
