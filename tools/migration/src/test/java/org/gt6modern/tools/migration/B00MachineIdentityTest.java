// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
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
        assertEquals(1390, totalDefinitions, "total machineDefinitions count");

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
}
