// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;

/** Source identity projection for the four crucible tool families. */
public final class ToolThermalCatalog {
    private ToolThermalCatalog() {}
    public static boolean supports(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.TOOL_MACHINE && materialPath(offset(entry)) != null;
    }
    public static ToolMaterialProfile require(MachineCatalogEntry entry) {
        if (!supports(entry)) throw new IllegalArgumentException("Not a source thermal tool: " + entry.id());
        int offset = offset(entry);
        // NBT_ACIDPROOF is a per-machine source parameter, not a material property.
        boolean acidProof = switch (offset) {
            case 24, 25, 29, 30, 33, 39, 44, 49 -> true;
            default -> false;
        };
        return new ToolMaterialProfile(RuleMaterialProfiles.require(MaterialId.gt6Modern(materialPath(offset))), acidProof);
    }
    public static Map<NamespacedId, ToolMaterialProfile> all() { return Holder.PROFILES; }

    private static final class Holder {
        private static final Map<NamespacedId, ToolMaterialProfile> PROFILES = load();
    }
    private static Map<NamespacedId, ToolMaterialProfile> load() {
        Map<NamespacedId, ToolMaterialProfile> result = new LinkedHashMap<>();
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (supports(entry)) result.put(entry.id(), require(entry));
        }
        return Collections.unmodifiableMap(result);
    }
    private static int offset(MachineCatalogEntry entry) {
        int base = switch (entry.legacyClass()) {
            case "MultiTileEntitySmeltery" -> 1000;
            case "MultiTileEntityMold" -> 1050;
            case "MultiTileEntityFaucet" -> 1700;
            case "MultiTileEntityBasin" -> 1750;
            default -> -1;
        };
        return base < 0 ? -1 : entry.legacyId() - base;
    }
    /** Loader_MultiTileEntities.java:251–292,300–341,347–388,425–466 (pinned legacy). */
    private static String materialPath(int offset) {
        return switch (offset) {
            case 0 -> "stone";
            case 1 -> "basalt";
            case 2 -> "granite_black";
            case 3 -> "granite_red";
            case 4 -> "nether_brick";
            case 5 -> "ceramic";
            case 6 -> "umber";
            case 7 -> "livingrock";
            case 8 -> "holystone";
            case 9 -> "betweenstone";
            case 18 -> "any/quartz";
            case 19 -> "carbon";
            case 20 -> "bronze";
            case 21 -> "invar";
            case 22 -> "steel";
            case 23 -> "titanium";
            case 24 -> "any/w";
            case 25 -> "stainless_steel";
            case 26 -> "dark_iron";
            case 27 -> "knightmetal";
            case 28 -> "fiery_steel";
            case 29 -> "thaumium";
            case 30 -> "void_metal";
            case 31 -> "meteoric_iron";
            case 32 -> "meteoric_steel";
            case 33 -> "chromium";
            case 34 -> "molybdenum";
            case 35 -> "niobium";
            case 36 -> "tantalum";
            case 37 -> "osmium_elemental";
            case 38 -> "vanadium";
            case 39 -> "iridium";
            case 40 -> "niobium_titanium";
            case 41 -> "hsla_steel";
            case 42 -> "octine";
            case 43 -> "tantalum_hafnium_carbide";
            case 44 -> "netherite";
            case 48 -> "bedrock_hsla_alloy";
            case 49 -> "adamantium";
            default -> null;
        };
    }
}
