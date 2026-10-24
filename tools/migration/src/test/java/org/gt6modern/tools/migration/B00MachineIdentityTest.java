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
            if (!isD188DropPending(id) && !chestLockerIds.contains(id) && !nativeWoodIds.contains(id) && !reinforcedWoodIds.contains(id) && !drawerMassIds().contains(id) && !hopperIds().contains(id)) {
                unchangedByChestLocker.append(line).append('\n');
                chestLockerUnchangedCount++;
            }
            if (!isD188DropPending(id) && !materialStorageIds.contains(id) && !chestLockerIds.contains(id) && !nativeWoodIds.contains(id) && !reinforcedWoodIds.contains(id) && !drawerMassIds().contains(id) && !hopperIds().contains(id)) {
                unchangedByMaterialStorage.append(line).append('\n');
                materialUnchangedCount++;
            }
            if (allExpanded.contains(id) || isD188DropPending(id)) continue;
            unchanged.append(line).append('\n');
            rowCount++;
        }
        assertEquals(1_336, rowCount);
        // Independently reproduced the preceding 1378-row oracle from committed
        // 62faccb8, then excluded only old Hopper representatives 8000190/8200191.
        // No expected hash is calculated from this stage's generator.
        assertEquals("3b6bfdf76fc7920923e37bed74ef3026e7efc3e901e5567d92071102fb167baf",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchanged.toString().getBytes(StandardCharsets.UTF_8))));
        // Retain the preceding 1510-row material-storage boundary minus the same two Hoppers.
        assertEquals(1_468, materialUnchangedCount);
        assertEquals("53e8cba5965212cdaf583c9c64fc123bf7f0918cebbf0a478e25ef70dcabaaa9",
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(unchangedByMaterialStorage.toString().getBytes(StandardCharsets.UTF_8))));
        // Retain the preceding Chest/Locker projection minus the same two representatives.
        assertEquals(1_588, chestLockerUnchangedCount);
        assertEquals("dd32ea3b000fe80e4caee37979a3fae7022d5c1f53e7528587cc4099c3f25cb5",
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
            if (selected.contains(id) || reinforcedWoodIds().contains(id) || drawerMassIds().contains(id) || hopperIds().contains(id) || isD188DropPending(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1750-row native-wood projection minus the two Hopper representatives.
        // Includes foreign7800228.
        assertEquals(1_708, count);
        assertEquals("aff691da42294dc18742e66e36d82e9762edb14ad50142a655ed047114eaf517", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }

    /**
     * D188: the 40 external-mod compatibility rows changed resolution from
     * PHASE_13_COMPAT to DROP_PENDING. They are excluded from the unchanged-row
     * projections, which keep pinning every other shipped row.
     */
    private static boolean isD188DropPending(String id) {
        return id.startsWith("gt6modern:machine/buildcraft_compat/")
            || id.startsWith("gt6modern:machine/flux_compat/");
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
            if (reinforcedWoodIds().contains(id) || drawerMassIds().contains(id) || hopperIds().contains(id) || isD188DropPending(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1784-row reinforced-wood projection reproduced from committed
        // 62faccb8, narrowed only by the two Hopper representatives.
        assertEquals(1_742, count);
        assertEquals("da820484c52330b5caf496a906f774e66a3a969e588e564b0d8561ee9093b056", HexFormat.of().formatHex(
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
            if (drawerMassIds().contains(id) || hopperIds().contains(id) || isD188DropPending(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Preceding 1844-row Drawer/Mass projection independently reproduced from
        // 62faccb8, narrowed only by the two Hoppers. All 60 reinforced Chests remain pinned.
        assertEquals(1_802, count);
        assertEquals("109e7eab5a572c6e38fa1b155d73ee05821e57b64e7dc396fd226bbae33908ae", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }

    @Test void hopperExpansionKeepsAll1962NonHopperParentRowsByteIdentical() throws Exception {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        String tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv");
        StringBuilder other = new StringBuilder("schemaVersion\t1\n"); int count = 0;
        for (String line : tsv.lines().skip(1).toList()) {
            String id = new String(Base64.getUrlDecoder().decode(line.substring(0, line.indexOf('\t'))), StandardCharsets.UTF_8);
            if (hopperIds().contains(id) || isD188DropPending(id)) continue;
            other.append(line).append('\n'); count++;
        }
        // Independent official 1964-row parent 860ce54cd82495bae903a9dd6c651d272a21f24b,
        // excluding only its two old Hopper representatives, before this generator ran.
        assertEquals(1_922, count);
        assertEquals("42e43f1ab1777436e696e57233f3c5308c011438145bfa34743fcf3b11a9be6a", HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(other.toString().getBytes(StandardCharsets.UTF_8))));
    }
}
