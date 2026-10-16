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
        assertEquals(1754, totalDefinitions, "total machineDefinitions count");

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
    void storageExpansionsKeepEveryOtherShippedCatalogRowByteIdentical()
            throws IOException, NoSuchAlgorithmException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        String tsv = generated.files().get(
            "core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        Set<String> expandedStorageIds = Set.of("gt6modern:machine/storage_item/7000226",
            "gt6modern:machine/storage_item/7001", "gt6modern:machine/storage_item/7002",
            "gt6modern:machine/storage_item/7003", "gt6modern:machine/storage_item/7004",
            "gt6modern:machine/storage_item/7005",
            "gt6modern:machine/storage_item/8700229", "gt6modern:machine/storage_item/8701",
            "gt6modern:machine/storage_item/8702", "gt6modern:machine/storage_item/8703",
            "gt6modern:machine/storage_item/8704", "gt6modern:machine/storage_item/8705");
        var allExpanded = new java.util.HashSet<>(expandedStorageIds);
        allExpanded.add("gt6modern:machine/storage_item/2000179");
        allExpanded.add("gt6modern:machine/storage_item/3000180");
        for (int offset = 1; offset < 60; offset++) {
            allExpanded.add("gt6modern:machine/storage_item/" + (2000 + offset));
            allExpanded.add("gt6modern:machine/storage_item/" + (3000 + offset));
        }
        var materialStorageIds = new java.util.HashSet<String>();
        materialStorageIds.add("gt6modern:machine/storage_item/7100188");
        materialStorageIds.add("gt6modern:machine/storage_item/8600189");
        for (int offset = 1; offset < 60; offset++) {
            materialStorageIds.add("gt6modern:machine/storage_item/" + (7100 + offset));
            materialStorageIds.add("gt6modern:machine/storage_item/" + (8600 + offset));
        }
        allExpanded.addAll(materialStorageIds);
        var chestLockerIds = new java.util.HashSet<String>();
        chestLockerIds.add("gt6modern:machine/storage_item/0177");
        chestLockerIds.add("gt6modern:machine/storage_item/7300183");
        for (int offset = 1; offset < 60; offset++) {
            chestLockerIds.add("gt6modern:machine/storage_item/" + offset);
            chestLockerIds.add("gt6modern:machine/storage_item/" + (7300 + offset));
        }
        allExpanded.addAll(chestLockerIds);
        StringBuilder unchanged = new StringBuilder("schemaVersion\t1\n");
        StringBuilder unchangedByMaterialStorage = new StringBuilder("schemaVersion\t1\n");
        StringBuilder unchangedByChestLocker = new StringBuilder("schemaVersion\t1\n");
        int chestLockerUnchangedCount = 0;
        int rowCount = 0;
        int materialUnchangedCount = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))),
                StandardCharsets.UTF_8);
            if (!chestLockerIds.contains(id)) {
                unchangedByChestLocker.append(line).append('\n');
                chestLockerUnchangedCount++;
            }
            if (!materialStorageIds.contains(id) && !chestLockerIds.contains(id)) {
                unchangedByMaterialStorage.append(line).append('\n');
                materialUnchangedCount++;
            }
            if (allExpanded.contains(id)) continue;
            unchanged.append(line).append('\n');
            rowCount++;
        }
        assertEquals(1_382, rowCount);
        // Frozen 58cfda486 baseline, re-pinned only for source-verified #404 parameters.
        // Exact family exclusions, full rows and ordering remain unchanged.
        // Historical wood/Safe/material-storage gates now also exclude the two old
        // Chest/Locker shells whose material and strength are resolved in this stage.
        assertEquals("b78aab7dcfc0a875746618e67c8c4b00f476c927b77a6a1b731802893a2cb52f",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchanged.toString().getBytes(StandardCharsets.UTF_8))));
        // Existing material-storage boundary still pins every other Safe/wood row,
        // aside from this stage's two resolved Chest/Locker representatives.
        assertEquals(1_514, materialUnchangedCount);
        assertEquals("01dbe4265d9aa9dac515c9bfbd9592b25c1cd34e4cbee906db5789f18fbe23d3",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchangedByMaterialStorage.toString().getBytes(StandardCharsets.UTF_8))));
        // This stage's stronger independent gate excludes ONLY the two old shells
        // from 58cfda486: all other 1,634 rows remain byte-identical and ordered.
        assertEquals(1_634, chestLockerUnchangedCount);
        assertEquals("d828844b80c667ddd12e5cde72174d0e9a0a9b109e1d1e5964269a8cecd26bcb",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchangedByChestLocker.toString().getBytes(StandardCharsets.UTF_8))));
    }
}
