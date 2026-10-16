// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.junit.jupiter.api.Test;

class MechanicalSafeHarvestTest {
    private ItemStack tool(String role, String material, long energy) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + role)));
        boolean electric = role.endsWith("_lv") || role.endsWith("_mv") || role.endsWith("_hv");
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            100_000, 0, energy, electric ? 100_000 : 0, electric ? 128 : 0, "default")); return stack;
    }
    @Test void sourceNormalAndElectricWrenchAndMonkeyRolesHaveExactHardnessFeesAndQualityBonuses() {
        int steelQuality = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(MaterialId.gt6Modern("steel")).toolQuality();
        for (String root : new String[] {"wrench", "monkey_wrench"}) {
            for (String tier : new String[] {"", "_lv", "_mv", "_hv"}) {
                var stack = tool(root + tier, "steel", tier.isEmpty() ? 0 : 50_000);
                var spec = MechanicalSafeHarvest.tool(stack, 8);
                assertNotNull(spec); assertEquals(tier.equals("_hv") ? 6400 : tier.equals("_mv") ? 1600 : 400, spec.wear());
                assertEquals(steelQuality + (tier.equals("_mv") || tier.equals("_hv") ? 1 : 0), spec.quality());
                assertEquals(root.equals("wrench") ? "wrench" : "monkeywrench", spec.action());
                MechanicalSafeHarvest.pay(stack, spec, RandomSource.create(19));
                var paid = ToolItemStateAdapter.read(stack).orElseThrow();
                if (tier.isEmpty()) assertEquals(400, paid.damage()); else assertEquals(50_000 - spec.wear(), paid.storedEnergy());
            }
        }
    }
    @Test void wrongRoleUnderQualityBrokenAndUnderchargedToolsCannotHarvest() {
        var steel = MachineCatalog.loadDefault().entries().stream().filter(CatalogMechanicalSafeRuntime::handles)
            .filter(e -> e.materialId().equals("gt6modern:steel")).findFirst().orElseThrow();
        assertNull(MechanicalSafeHarvest.tool(new ItemStack(Items.NETHERITE_PICKAXE), 8));
        assertNull(MechanicalSafeHarvest.tool(tool("screwdriver", "steel", 0), 8));
        assertFalse(MechanicalSafeHarvest.canHarvest(steel, tool("wrench", "lead", 0), Float.parseFloat(steel.hardness())));
        assertNull(MechanicalSafeHarvest.tool(tool("wrench_lv", "steel", 399), 8));
        var broken = tool("wrench", "steel", 0); var state = ToolItemStateAdapter.read(broken).orElseThrow();
        ToolItemStateAdapter.write(broken, new ToolItemState(1, state.primaryMaterialId(), state.secondaryMaterialId(), 100, 100, 0, 0, 0, "default"));
        assertNull(MechanicalSafeHarvest.tool(broken, 8));
    }
    @Test void historicalLeadRetainsSourceMaterialQualityAndFractionalWearRoundsUp() {
        var lead = MachineCatalog.loadDefault().entries().stream().filter(e -> e.id().toString().equals(B04MechanicalSafeGameTests.LEAD)).findFirst().orElseThrow();
        assertEquals("gt6modern:lead", lead.materialId());
        assertTrue(MechanicalSafeHarvest.canHarvest(lead, tool("wrench", "steel", 0), 8));
        assertEquals(401, MechanicalSafeHarvest.tool(tool("wrench", "steel", 0), 8.01F).wear());
    }
}
