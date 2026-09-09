// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Read-only projection of E04-owned tool state; never creates gameplay state. */
public final class StandaloneToolPresentation {
    public record View(String tool, MaterialId primary, MaterialId secondary, boolean emptyPower,
            int durabilityBar, int energyBar) {
        public MaterialId material(StandaloneToolVisuals.Channel channel) {
            return channel == StandaloneToolVisuals.Channel.SECONDARY ? secondary : primary;
        }
    }

    private StandaloneToolPresentation() {
    }

    public static List<String> modes(String tool) {
        if (tool.startsWith("pocket_")) return List.of("pocket_multitool", "pocket_knife", "pocket_saw",
            "pocket_file", "pocket_screwdriver", "pocket_wirecutter", "pocket_scissors", "pocket_chisel");
        if (tool.startsWith("jackhammer_")) return List.of("jackhammer_hv_normal", "jackhammer_hv_no_ores");
        if ((tool.startsWith("wrench_") || tool.startsWith("monkey_wrench_")) && tool.endsWith("v")) {
            String tier = tool.substring(tool.lastIndexOf('_') + 1);
            return List.of("wrench_" + tier, "monkey_wrench_" + tier);
        }
        return List.of(tool);
    }

    public static View read(ItemStack stack, String itemTool) {
        var state = ToolItemStateAdapter.read(stack);
        String tool = state.filter(value -> !value.mode().equals("default") && modes(itemTool).contains(value.mode()))
            .map(value -> value.mode()).orElse(itemTool);
        var definition = StandaloneToolVisuals.require(tool);
        if (state.isEmpty()) return new View(tool,
            definition.defaultMaterial(StandaloneToolVisuals.Channel.PRIMARY),
            definition.defaultMaterial(StandaloneToolVisuals.Channel.SECONDARY), false, -1, -1);
        var value = state.orElseThrow();
        int durability = value.maximumDurability() <= 0 ? -1
            : value.damage() <= 0 ? 8 : value.broken() ? 0
            : (int) Math.max(0, Math.min(7, (value.maximumDurability() - value.damage()) * 8.0 / value.maximumDurability()));
        int energy = !value.electric() ? -1 : value.storedEnergy() <= 0 ? 0
            : value.storedEnergy() >= value.energyCapacity() ? 8
            : 7 - (int) Math.max(0, Math.min(6, (value.energyCapacity() - value.storedEnergy()) * 7.0 / value.energyCapacity()));
        return new View(tool, value.primaryMaterialId(), value.secondaryMaterialId(),
            value.electric() && value.storedEnergy() <= 0, durability, energy);
    }

    public static int tint(ItemStack stack, int tint, String itemTool) {
        if (tint != 0 && tint != 2) return -1;
        var view = read(stack, itemTool);
        var layer = StandaloneToolVisuals.require(view.tool()).layers().get(tint / 2);
        return layer.channel() == StandaloneToolVisuals.Channel.NONE ? -1
            : CompleteMaterialAppearance.display(view.material(layer.channel())).argb();
    }
}
