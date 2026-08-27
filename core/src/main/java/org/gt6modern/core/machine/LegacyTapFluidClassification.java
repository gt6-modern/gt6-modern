// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Locale;
import java.util.Set;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;

/**
 * Compatibility-only classification copied from the pinned {@code CS.FluidsGT.ACID}
 * literal names plus the generated material-factory evidence that {@code FL.create}
 * uses to add every ACID-property material fluid at runtime.
 */
public final class LegacyTapFluidClassification {
    private static final Set<String> ACID_NAMES = Set.of(
        "fluxgoo", "fluxgas", "acid", "acid_fluid", "creeper_acid", "schrabidic_fluid",
        "sulfuricacid", "sulfuric_acid_fluid", "nitricacid", "nitric_acid_fluid",
        "aquaregia", "hydrochloricacid", "mutagen", "liquiddna", "binnie.dna.raw",
        "binnie.bacteriavector", "binnie.bacteriapoly", "binnie.bacteria",
        "potion.diablosauce", "potion.diablosauce.strong"
    );
    // MT.java explicit ACID arguments whose helpers are not acid-named (L1036/L1082/L1142).
    private static final Set<String> EXPLICIT_ACID_MATERIAL_IDS = Set.of(
        "gt6modern:carbon_trioxide", "gt6modern:aluminium_fluoride", "gt6modern:cryolite"
    );

    private LegacyTapFluidClassification() {
    }

    public static boolean isLegacyAcidName(String legacyFluidName) {
        return legacyFluidName != null && ACID_NAMES.contains(legacyFluidName.toLowerCase(Locale.ROOT));
    }

    /**
     * Replays the legacy dynamic {@code aMaterial.contains(TD.Properties.ACID)} branch
     * from FL.create. T127A preserves the exact material factory arguments, including
     * explicit ACID arguments outside the acid-named helper factories.
     */
    public static boolean isCatalogAcid(FluidCatalogEntry fluid) {
        if (fluid == null) return false;
        if (fluid.legacyNames().stream().anyMatch(LegacyTapFluidClassification::isLegacyAcidName)
            || EXPLICIT_ACID_MATERIAL_IDS.contains(fluid.materialId())) return true;
        if (fluid.materialId().isBlank()) return false;
        try {
            return MaterialCatalog.loadDefault().get(MaterialId.parse(fluid.materialId()))
                .map(material -> material.factory().contains("acid")
                    || material.factoryArgumentExpressions().contains("ACID")
                    || material.propertyCallExpressions().stream().anyMatch(call -> call.contains("ACID")))
                .orElse(false);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
