// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LegacyMachineCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void completeCatalogIsDeterministicWithExactVariantCount() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyMachineCatalogGenerator.generate(root);
        var second = LegacyMachineCatalogGenerator.generate(root);
        assertEquals(first.files(), second.files());

        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/machine-catalog-summary.json"
        )).getAsJsonObject();
        assertEquals(1_390, summary.get("machineDefinitionCount").getAsInt());
        JsonObject families = summary.getAsJsonObject("families");
        assertTrue(families.get("basic_processing").getAsInt() >= 246,
            "basic_processing should cover at least the 246 Basic Machines");
        assertTrue(families.get("multiblock_part").getAsInt() >= 40,
            "multiblock part/wall variants present");
        assertTrue(families.get("multiblock_processor").getAsInt() >= 30,
            "multiblock processor controllers present");
        assertTrue(families.get("multiblock_storage").getAsInt() >= 20,
            "multiblock tank controllers present");
        assertTrue(families.get("flux_compat").getAsInt() >= 1,
            "Flux-only variants are separated into their own family");
        assertTrue(summary.getAsJsonObject("resolutions").has("PHASE_13_COMPAT"));
        assertTrue(summary.getAsJsonObject("resolutions").has("MIGRATED"));

        JsonObject catalog = JsonParser.parseString(first.files().get(
            "migration/generated/machine-catalog.json"
        )).getAsJsonObject();
        var definitions = catalog.getAsJsonArray("machineDefinitions");
        Set<String> blockIds = new HashSet<>();
        Set<String> legacyClasses = new HashSet<>();
        definitions.forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            assertTrue(blockIds.add(machine.get("modernBlockId").getAsString()),
                () -> "Duplicate modern block id " + machine.get("modernBlockId").getAsString());
            assertFalse(machine.get("family").getAsString().isBlank());
            legacyClasses.add(machine.get("legacyClass").getAsString());
        });
        assertTrue(legacyClasses.contains("MultiTileEntityBasicMachine"));
        assertTrue(legacyClasses.contains("MultiTileEntityBatteryBox"));
        assertTrue(legacyClasses.contains("MultiTileEntityReactorCore2x2"));
        assertTrue(legacyClasses.contains("MultiTileEntityLargeBoiler"));

        assertTrue(first.files().get(
            "core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv"
        ).startsWith("schemaVersion\t1\n"));
    }

    @Test
    void allMachineClassesResolveToARealFamily() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        JsonObject catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/machine-catalog.json"
        )).getAsJsonObject();
        Set<String> allowed = Set.of(
            "basic_processing", "boiler_tank", "steam_engine", "burning_box_generator",
            "energy_converter", "battery_box", "crystal_charger", "laser_chain",
            "gear_box", "multiblock_energy", "multiblock_processor", "multiblock_storage",
            "multiblock_part", "nuclear_reactor", "sensor", "portal", "computer",
            "autotool", "tool_machine", "fluid_pump", "storage_item", "fluid_tank",
            "placeable", "flux_compat", "buildcraft_compat", "transport"
        );
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            assertTrue(allowed.contains(machine.get("family").getAsString()),
                () -> "Unexpected family " + machine.get("family").getAsString()
                    + " for " + machine.get("legacyClass").getAsString());
        });
    }

    @Test
    void unrolledLoopRowsCoverEveryBatteryBoxAndChargerTier() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        JsonObject catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/machine-catalog.json"
        )).getAsJsonObject();
        java.util.Map<Integer, String> expected = new java.util.TreeMap<>();
        for (int i = 0; i < 10; i++) {
            expected.put(10080 + i, "MultiTileEntityBatteryBox");
            expected.put(10090 + i, "MultiTileEntityBatteryBoxLarge");
            expected.put(10130 + i, "MultiTileEntityCrystalCharger");
            expected.put(10140 + i, "MultiTileEntityCrystalChargerLarge");
        }
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            expected.remove(machine.get("legacyId").getAsInt());
        });
        assertTrue(expected.isEmpty(),
            () -> "missing unrolled battery box / charger identities: " + expected);
    }
}