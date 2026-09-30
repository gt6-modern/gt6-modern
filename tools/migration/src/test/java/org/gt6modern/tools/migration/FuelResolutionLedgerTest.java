// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the bounded T128 Loader_Fuels arbitration in resolution batch 020. */
class FuelResolutionLedgerTest {
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/b/Loader_Fuels.java";
    private static final String CATALOG_SOURCE = "legacy-reference/" + SOURCE;
    private static final Set<Integer> COMMENTED_LINES = Set.of(214, 215, 219, 224, 225, 226);

    private static final List<ExpectedFuel> PHASE_13 = List.of(
        fuel(65, "FM.Burn", "-16", "2", "FL.Oil_Canola.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Oil_Canola.list(1) returns only registered aliases"),
        fuel(67, "FM.Burn", "-16", "1", "FL.Oil_Plant.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Oil_Plant.list(1) returns only registered aliases"),
        fuel(69, "FM.Burn", "-16", "36", "FL.Oil_Heavy2.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Oil_Heavy2.list(1) returns only registered aliases"),
        fuel(71, "FM.Burn", "-16", "24", "FL.Oil_HotCrude.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Oil_HotCrude.list(1) returns only registered aliases"),
        fuel(73, "FM.Burn", "-16", "18", "FL.Oil_Light2.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Oil_Light2.list(1) returns only registered aliases"),
        fuel(75, "FM.Burn", "-16", "4", "FL.Tar.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Tar.list(1) returns only registered aliases"),
        fuel(78, "FM.Burn", "-128", "9", "FL.JetFuel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.JetFuel.list(1) returns only registered aliases"),
        fuel(79, "FM.Engine", "-128", "12", "FL.JetFuel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.JetFuel.list(1) returns only registered aliases"),
        fuel(126, "FM.Burn", "-16", "9", "FL.Reikanol.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Reikanol.list(1) returns only registered aliases"),
        fuel(127, "FM.Engine", "-16", "12", "FL.Reikanol.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.Reikanol.list(1) returns only registered aliases"),
        fuel(130, "FM.Burn", "-64", "6", "FL.BioDiesel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.BioDiesel.list(1) returns only registered aliases"),
        fuel(131, "FM.Engine", "-64", "8", "FL.BioDiesel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.BioDiesel.list(1) returns only registered aliases"),
        fuel(134, "FM.Burn", "-64", "9", "FL.BioFuel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.BioFuel.list(1) returns only registered aliases"),
        fuel(135, "FM.Engine", "-64", "12", "FL.BioFuel.list(1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.BioFuel.list(1) returns only registered aliases"),
        fuel(138, "FM.Burn", "-16", "5", "FL.make(\"hootch\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"hootch\")"),
        fuel(139, "FM.Engine", "-16", "6", "FL.make(\"hootch\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"hootch\")"),
        fuel(142, "FM.Burn", "-32", "9", "FL.make(\"fire_water\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"fire_water\")"),
        fuel(143, "FM.Engine", "-32", "10", "FL.make(\"fire_water\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"fire_water\")"),
        fuel(146, "FM.Burn", "-64", "4", "FL.make(\"rocket_fuel\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"rocket_fuel\")"),
        fuel(147, "FM.Engine", "-64", "5", "FL.make(\"rocket_fuel\", 1)", "1",
            "FL.CarbonDioxide.make(1)", "FL.exists(\"rocket_fuel\")"),
        fuel(172, "FM.Burn", "-64", "24", "FL.make(\"ic2biogas\", 20)", "20",
            "FL.Water.make(6)|FL.CarbonDioxide.make(3)", "FL.exists(\"ic2biogas\")"),
        fuel(173, "FM.Gas", "-64", "30", "FL.make(\"ic2biogas\", 20)", "20",
            "FL.Water.make(6)|FL.CarbonDioxide.make(3)", "FL.exists(\"ic2biogas\")"),
        fuel(176, "FM.Burn", "-64", "42", "FL.LPG.list(7)", "7",
            "FL.Water.make(7)|FL.CarbonDioxide.make(6)",
            "FL.LPG.list(7) returns only registered aliases"),
        fuel(194, "FM.Hot", "-16", "EU_PER_LAVA", "FL.Lava_Volcanic.make(1)", "1",
            "FL.Lava_Pahoehoe.make(1)", "FL.Lava_Volcanic.exists()"),
        fuel(196, "FM.Hot", "-2", "1", "FL.Hot_Water.make(1)", "1",
            "FL.Water.make(1)", "FL.Hot_Water.exists()"),
        fuel(198, "FM.Hot", "-2", "1", "FL.Water_Hot.make(1)", "1",
            "FL.Water.make(1)", "FL.Water_Hot.exists()"),
        fuel(200, "FM.Hot", "-2", "1", "FL.Water_Boiling.make(1)", "1",
            "FL.Water.make(1)", "FL.Water_Boiling.exists()")
    );

    @Test
    void sourceInventoryAndMapDistributionRemainPinned() throws IOException {
        List<JsonObject> inventoryRows = inventoryRows();
        assertEquals(108, inventoryRows.size());
        assertEquals(108, inventoryRows.stream()
            .map(row -> row.get("entryKey").getAsString()).distinct().count());
        inventoryRows.forEach(row -> assertEquals("UNREVIEWED",
            row.get("reviewState").getAsString()));

        List<JsonObject> calls = catalogCalls();
        assertEquals(108, calls.size());
        Map<String, Integer> receiverCounts = new HashMap<>();
        Set<Integer> sourceLines = new HashSet<>();
        calls.forEach(call -> {
            receiverCounts.merge(call.get("receiver").getAsString(), 1, Integer::sum);
            assertTrue(sourceLines.add(call.getAsJsonObject("source").get("line").getAsInt()));
            assertEquals("non-rm-receiver", call.get("unresolvedReason").getAsString());
        });
        assertEquals(Map.of(
            "FM.Burn", 56,
            "FM.Engine", 18,
            "FM.FluidBed", 5,
            "FM.Gas", 12,
            "FM.Hot", 16,
            "FM.Turbine", 1
        ), receiverCounts);
        COMMENTED_LINES.forEach(line -> assertFalse(sourceLines.contains(line),
            "commented legacy call must remain outside the T120 inventory: " + line));
    }

    @Test
    void phase13EntriesPreserveEveryFuelValueUnitAndGate() throws IOException {
        JsonObject resolution = load("migration/resolutions/020-t128-recipes-fuels.json");
        assertEquals("t128-recipes-fuels", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals(SOURCE, resolution.get("sourcePath").getAsString());
        assertEquals(27, resolution.getAsJsonObject("decisionSummary")
            .get("PHASE_13_COMPAT").getAsInt());
        // P12-F06 S4: the 81 owned keys resolve to 75 migrated keys
        // (data domain closed by the S2 rows and the S3 consumption
        // boundary, D162) and 6 runtime-honest drops.
        assertEquals(75, resolution.getAsJsonObject("decisionSummary")
            .get("MIGRATED").getAsInt());
        assertEquals(6, resolution.getAsJsonObject("decisionSummary")
            .get("INTENTIONAL_DROP").getAsInt());
        assertEquals(0, resolution.getAsJsonObject("decisionSummary")
            .get("UNREVIEWED_BLOCKED").getAsInt());

        List<JsonObject> inventoryRows = inventoryRows();
        Map<Integer, JsonObject> inventoryByLine = byLine(inventoryRows, "source");
        Map<Integer, JsonObject> callsByLine = byLine(catalogCalls(), "source");
        Map<Integer, ExpectedFuel> expectedByLine = new LinkedHashMap<>();
        PHASE_13.forEach(expected -> assertTrue(
            expectedByLine.put(expected.line(), expected) == null,
            "duplicate expected line " + expected.line()
        ));

        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(108, entries.size());
        Set<Integer> actualLines = new HashSet<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.get("legacyLine").getAsInt();
            ExpectedFuel expected = expectedByLine.get(line);
            if (expected == null) {
                // P12-F06 rows carry their own ledger tests; the pin here is
                // that every non-compat entry belongs to the owned keys and
                // names its follow-up decision. The six runtime-honest drops
                // keep their S2 decision; the migrated keys carry S4's.
                String ownedResolution = entry.get("resolution").getAsString();
                assertEquals("INTENTIONAL_DROP".equals(ownedResolution) ? "F06-S2" : "F06-S3",
                    entry.get("decision").getAsString(), "line " + line);
                continue;
            }
            assertTrue(actualLines.add(line), "duplicate resolution line " + line);
            assertEquals(inventoryByLine.get(line).get("entryKey").getAsString(),
                entry.get("sourceEntryKey").getAsString());
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
            assertEquals("D072", entry.get("decision").getAsString());
            assertFalse(entry.has("target"), "compat-only entry must not claim a runtime target");
            assertTrue(entry.getAsJsonArray("testEvidence").toString()
                .contains("FuelResolutionLedgerTest"));

            JsonObject semantics = entry.getAsJsonObject("legacyFuelSemantics");
            assertEquals(expected.map(), semantics.get("map").getAsString());
            assertEquals(expected.rate(), semantics.get("rateUnitsPerTickExpression").getAsString());
            assertEquals(expected.duration(), semantics.get("durationTicksExpression").getAsString());
            assertEquals("abs(" + expected.rate() + " * " + expected.duration() + ")",
                semantics.get("absoluteEnergyUnitsExpression").getAsString());
            assertEquals(expected.input(), semantics.get("inputFluidExpression").getAsString());
            assertEquals(expected.inputAmount(),
                semantics.get("inputAmountMbExpression").getAsString());
            assertEquals(expected.outputs(), strings(semantics.getAsJsonArray("outputFluidExpressions")));
            assertEquals(expected.gate(), semantics.get("optionalGateExpression").getAsString());
            assertEquals("mB", semantics.get("inputUnit").getAsString());
            assertEquals("mB", semantics.get("outputUnit").getAsString());

            JsonObject call = callsByLine.get(line);
            assertNotNull(call, "missing recipe-catalog call for line " + line);
            assertEquals(expected.map(), call.get("receiver").getAsString());
            JsonArray args = call.getAsJsonArray("args");
            assertEquals(compact(expected.rate()), compact(args.get(1).getAsJsonObject()
                .get("text").getAsString()));
            assertEquals(compact(expected.duration()), compact(args.get(2).getAsJsonObject()
                .get("text").getAsString()));
            if (!expected.input().contains(".list(")) {
                assertEquals(compact(expected.input()), compact(args.get(3).getAsJsonObject()
                    .get("text").getAsString()));
            } else {
                assertEquals("tFuel", args.get(3).getAsJsonObject().get("text").getAsString());
            }
            String callArguments = args.toString();
            expected.outputs().forEach(output -> assertTrue(callArguments.contains(output),
                "missing output expression at line " + line + ": " + output));
        }
        assertEquals(expectedByLine.keySet(), actualLines);
    }

    @Test
    void d072CatalogEvidenceSeparatesForeignNamesFromBaseAliases() throws IOException {
        JsonObject catalog = load("migration/generated/fluid-catalog.json");
        Map<String, String> aliasResolutions = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("aliases")) {
            JsonObject alias = element.getAsJsonObject();
            aliasResolutions.put(alias.get("legacyId").getAsString(),
                alias.get("resolution").getAsString());
        }
        Set<String> d072ForeignAliases = Set.of(
            "canolaoil", "plantoil", "heavyoil", "hotcrude", "lightoil", "tar",
            "rc jet fuel", "rc ethanol", "biodiesel", "biofuel", "lpg",
            "volcanic_lava_fluid", "hot_water", "ic2hotwater", "boilingwater"
        );
        d072ForeignAliases.forEach(name -> assertEquals("PHASE_13_COMPAT",
            aliasResolutions.get(name), name));

        Set<String> ownedNames = new HashSet<>();
        for (JsonElement element : catalog.getAsJsonArray("fluids")) {
            strings(element.getAsJsonObject().getAsJsonArray("legacyNames"))
                .forEach(ownedNames::add);
        }
        Set<String> conditionalForeignNames = Set.of(
            "tarfluid", "hootch", "fire_water", "rocket_fuel", "ic2biogas"
        );
        conditionalForeignNames.forEach(name -> {
            assertFalse(ownedNames.contains(name), name);
            assertFalse(aliasResolutions.containsKey(name), name);
        });
        assertTrue(ownedNames.containsAll(Set.of("naturalgas", "gas.natural")),
            "base-owned natural-gas aliases resolve to the owned gas_natural_gas fluid");
    }

    @Test
    void semanticLedgerMovesCompatRowsToTerminalAndOwnedKeysToTheirRuntimeResolution()
        throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, Integer> counts = new HashMap<>();
        Set<Integer> terminalLines = new HashSet<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!SOURCE.equals(entry.get("sourcePath").getAsString())) {
                continue;
            }
            String resolution = entry.get("resolution").getAsString();
            counts.merge(resolution, 1, Integer::sum);
            if (resolution.equals("PHASE_13_COMPAT")) {
                terminalLines.add(entry.get("sourceLine").getAsInt());
                assertEquals("t128-recipes-fuels", entry.get("reviewSource").getAsString());
            }
        }
        // P12-F06 S4: every owned key is MIGRATED at the fuel data domain
        // (D162); the machine lane is recorded in the decision, not here.
        assertEquals(Map.of(
            "PHASE_13_COMPAT", 27,
            "MIGRATED", 75,
            "INTENTIONAL_DROP", 6), counts);
        assertEquals(PHASE_13.stream().map(ExpectedFuel::line).collect(java.util.stream.Collectors.toSet()),
            terminalLines);
    }

    private static ExpectedFuel fuel(
        int line,
        String map,
        String rate,
        String duration,
        String input,
        String inputAmount,
        String outputs,
        String gate
    ) {
        return new ExpectedFuel(line, map, rate, duration, input, inputAmount,
            List.of(outputs.split("\\|", -1)), gate);
    }

    private static Map<Integer, JsonObject> byLine(List<JsonObject> rows, String sourceField) {
        Map<Integer, JsonObject> result = new HashMap<>();
        for (JsonObject row : rows) {
            int line = row.getAsJsonObject(sourceField).get("line").getAsInt();
            assertTrue(result.put(line, row) == null, "duplicate source line " + line);
        }
        return result;
    }

    private static List<JsonObject> inventoryRows() throws IOException {
        JsonArray recipes = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("recipes");
        return recipes.asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(row -> SOURCE.equals(row.getAsJsonObject("source").get("path").getAsString()))
            .toList();
    }

    private static List<JsonObject> catalogCalls() throws IOException {
        return load("migration/generated/recipe-catalog.json").getAsJsonArray("recipeCalls")
            .asList().stream()
            .map(JsonElement::getAsJsonObject)
            .filter(row -> CATALOG_SOURCE.equals(
                row.getAsJsonObject("source").get("path").getAsString()))
            .toList();
    }

    private static List<String> strings(JsonArray values) {
        return values.asList().stream().map(JsonElement::getAsString).toList();
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private record ExpectedFuel(
        int line,
        String map,
        String rate,
        String duration,
        String input,
        String inputAmount,
        List<String> outputs,
        String gate
    ) {
    }
}
