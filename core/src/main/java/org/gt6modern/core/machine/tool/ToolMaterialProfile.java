// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import org.gt6modern.core.recipe.rule.RuleMaterialProfile;

/** Vessel-specific projection of the shared, evaluated material profile. */
public record ToolMaterialProfile(RuleMaterialProfile material, boolean acidProof) {
    public long maximumTemperatureKelvin() { return (long) (material.meltingPointKelvin() * 1.25); }
}
