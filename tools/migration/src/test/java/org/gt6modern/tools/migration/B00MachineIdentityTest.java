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
    // Snapshot hashes below retain each B04 projection's full rows, fields, order and exclusions.
    // Re-pinned from frozen 4b025a9 using only independently reviewed B00 dbc8ed88 deltas:
    // 395 materialId, 159 input, 114 output and 38 capacity repairs. Historical comments
    // identify the original projection sources; no expected hash comes from this generator.

    // Historical projections below were independently reproduced from committed
    // 62faccb8 TSV, then narrowed by published Hopper representatives 8000190/8200191.
    // The final 1962-row Hopper-only oracle below pins officially generated parent 860ce54c.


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
        assertEquals(2082, totalDefinitions, "total machineDefinitions count");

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
        var nativeWoodIds = new java.util.HashSet<String>();
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) {
            nativeWoodIds.add(wood.bookshelfId().toString()); nativeWoodIds.add(wood.bottleCrateId().toString());
        }
        allExpanded.addAll(nativeWoodIds);
        Set<String> reinforcedWoodIds = reinforcedWoodIds();
        allExpanded.addAll(reinforcedWoodIds);
        allExpanded.addAll(drawerMassIds());
        allExpanded.addAll(hopperIds());
        StringBuilder unchanged = new StringBuilder("schemaVersion\t1\n");
        StringBuilder unchangedByMaterialStorage = new StringBuilder("schemaVersion\t1\n");
        StringBuilder unchangedByChestLocker = new StringBuilder("schemaVersion\t1\n");
        int chestLockerUnchangedCount = 0;
        int rowCount = 0;
        int materialUnchangedCount = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))),
                StandardCharsets.UTF_8);
            if (!chestLockerIds.contains(id) && !nativeWoodIds.contains(id) && !reinforcedWoodIds.contains(id) && !drawerMassIds().contains(id) && !hopperIds().contains(id)) {
                unchangedByChestLocker.append(line).append('\n');
                chestLockerUnchangedCount++;
            }
            if (!materialStorageIds.contains(id) && !chestLockerIds.contains(id) && !nativeWoodIds.contains(id) && !reinforcedWoodIds.contains(id) && !drawerMassIds().contains(id) && !hopperIds().contains(id)) {
                unchangedByMaterialStorage.append(line).append('\n');
                materialUnchangedCount++;
            }
            if (allExpanded.contains(id)) continue;
            unchanged.append(line).append('\n');
            rowCount++;
        }
        assertEquals(1_376, rowCount);
        // Independently reproduced the preceding 1378-row oracle from committed
        // 62faccb8, then excluded only old Hopper representatives 8000190/8200191.
        // No expected hash is calculated from this stage's generator.
        assertEquals("b854b1989ce4a6044d181bfc790bcd4c1402178c8609b2591efbccc6681afa56",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchanged.toString().getBytes(StandardCharsets.UTF_8))));
        // Retain the preceding 1510-row material-storage boundary minus the same two Hoppers.
        assertEquals(1_508, materialUnchangedCount);
        assertEquals("bf34daa38590bdd342a2aae32e42b182ea9da4403b6a2582aa0fe79bed9c58f7",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchangedByMaterialStorage.toString().getBytes(StandardCharsets.UTF_8))));
        // Retain the preceding Chest/Locker projection minus the same two representatives.
        assertEquals(1_628, chestLockerUnchangedCount);
        assertEquals("0105c1d8166b722ed2a67b39780f2b4236bddbe54a7f4b16e2d6f581750b938b",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchangedByChestLocker.toString().getBytes(StandardCharsets.UTF_8))));
    }
    @Test
    void nativeWoodExpansionKeepsAll1748OtherUnexpandedParentRowsByteIdentical() throws Exception {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        String tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        Set<String> selected = new java.util.HashSet<>();
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) {
            selected.add(wood.bookshelfId().toString()); selected.add(wood.bottleCrateId().toString());
        }
        StringBuilder other = new StringBuilder("schemaVersion\t1\n"); int count = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))), StandardCharsets.UTF_8);
            if (selected.contains(id) || reinforcedWoodIds().contains(id) || drawerMassIds().contains(id) || hopperIds().contains(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1750-row native-wood projection minus the two Hopper representatives.
        // Includes foreign7800228.
        assertEquals(1_748, count);
        assertEquals("71ea7c282630beae5cb604ef503d0d9d206eb634a6e19295bdb32a7cff57508e", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }

    private static Set<String> reinforcedWoodIds() {
        Set<String> ids = new java.util.HashSet<>();
        ids.add("gt6modern:machine/storage_item/500178");
        for (int id = 501; id <= 559; id++) ids.add("gt6modern:machine/storage_item/" + id);
        return ids;
    }

    @Test void reinforcedWoodExpansionKeepsAll1782OtherUnexpandedParentRowsByteIdentical() throws Exception {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        String tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        StringBuilder other = new StringBuilder("schemaVersion\t1\n"); int count = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))), StandardCharsets.UTF_8);
            if (reinforcedWoodIds().contains(id) || drawerMassIds().contains(id) || hopperIds().contains(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1784-row reinforced-wood projection reproduced from committed
        // 62faccb8, narrowed only by the two Hopper representatives.
        assertEquals(1_782, count);
        assertEquals("5fd7a1cc280d6d0e4ed2021d3e64fafc4f9febb85aa727dbff23aebf6cf0aa3d", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }

    private static Set<String> hopperIds() {
        Set<String> ids = new java.util.HashSet<>();
        ids.add("gt6modern:machine/storage_item/8000190");
        ids.add("gt6modern:machine/storage_item/8200191");
        for (int offset = 1; offset < 60; offset++) {
            ids.add("gt6modern:machine/storage_item/" + (8000 + offset));
            ids.add("gt6modern:machine/storage_item/" + (8200 + offset));
        }
        return ids;
    }

    private static Set<String> drawerMassIds() {
        Set<String> ids = new java.util.HashSet<>();
        ids.add("gt6modern:machine/storage_item/4000185");
        ids.add("gt6modern:machine/storage_item/6000186");
        for (int offset = 1; offset < 60; offset++) {
            ids.add("gt6modern:machine/storage_item/" + (4000 + offset));
            ids.add("gt6modern:machine/storage_item/" + (6000 + offset));
        }
        return ids;
    }

    @Test void drawerMassExpansionKeepsAll1842OtherParentRowsByteIdentical() throws Exception {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        String tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        StringBuilder other = new StringBuilder("schemaVersion\t1\n"); int count = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))), StandardCharsets.UTF_8);
            if (drawerMassIds().contains(id) || hopperIds().contains(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1844-row Drawer/Mass projection independently reproduced from
        // 62faccb8, narrowed only by the two Hoppers. All 60 reinforced Chests remain pinned.
        assertEquals(1_842, count);
        assertEquals("56f825d4d52425d08653d008d1f94d218e7d2bbb5b9db848709ef83a2d3ba1d5", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }

    @Test void hopperExpansionKeepsAll1962NonHopperParentRowsByteIdentical() throws Exception {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        String tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        StringBuilder other = new StringBuilder("schemaVersion\t1\n"); int count = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))), StandardCharsets.UTF_8);
            if (hopperIds().contains(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Independent official 1964-row parent 860ce54cd82495bae903a9dd6c651d272a21f24b,
        // excluding only its two old Hopper representatives, before this generator ran.
        assertEquals(1_962, count);
        assertEquals("1756036e23f4769eeb40fe65ef42211311f29f41be94919ab25f06dd628ad6cc", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }
}
