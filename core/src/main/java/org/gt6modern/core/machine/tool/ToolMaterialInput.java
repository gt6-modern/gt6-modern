// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source material-unit input, preserving ore exceptions and ordinary prefix byproducts. */
public final class ToolMaterialInput {
    private ToolMaterialInput() {}
    /** MultiItemRandomTools64–68: the five existing compounds each contain U9 of their alloy. */
    public static List<MoltenMaterialState> fromCompound(org.gt6modern.core.registry.NamespacedId itemId) {
        String material = switch (itemId.toString()) {
            case "gt6modern:standalone_multi_item_random_tools_0" -> "bronze";
            case "gt6modern:standalone_multi_item_random_tools_1" -> "brass";
            case "gt6modern:standalone_multi_item_random_tools_2" -> "bismuth_bronze";
            case "gt6modern:standalone_multi_item_random_tools_3" -> "arsenic_copper";
            case "gt6modern:standalone_multi_item_random_tools_4" -> "arsenic_bronze";
            default -> null;
        };
        return material == null ? List.of() : List.of(new MoltenMaterialState(MaterialId.gt6Modern(material),
            new MaterialAmount(72_072_000L)));
    }
    public static List<MoltenMaterialState> fromForm(MaterialId materialId, String modernFormPath) {
        var form = CompleteContentCatalog.loadDefault().form(modernFormPath)
            .orElseThrow(() -> new IllegalArgumentException("Unknown modern form: " + modernFormPath));
        var material = RuleMaterialProfiles.require(materialId);
        // Source Smeltery162–188: these branches precede ordinary quantified forms.
        // setOreStats weights (including oreRaw's 2U) are never input material amounts.
        long oreFactor = switch (form.legacyId()) {
            case "oreRaw" -> 1;
            case "blockRaw" -> 9;
            case "crateGtRaw" -> 16;
            case "crateGt64Raw" -> 64;
            default -> form.legacyTags().contains("STANDARD_ORE") ? 1
                : form.legacyTags().contains("DENSE_ORE") ? 2 : 0;
        };
        if (oreFactor > 0) {
            var crushing = material.crushing();
            long units = Math.multiplyExact(crushing.amount().units(),
                Math.multiplyExact(RuleMaterialProfiles.oreMultiplier(materialId), oreFactor));
            return units > 0 ? List.of(new MoltenMaterialState(crushing.materialId(), new MaterialAmount(units))) : List.of();
        }
        var byproducts = RuleMaterialProfiles.formByproducts(modernFormPath);
        var result = new java.util.ArrayList<MoltenMaterialState>();
        if (!form.materialAmountExpression().isBlank()) {
            var amount = RuleMaterialProfiles.formAmount(modernFormPath);
            if (amount.units() > 0) result.add(new MoltenMaterialState(materialId, amount));
        } else if (byproducts.isEmpty()) {
            throw new IllegalArgumentException("No fixed material amount or byproducts for " + modernFormPath);
        }
        // Source OM.data(prefix, material) keeps the positive container/jacket
        // components even when the primary prefix itself is not quantified.
        for (var byproduct : byproducts) {
            if (byproduct.amount().units() > 0) {
                result.add(new MoltenMaterialState(byproduct.materialId(), byproduct.amount()));
            }
        }
        return List.copyOf(result);
    }
}
