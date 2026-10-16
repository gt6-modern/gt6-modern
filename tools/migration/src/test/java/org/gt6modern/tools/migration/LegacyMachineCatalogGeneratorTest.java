// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    void pinnedTierMaterialsResolveWithoutChangingTheirSourceExpressions() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json"))
            .getAsJsonObject().getAsJsonArray("machineDefinitions");
        var expected = java.util.Map.of(
            "Electric_T", new String[]{"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel",
                "chromium", "titanium", "iridium", "osmium_elemental", "trinitanium", "trinaquadalloy"},
            "Kinetic_T", new String[]{"wood", "bronze", "steel", "titanium", "tungstensteel"},
            "Heat_T", new String[]{"stone", "steel", "invar", "titanium", "tungsten_carbide"},
            "Flux_T", new String[]{"tin", "lead", "invar", "electrum", "enderium_base", "enderium"});
        int resolved = 0;
        int representatives = 0;
        for (var element : rows) {
            JsonObject row = element.getAsJsonObject();
            String expression = row.get("materialExpression").getAsString();
            if (!expression.startsWith("MT.DATA.")) continue;
            var match = java.util.regex.Pattern.compile("MT\\.DATA\\.(\\w+)\\[(i|\\d+)]").matcher(expression);
            assertTrue(match.matches(), expression);
            int tier = match.group(2).equals("i") ? 0 : Integer.parseInt(match.group(2));
            assertEquals("gt6modern:" + expected.get(match.group(1))[tier], row.get("materialId").getAsString(), expression);
            if (match.group(2).equals("i")) representatives++;
            resolved++;
        }
        assertEquals(395, resolved);
        assertEquals(4, representatives);
    }

    @Test
    void everyRegisteredEnergyValueMatchesPinnedSourceAndTsv() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        JsonObject catalog = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json"))
            .getAsJsonObject();
        java.util.List<String> source;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            source = new String(blobs.content(catalog.get("legacyCommit").getAsString(),
                "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java"),
                java.nio.charset.StandardCharsets.UTF_8).lines().toList();
        }
        var tsv = generated.files().get("core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv")
            .lines().skip(1).map(line -> line.split("\\t", -1)).toList();
        int index = 0;
        int changedInputs = 0;
        int changedOutputs = 0;
        int changedCapacities = 0;
        int boxes = 0;
        for (var element : catalog.getAsJsonArray("machineDefinitions")) {
            JsonObject row = element.getAsJsonObject();
            int sourceLine = row.get("sourceLine").getAsInt();
            int legacyId = row.get("legacyId").getAsInt();
            String registration = source.get(sourceLine - 1);
            if (Set.of(894, 895, 970, 971).contains(sourceLine)) {
                registration = registration.replaceAll("\\bi\\b", Integer.toString(legacyId % 10));
            }
            String[] fields = tsv.get(index++);
            for (String key : java.util.List.of("input", "output", "capacity")) {
                var token = java.util.regex.Pattern.compile("\\bNBT_" + key.toUpperCase(java.util.Locale.ROOT)
                    + "\\s*,\\s*([^,)]+)").matcher(registration);
                boolean present = token.find();
                String expression = present ? token.group(1).replaceAll("\\s+", "") : "";
                String expected = !present && key.equals("output") ? ""
                    : Long.toString(independentPinnedEnergy(expression));
                assertEquals(expected, row.get(key).getAsString(), legacyId + ":" + key + ":" + expression);
                int column = key.equals("input") ? 15 : key.equals("output") ? 16 : 17;
                String decoded = fields[column].equals("-") ? "" : new String(
                    java.util.Base64.getUrlDecoder().decode(fields[column]), java.nio.charset.StandardCharsets.UTF_8);
                assertEquals(expected, decoded, legacyId + ": TSV " + key);
                if (present && !expression.matches("[0-9_]+[Ll]?")) {
                    if (key.equals("input")) changedInputs++;
                    if (key.equals("output")) changedOutputs++;
                    if (key.equals("capacity")) changedCapacities++;
                }
            }
            if (Set.of(894, 895, 970, 971, 1000, 1001).contains(sourceLine)) {
                assertEquals(0L, row.get("capacity").getAsLong(), "No capacity in battery/charger registration");
                boxes++;
            }
        }
        assertEquals(tsv.size(), index);
        assertEquals(159, changedInputs);
        assertEquals(114, changedOutputs);
        assertEquals(38, changedCapacities);
        assertEquals(42, boxes);
    }

    // Independent fixture arithmetic: constants are asserted against pinned CS.java below.
    private static long independentPinnedEnergy(String expression) {
        if (expression.isEmpty()) return 0L;
        String value = expression.replace("STEAM_PER_EU", "2").replace("RF_PER_EU", "4");
        var voltage = java.util.regex.Pattern.compile("(VMAX|VREC|V)\\[(\\d+)]").matcher(value);
        if (voltage.find()) {
            long amount = 8L << (2 * Integer.parseInt(voltage.group(2)));
            if (voltage.group(1).equals("VMAX")) amount *= 2;
            value = voltage.replaceFirst(Long.toString(amount));
        }
        String[] factors = value.replace("_", "").replaceAll("[Ll]$", "").split("[*/]");
        long first = Long.parseLong(factors[0]);
        return factors.length == 1 ? first : value.contains("*") ? first * Long.parseLong(factors[1])
            : first / Long.parseLong(factors[1]);
    }

    @Test
    void boundedEnergyParserUsesPinnedConstantsAndRejectsPartialTokens() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        LegacyMachineCatalogGenerator.CatalogParameters parameters;
        String commit = "3703e40308c8c030763fd6297dea8b210d2a77b1";
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            parameters = LegacyMachineCatalogGenerator.CatalogParameters.fromSources(
                new String(blobs.content(commit, "src/main/java/gregapi/data/MT.java"), java.nio.charset.StandardCharsets.UTF_8),
                new String(blobs.content(commit, "src/main/java/gregapi/data/CS.java"), java.nio.charset.StandardCharsets.UTF_8));
        }
        assertEquals(2L, parameters.steamPerEu());
        assertEquals(4L, parameters.rfPerEu());
        for (int tier = 0; tier < 16; tier++) {
            assertEquals(8L << (2 * tier), parameters.energy("V[" + tier + "]"));
            assertEquals(8L << (2 * tier), parameters.energy("VREC[" + tier + "]"));
            assertEquals(16L << (2 * tier), parameters.energy("VMAX[" + tier + "]"));
        }
        for (String value : java.util.List.of("", "3_200_000L", "2_000_000_000_000L", "V [ 7 ]",
                "VMAX[1]", "V[1]/2", "V[5]*RF_PER_EU", "24*STEAM_PER_EU", "112/STEAM_PER_EU",
                "V[5]*800000", "18000 * VREC[6]")) {
            assertEquals(independentPinnedEnergy(value.replaceAll("\\s+", "")), parameters.energy(value), value);
        }
        for (String value : java.util.List.of("V", "V[i]", "V[16]", "123unknown", "32+8", "OTHER[1]")) {
            assertThrows(IllegalArgumentException.class, () -> parameters.energy(value), value);
        }
        assertThrows(IllegalArgumentException.class, () -> parameters.materialSymbol("MT.DATA.Electric_T[i]"));
        assertThrows(IllegalArgumentException.class, () -> parameters.materialSymbol("MT.DATA.Electric_T[16]"));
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
        assertEquals(1_459, summary.get("machineDefinitionCount").getAsInt());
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

    /**
     * Issue #359: the pinned BatteryBox/CrystalCharger registration loops are
     * expanded so every voltage tier 0..9 has its own identity, while the tier-0
     * representative identities stay stable and no unrelated loop is unrolled.
     */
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
        java.util.Map<Integer, String> seen = new java.util.HashMap<>();
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            int legacyId = machine.get("legacyId").getAsInt();
            String legacyClass = machine.get("legacyClass").getAsString();
            if (expected.containsKey(legacyId)) {
                assertEquals(expected.get(legacyId), legacyClass,
                    () -> "unexpected class for legacy id " + legacyId);
                seen.putIfAbsent(legacyId, legacyClass);
            }
        });
        java.util.Map<Integer, String> missing = new java.util.TreeMap<>();
        expected.forEach((id, cls) -> {
            if (!seen.containsKey(id)) missing.put(id, cls);
        });
        assertTrue(missing.isEmpty(),
            () -> "missing unrolled battery box / charger identities: " + missing);
    }

    @Test
    void batteryAndChargerFamiliesAndRepresentativesAreStable() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        JsonObject catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/machine-catalog.json"
        )).getAsJsonObject();
        java.util.Map<Integer, String> expectedFamilies = new java.util.TreeMap<>();
        for (int i = 0; i < 10; i++) {
            expectedFamilies.put(10080 + i, "battery_box");
            expectedFamilies.put(10090 + i, "battery_box");
            expectedFamilies.put(10130 + i, "crystal_charger");
            expectedFamilies.put(10140 + i, "crystal_charger");
        }
        java.util.Map<Integer, String> representatives = java.util.Map.of(
            10080, "gt6modern:machine/battery_box/10080939",
            10090, "gt6modern:machine/battery_box/10090940",
            10130, "gt6modern:machine/crystal_charger/101301015",
            10140, "gt6modern:machine/crystal_charger/101401016"
        );
        java.util.Map<Integer, String> battery = new java.util.TreeMap<>();
        java.util.Map<Integer, String> charger = new java.util.TreeMap<>();
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            int legacyId = machine.get("legacyId").getAsInt();
            String family = machine.get("family").getAsString();
            if (legacyId >= 10080 && legacyId <= 10099) {
                assertEquals("battery_box", family, () -> "battery id " + legacyId);
                battery.merge(legacyId, machine.get("modernBlockId").getAsString(),
                    (first, second) -> first);
            }
            if (legacyId >= 10130 && legacyId <= 10149) {
                assertEquals("crystal_charger", family, () -> "charger id " + legacyId);
                charger.merge(legacyId, machine.get("modernBlockId").getAsString(),
                    (first, second) -> first);
            }
        });
        assertEquals(20, battery.size(), "battery box tiers 0..9 x small/large");
        assertEquals(20, charger.size(), "crystal charger tiers 0..9 x small/large");
        expectedFamilies.forEach((id, family) -> {
            if (id >= 10080 && id <= 10099) {
                assertTrue(battery.containsKey(id), () -> "missing battery id " + id);
            } else {
                assertTrue(charger.containsKey(id), () -> "missing charger id " + id);
            }
        });
        representatives.forEach((id, blockId) -> {
            java.util.Map<Integer, String> pool = id <= 10099 ? battery : charger;
            assertEquals(blockId, pool.get(id),
                () -> "representative modern id changed for legacy id " + id);
        });
    }
    @Test
    void onlyTheSixPinnedVanillaBookshelvesAreExpandedWithExplicitPlankTextures() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        assertEquals(Set.of(
            "migration/generated/machine-catalog.json",
            "migration/generated/machine-catalog-summary.json",
            "migration/resolutions/006-t127e-machines.json",
            "core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv"
        ), generated.files().keySet());
        JsonObject catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/machine-catalog.json")).getAsJsonObject();
        String[] woods = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        Set<Integer> seen = new HashSet<>();
        Set<String> otherBookshelves = new HashSet<>();
        catalog.getAsJsonArray("machineDefinitions").forEach(element -> {
            JsonObject machine = element.getAsJsonObject();
            if (!machine.get("legacyClass").getAsString().equals("MultiTileEntityBookShelf")) return;
            int id = machine.get("legacyId").getAsInt();
            if (id < 7000 || id > 7005) {
                otherBookshelves.add(machine.get("modernBlockId").getAsString());
                return;
            }
            assertTrue(seen.add(id), "duplicate bookshelf source id " + id);
            assertEquals("gt6modern:machine/storage_item/" + (id == 7000 ? "7000226" : id),
                machine.get("modernBlockId").getAsString());
            assertEquals("storage_item", machine.get("family").getAsString());
            assertEquals("minecraft:block/" + woods[id - 7000] + "_planks",
                machine.get("texture").getAsString());
            assertEquals("", machine.get("materialExpression").getAsString());
            assertEquals("", machine.get("materialId").getAsString());
            assertEquals("2.0", machine.get("hardness").getAsString());
            assertEquals("2.0", machine.get("resistance").getAsString());
            assertEquals("150", machine.get("flammability").getAsString());
            assertEquals(181, machine.get("sourceLine").getAsInt());
            assertFalse(machine.get("hidden").getAsBoolean());
        });
        assertEquals(Set.of(7000, 7001, 7002, 7003, 7004, 7005), seen);
        assertEquals(Set.of("gt6modern:machine/storage_item/7100188",
            "gt6modern:machine/storage_item/7900227", "gt6modern:machine/storage_item/7800228"),
            otherBookshelves);
    }

    @Test
    void bottleCrateExpansionPreservesOakIdentityAndDoesNotTouchOtherFamilies() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json"))
            .getAsJsonObject().getAsJsonArray("machineDefinitions");
        java.util.Map<Integer, JsonObject> wood = new java.util.TreeMap<>();
        rows.forEach(element -> {
            var row = element.getAsJsonObject();
            if (row.get("legacyClass").getAsString().equals("MultiTileEntityBottleCrate")
                    && row.get("sourceLine").getAsInt() == 184) wood.put(row.get("legacyId").getAsInt(), row);
        });
        assertEquals(Set.of(8700, 8701, 8702, 8703, 8704, 8705), wood.keySet());
        for (int i = 0; i < 6; i++) {
            var row = wood.get(8700 + i);
            assertEquals("gt6modern:machine/storage_item/" + (i == 0 ? "8700229" : Integer.toString(8700 + i)),
                row.get("modernBlockId").getAsString());
            assertEquals(Integer.toString(i), row.get("texture").getAsString());
            assertEquals("", row.get("materialId").getAsString());
            assertEquals("", row.get("materialExpression").getAsString());
            assertEquals("0.5", row.get("hardness").getAsString());
        }
    }

    @Test
    void allSixtyMechanicalMaterialCallsBecomeIdentitiesWithoutExpandingKeyLockedSafes() throws IOException {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var catalog = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject();
        Set<Integer> ids = new HashSet<>(); Set<String> materials = new HashSet<>();
        int keyLocked = 0;
        for (var element : catalog.getAsJsonArray("machineDefinitions")) {
            var machine = element.getAsJsonObject();
            if (machine.get("legacyClass").getAsString().equals("MultiTileEntitySafeKeyLocked")) keyLocked++;
            if (!machine.get("legacyClass").getAsString().equals("MultiTileEntitySafeMechanical")) continue;
            int id = machine.get("legacyId").getAsInt();
            assertTrue(id >= 2000 && id <= 2059); assertTrue(ids.add(id));
            assertTrue(materials.add(machine.get("materialId").getAsString()));
            assertEquals("gt6modern:machine/storage_item/" + (id == 2000 ? "2000179" : id), machine.get("modernBlockId").getAsString());
            assertEquals(134, machine.get("sourceLine").getAsInt());
            assertTrue(Float.parseFloat(machine.get("hardness").getAsString()) > 0);
            assertTrue(Float.parseFloat(machine.get("resistance").getAsString()) > 0);
            if (id == 2000) {
                assertEquals("gt6modern:lead", machine.get("materialId").getAsString());
                assertEquals(8.0F, Float.parseFloat(machine.get("hardness").getAsString()));
                assertEquals(8.0F, Float.parseFloat(machine.get("resistance").getAsString()));
            }
            if (id == 2026) assertEquals("gt6modern:tungsten", machine.get("materialId").getAsString());
        }
        assertEquals(60, ids.size()); assertEquals(60, materials.size()); assertEquals(1, keyLocked);
    }

}