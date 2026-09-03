// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

/** Immutable reviewed inputs required to expand one material's ore-processing rules. */
public record OreProcessingProfile(
    MaterialId materialId,
    MaterialId crushingTargetMaterial,
    MaterialAmount crushingTargetAmount,
    MaterialId pulverTargetMaterial,
    MaterialAmount pulverTargetAmount,
    long oreMultiplier,
    long oreProcessingMultiplier,
    int toolQuality,
    List<MaterialId> byproducts,
    Set<OreProcessingWash> specialWashes,
    String sourceEntryKey,
    Map<String, String> legacyProvenance
) {
    private static final List<String> REQUIRED_PROVENANCE_KEYS = List.of(
        "reviewBasis", "legacyFile", "legacyLines", "registrationSite"
    );

    public OreProcessingProfile {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(crushingTargetMaterial, "crushingTargetMaterial");
        Objects.requireNonNull(crushingTargetAmount, "crushingTargetAmount");
        Objects.requireNonNull(pulverTargetMaterial, "pulverTargetMaterial");
        Objects.requireNonNull(pulverTargetAmount, "pulverTargetAmount");
        if (crushingTargetAmount.equals(MaterialAmount.ZERO)) {
            throw new IllegalArgumentException("Crushing target amount must be positive");
        }
        if (pulverTargetAmount.equals(MaterialAmount.ZERO)) {
            throw new IllegalArgumentException("Pulver target amount must be positive");
        }
        if (oreMultiplier <= 0 || oreProcessingMultiplier <= 0) {
            throw new IllegalArgumentException("Ore multipliers must be positive");
        }
        if (toolQuality < 0) {
            throw new IllegalArgumentException("Tool quality must not be negative");
        }

        byproducts = List.copyOf(Objects.requireNonNull(byproducts, "byproducts"));
        Set<MaterialId> uniqueByproducts = new HashSet<>();
        for (MaterialId byproduct : byproducts) {
            Objects.requireNonNull(byproduct, "byproduct");
            if (byproduct.equals(materialId)) {
                throw new IllegalArgumentException("Material cannot be its own byproduct");
            }
            if (!uniqueByproducts.add(byproduct)) {
                throw new IllegalArgumentException("Duplicate byproduct: " + byproduct);
            }
        }

        EnumSet<OreProcessingWash> copiedWashes = EnumSet.noneOf(OreProcessingWash.class);
        copiedWashes.addAll(Objects.requireNonNull(specialWashes, "specialWashes"));
        specialWashes = Collections.unmodifiableSet(copiedWashes);

        sourceEntryKey = requireNonBlank(sourceEntryKey, "sourceEntryKey");
        legacyProvenance = Map.copyOf(Objects.requireNonNull(
            legacyProvenance, "legacyProvenance"
        ));
        for (String key : REQUIRED_PROVENANCE_KEYS) {
            requireNonBlank(legacyProvenance.get(key), "legacyProvenance." + key);
        }
    }

    private static String requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}
