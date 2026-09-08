// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Set;
import java.util.Collections;
import java.util.TreeSet;
import java.util.Objects;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

public record RuleMaterialProfile(MaterialId materialId, int toolQuality,
    long meltingPointKelvin, long boilingPointKelvin, double gramsPerCubicCentimeter,
    Set<String> properties, RuleMaterialTarget forging, RuleMaterialTarget pulverizing,
    RuleMaterialTarget smelting, RuleMaterialTarget solidifying, RuleMaterialTarget crushing) {
    public RuleMaterialProfile {
        Objects.requireNonNull(materialId, "materialId");
        properties = Collections.unmodifiableSet(new TreeSet<>(properties));
        Objects.requireNonNull(forging, "forging");
        Objects.requireNonNull(pulverizing, "pulverizing");
        Objects.requireNonNull(smelting, "smelting");
        Objects.requireNonNull(solidifying, "solidifying");
        Objects.requireNonNull(crushing, "crushing");
    }

    public RuleMaterialProfile(MaterialId materialId, int toolQuality,
        long meltingPointKelvin, long boilingPointKelvin, double gramsPerCubicCentimeter,
        Set<String> properties, RuleMaterialTarget forging, RuleMaterialTarget pulverizing,
        RuleMaterialTarget smelting, RuleMaterialTarget solidifying) {
        this(materialId, toolQuality, meltingPointKelvin, boilingPointKelvin,
            gramsPerCubicCentimeter, properties, forging, pulverizing, smelting,
            solidifying, new RuleMaterialTarget(materialId, MaterialAmount.ONE_WHOLE));
    }

    public boolean hasProperty(String legacyProperty) { return properties.contains(legacyProperty); }
    public double weight(MaterialAmount amount) {
        return (gramsPerCubicCentimeter * 111.111111 * amount.units())
            / MaterialAmount.UNITS_PER_WHOLE;
    }
}
