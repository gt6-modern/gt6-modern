// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class ToolThermalCatalogTest {
    private MachineCatalogEntry entry(int legacyId) {
        return MachineCatalog.loadDefault().entries().stream()
            .filter(e -> e.legacyId() == legacyId && e.legacyClass().matches("MultiTileEntity(Smeltery|Mold|Basin|Faucet)"))
            .findFirst().orElseThrow();
    }
    @Test void allFourFamiliesExposeExactlyTheirThirtyNineSourceIdentities() {
        assertEquals(156, ToolThermalCatalog.all().size());
        // Literal source row expectations; gaps 10..17 and 45..47 are not machines.
        String[] materials = {"stone", "basalt", "granite_black", "granite_red", "nether_brick", "ceramic",
            "umber", "livingrock", "holystone", "betweenstone", "", "", "", "", "", "", "", "",
            "any/quartz", "carbon", "bronze", "invar", "steel", "titanium", "any/w", "stainless_steel",
            "dark_iron", "knightmetal", "fiery_steel", "thaumium", "void_metal", "meteoric_iron", "meteoric_steel",
            "chromium", "molybdenum", "niobium", "tantalum", "osmium_elemental", "vanadium", "iridium",
            "niobium_titanium", "hsla_steel", "octine", "tantalum_hafnium_carbide", "netherite", "", "", "",
            "bedrock_hsla_alloy", "adamantium"};
        for (int base : new int[] {1000, 1050, 1700, 1750}) {
            for (int offset = 0; offset < materials.length; offset++) {
                if (!materials[offset].isEmpty()) assertEquals(MaterialId.gt6Modern(materials[offset]),
                    ToolThermalCatalog.require(entry(base + offset)).material().materialId());
            }
        }
        for (var entry : MachineCatalog.loadDefault().entries()) {
            boolean expected = entry.legacyClass().matches("MultiTileEntity(Smeltery|Mold|Basin|Faucet)");
            assertEquals(expected, ToolThermalCatalog.supports(entry), entry.id().toString());
            if (expected) assertEquals(ToolThermalCatalog.require(entry), ToolThermalCatalog.all().get(entry.id()));
        }
    }
    @Test void acidProtectionComesFromTheExactSourceNbtFlags() {
        // Loader_MultiTileEntities: the same explicit eight acid-proof rows in each family.
        var protectedOffsets = Set.of(24, 25, 29, 30, 33, 39, 44, 49);
        for (int base : new int[] {1000, 1050, 1700, 1750}) {
            for (var entry : MachineCatalog.loadDefault().entries()) {
                if (entry.legacyId() < base || entry.legacyId() >= base + 50
                    || !entry.legacyClass().matches("MultiTileEntity(Smeltery|Mold|Basin|Faucet)")) continue;
                var profile = ToolThermalCatalog.require(entry);
                assertNotNull(profile);
                assertEquals(protectedOffsets.contains(entry.legacyId() - base), profile.acidProof(), entry.id().toString());
            }
        }
        assertEquals(32, ToolThermalCatalog.all().values().stream().filter(ToolMaterialProfile::acidProof).count());
    }
    @Test void sourceAnyMaterialsRemainTechnicalProfilesNotFirstConcreteMembers() {
        for (int base : new int[] {1000, 1050, 1700, 1750}) {
            var quartz = ToolThermalCatalog.require(entry(base + 18));
            var tungsten = ToolThermalCatalog.require(entry(base + 24));
            assertNotNull(quartz);
            assertNotNull(tungsten);
            assertEquals(MaterialId.gt6Modern("any/quartz"), quartz.material().materialId());
            assertEquals(MaterialId.gt6Modern("any/w"), tungsten.material().materialId());
        }
    }
    @Test void unsupportedMachineDoesNotReceiveAnInventedThermalProfile() {
        var other = MachineCatalog.loadDefault().entries().stream()
            .filter(e -> !e.legacyClass().matches("MultiTileEntity(Smeltery|Mold|Basin|Faucet)"))
            .findFirst().orElseThrow();
        assertFalse(ToolThermalCatalog.supports(other));
        assertThrows(IllegalArgumentException.class, () -> ToolThermalCatalog.require(other));
    }
}
