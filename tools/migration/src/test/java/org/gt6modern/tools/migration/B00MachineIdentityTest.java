// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B00MachineIdentityTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void axleAndCustomGearboxIdentitiesAreCorrectAndStable() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        JsonObject catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/machine-catalog.json"
        )).getAsJsonObject();

        Map<Integer, String> classById = new HashMap<>();
        Map<Integer, String> familyById = new HashMap<>();
        Map<Integer, String> modernIdById = new HashMap<>();
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            int legacyId = machine.get("legacyId").getAsInt();
            classById.putIfAbsent(legacyId, machine.get("legacyClass").getAsString());
            familyById.putIfAbsent(legacyId, machine.get("family").getAsString());
            modernIdById.putIfAbsent(legacyId, machine.get("modernBlockId").getAsString());
        });

        int totalDefinitions = catalog.getAsJsonArray("machineDefinitions").size();
        assertEquals(1459, totalDefinitions, "total machineDefinitions count");

        int axleCount = 0;
        int metalAxleCount = 0;
        int woodAxleCount = 0;
        for (int base = 24770; base <= 24890; base += 10) {
            for (int size = 0; size <= 3; size++) {
                int id = base + size;
                assertTrue(classById.containsKey(id), "missing Axle id " + id);
                assertEquals("MultiTileEntityAxle", classById.get(id),
                    "true class of Axle id " + id);
                String modernId = modernIdById.get(id);
                assertNotNull(modernId, "missing modern block id for Axle id " + id);
                if (base == 24800) {
                    assertEquals("transport", familyById.get(id),
                        "shipped family of wood Axle id " + id);
                    assertEquals("gt6modern:machine/transport/" + id, modernId,
                        "modern block id of wood Axle id " + id);
                    woodAxleCount++;
                } else {
                    assertEquals("gear_box", familyById.get(id),
                        "shipped family of metal Axle id " + id);
                    assertEquals("gt6modern:machine/gear_box/" + id, modernId,
                        "modern block id of metal Axle id " + id);
                    metalAxleCount++;
                }
                axleCount++;
            }
        }
        assertEquals(52, axleCount, "52 total Axle ids");
        assertEquals(48, metalAxleCount, "48 metal Axle ids");
        assertEquals(4, woodAxleCount, "4 wood Axle ids");

        int gearBoxCount = 0;
        for (int base = 24770; base <= 24890; base += 10) {
            int gearBoxId = base + 9;
            assertTrue(classById.containsKey(gearBoxId), "missing Custom Gearbox id " + gearBoxId);
            assertEquals("MultiTileEntityGearBox", classById.get(gearBoxId),
                "legacy class of Custom Gearbox id " + gearBoxId);
            assertEquals("gear_box", familyById.get(gearBoxId),
                "family of Custom Gearbox id " + gearBoxId);
            assertEquals("gt6modern:machine/gear_box/" + gearBoxId,
                modernIdById.get(gearBoxId),
                "modern block id of Custom Gearbox id " + gearBoxId);
            gearBoxCount++;
        }
        assertEquals(13, gearBoxCount, "13 Custom Gearbox ids");
    }

    @Test
    void twoWoodAndMechanicalSafeExpansionsKeepEveryOtherShippedCatalogRowByteIdentical()
            throws IOException, NoSuchAlgorithmException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        String tsv = generated.files().get(
            "core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        Set<String> expandedStorageIds = new HashSet<>(Set.of("gt6modern:machine/storage_item/7000226",
            "gt6modern:machine/storage_item/7001", "gt6modern:machine/storage_item/7002",
            "gt6modern:machine/storage_item/7003", "gt6modern:machine/storage_item/7004",
            "gt6modern:machine/storage_item/7005",
            "gt6modern:machine/storage_item/8700229", "gt6modern:machine/storage_item/8701",
            "gt6modern:machine/storage_item/8702", "gt6modern:machine/storage_item/8703",
            "gt6modern:machine/storage_item/8704", "gt6modern:machine/storage_item/8705"));
        expandedStorageIds.add("gt6modern:machine/storage_item/2000179");
        for (int id = 2001; id <= 2059; id++) expandedStorageIds.add("gt6modern:machine/storage_item/" + id);
        assertEquals(72, expandedStorageIds.size());
        StringBuilder unchanged = new StringBuilder("schemaVersion\t1\n");
        int rowCount = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))),
                StandardCharsets.UTF_8);
            if (expandedStorageIds.contains(id)) continue;
            unchanged.append(line).append('\n');
            rowCount++;
        }
        assertEquals(1_387, rowCount);
        // Original Mechanical Safe baseline: a3e9670e3b6ae98c6e9e91c9db92ac721b39fa79ce13c730f21334a9886ab5e3.
        // Re-pinned after the source-verified #404 corrections: 395 materialId,
        // 159 input, 114 output and 38 capacity values; every other field/order is unchanged.
        // Retains all 1,387 complete rows and the same 72 precise storage exclusions.
        assertEquals("02252316f4f4eed63ee01972b964f0913e0523fa9dfbd16f42792c5784bfd1c7",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchanged.toString().getBytes(StandardCharsets.UTF_8))));
    }
}
