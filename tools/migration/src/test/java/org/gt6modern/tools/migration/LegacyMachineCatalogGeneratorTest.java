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
        assertEquals(2_082, summary.get("machineDefinitionCount").getAsInt());
        JsonObject families = summary.getAsJsonObject("families");
        assertEquals(736, families.get("storage_item").getAsInt());
        assertEquals(2_042, summary.getAsJsonObject("resolutions").get("MIGRATED").getAsInt());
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
        assertEquals(40, summary.getAsJsonObject("resolutions").get("DROP_PENDING").getAsInt(),
            "D188: exactly the 40 compatibility rows are terminal DROP_PENDING");
        assertFalse(summary.getAsJsonObject("resolutions").has("PHASE_13_COMPAT"),
            "D188 reclassifies the machine-compat rows; no machine row stays Phase 13");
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
    void sixPinnedVanillaBookshelvesKeepTheirExplicitPlankTextures() throws IOException {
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
            if (machine.get("sourceLine").getAsInt() == 143) return;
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
        var expectedOther = new HashSet<String>(); expectedOther.add("gt6modern:machine/storage_item/7800228");
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) expectedOther.add(wood.bookshelfId().toString());
        assertEquals(expectedOther, otherBookshelves);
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
        var expectedWoodIds = new HashSet<Integer>(Set.of(8700, 8701, 8702, 8703, 8704, 8705));
        for (var nativeWood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) expectedWoodIds.add(nativeWood.legacyBottleCrateId());
        assertEquals(expectedWoodIds, wood.keySet());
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
    void allSixtyMechanicalMaterialCallsRemainIndependentFromKeyLockedSafes() throws IOException {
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
        assertEquals(60, ids.size()); assertEquals(60, materials.size()); assertEquals(60, keyLocked);
    }


    @Test
    void keyedSafeSixtySourceCallsHaveIndependentExactMaterialsHardnessAndStableIdentities() throws IOException {
        // Independent expected matrix transcribed from pinned Loader L186–245 and MT/ANY names.
        // L135 doubles both source strength values, uses 15 slots, PGP/OGS/PGP, no mirror.
        String[] expected = {
            "0|MT.Pb|gt6modern:lead|8.0|8.0",
            "1|MT.Al|gt6modern:aluminium|4.0|4.0",
            "2|MT.Au|gt6modern:gold|6.0|6.0",
            "3|MT.Ag|gt6modern:silver|6.0|6.0",
            "4|MT.Pt|gt6modern:platinum|4.0|4.0",
            "5|MT.TinAlloy|gt6modern:tin_alloy|6.0|6.0",
            "6|MT.Invar|gt6modern:invar|8.0|8.0",
            "7|MT.Electrum|gt6modern:electrum|6.0|6.0",
            "8|MT.Brass|gt6modern:brass|5.0|5.0",
            "9|MT.Bronze|gt6modern:bronze|14.0|14.0",
            "10|MT.Steel|gt6modern:steel|12.0|12.0",
            "11|MT.StainlessSteel|gt6modern:stainless_steel|10.0|10.0",
            "12|MT.Ti|gt6modern:titanium|18.0|18.0",
            "13|MT.Cr|gt6modern:chromium|8.0|8.0",
            "14|MT.TungstenSteel|gt6modern:tungstensteel|25.0|25.0",
            "15|MT.Ir|gt6modern:iridium|30.0|30.0",
            "16|MT.Bi|gt6modern:bismuth|8.0|8.0",
            "17|MT.TungstenCarbide|gt6modern:tungsten_carbide|25.0|25.0",
            "18|MT.HSLA|gt6modern:hsla_steel|12.0|12.0",
            "19|MT.SteelGalvanized|gt6modern:steel_galvanized|12.0|12.0",
            "20|MT.GildedIron|gt6modern:gilded_iron|12.0|12.0",
            "21|MT.Co|gt6modern:cobalt|8.0|8.0",
            "22|MT.Ni|gt6modern:nickel|8.0|8.0",
            "23|MT.Ge|gt6modern:germanium|8.0|8.0",
            "24|MT.MeteoricSteel|gt6modern:meteoric_steel|16.0|16.0",
            "25|MT.Knightmetal|gt6modern:knightmetal|14.0|14.0",
            "26|ANY.W|gt6modern:tungsten|20.0|20.0",
            "27|MT.Thaumium|gt6modern:thaumium|18.0|18.0",
            "28|MT.VoidMetal|gt6modern:void_metal|60.0|60.0",
            "29|MT.Os|gt6modern:osmium_elemental|18.0|18.0",
            "30|MT.Desh|gt6modern:desh|30.0|30.0",
            "31|MT.DuraniumAlloy|gt6modern:duranium|40.0|40.0",
            "32|MT.TritaniumAlloy|gt6modern:tritanium|60.0|60.0",
            "33|MT.Ad|gt6modern:adamantium|200.0|200.0",
            "34|MT.Bedrock_HSLA_Alloy|gt6modern:bedrock_hsla_alloy|200.0|200.0",
            "35|MT.Draconium|gt6modern:draconium|100.0|100.0",
            "36|MT.DraconiumAwakened|gt6modern:draconium_awakened|200.0|200.0",
            "37|MT.Constantan|gt6modern:constantan|8.0|8.0",
            "38|MT.Ardite|gt6modern:ardite|4.0|4.0",
            "39|MT.Manyullyn|gt6modern:manyullyn|8.0|8.0",
            "40|MT.Manasteel|gt6modern:manasteel|18.0|18.0",
            "41|MT.ElvenElementium|gt6modern:elven_elementium|60.0|60.0",
            "42|MT.Terrasteel|gt6modern:terrasteel|30.0|30.0",
            "43|MT.Meteorite|gt6modern:meteorite|14.0|14.0",
            "44|MT.Syrmorite|gt6modern:syrmorite|8.0|8.0",
            "45|MT.Octine|gt6modern:octine|16.0|16.0",
            "46|MT.Mn|gt6modern:manganese|12.0|12.0",
            "47|MT.Sb|gt6modern:antimony|8.0|8.0",
            "48|MT.Ultimet|gt6modern:ultimet|25.0|25.0",
            "49|MT.Mo|gt6modern:molybdenum|12.0|12.0",
            "50|MT.Infinity|gt6modern:infinity|200.0|200.0",
            "51|MT.Netherite|gt6modern:netherite|20.0|20.0",
            "52|MT.TungstenAlloy|gt6modern:hsla_tungsten_alloy|16.0|16.0",
            "53|MT.Efrine|gt6modern:efrine|16.0|16.0",
            "54|MT.Lumium|gt6modern:lumium|4.0|4.0",
            "55|MT.DeshAlloy|gt6modern:workers_alloy|30.0|30.0",
            "56|MT.BismuthBronze|gt6modern:bismuth_bronze|16.0|16.0",
            "57|MT.ArsenicCopper|gt6modern:arsenic_copper|15.0|15.0",
            "58|MT.ArsenicBronze|gt6modern:arsenic_bronze|16.0|16.0",
            "59|MT.Pd|gt6modern:palladium|30.0|30.0",
        };
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var catalog = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject();
        var actual = new java.util.TreeMap<Integer, JsonObject>();
        for (var element : catalog.getAsJsonArray("machineDefinitions")) {
            var row = element.getAsJsonObject();
            if (row.get("legacyClass").getAsString().equals("MultiTileEntitySafeKeyLocked")) {
                assertTrue(actual.put(row.get("legacyId").getAsInt(), row) == null, "duplicate keyed identity");
            }
        }
        assertEquals(60, actual.size());
        for (String line : expected) {
            String[] fields = line.split("\\|"); int offset = Integer.parseInt(fields[0]);
            var row = actual.get(3000 + offset); assertTrue(row != null, line);
            assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? "3000180" : Integer.toString(3000 + offset)), row.get("modernBlockId").getAsString());
            assertEquals(fields[1], row.get("materialExpression").getAsString());
            assertEquals(fields[2], row.get("materialId").getAsString());
            assertEquals(fields[3], row.get("hardness").getAsString());
            assertEquals(fields[4], row.get("resistance").getAsString());
            assertEquals("storage_item", row.get("family").getAsString());
            assertEquals(135, row.get("sourceLine").getAsInt());
        }
    }

    @Test void materialStorageConsumesRawMetalsetStrengthWithoutChangingSafeOutputs() throws IOException {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject().getAsJsonArray("machineDefinitions");
        var byId = new java.util.HashMap<Integer, JsonObject>();
        for (var raw : rows) {
            var row = raw.getAsJsonObject();
            if (Set.of(134, 135, 143, 144).contains(row.get("sourceLine").getAsInt())) assertTrue(byId.put(row.get("legacyId").getAsInt(), row) == null);
        }
        assertEquals(240, byId.size());
        for (int offset = 0; offset < 60; offset++) {
            var safe = byId.get(2000 + offset); var key = byId.get(3000 + offset);
            for (int base : new int[]{7100, 8600}) {
                var row = byId.get(base + offset);
                assertEquals(safe.get("materialId"), row.get("materialId"));
                assertEquals(safe.get("materialExpression"), row.get("materialExpression"));
                assertEquals(base == 7100 ? 143 : 144, row.get("sourceLine").getAsInt());
                assertEquals(base == 7100 ? "MultiTileEntityBookShelf" : "MultiTileEntityBottleCrate", row.get("legacyClass").getAsString());
                assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? (base == 7100 ? "7100188" : "8600189") : Integer.toString(base + offset)), row.get("modernBlockId").getAsString());
                assertEquals(base == 7100 ? safe.get("hardness").getAsFloat() / 2 : 0.5F, row.get("hardness").getAsFloat());
                assertEquals(safe.get("resistance").getAsFloat() / 2, row.get("resistance").getAsFloat());
                assertEquals("", row.get("flammability").getAsString());
            }
            for (String field : java.util.List.of("materialId", "materialExpression", "hardness", "resistance")) assertEquals(safe.get(field), key.get(field));
        }
    }

    @Test void chestAndLockerReplayAllSixtyPinnedMaterialsWithRawStrengthAndStableOldIds() throws IOException {
        // Independent Loader L186–245 matrix; no derivation from another generated family.
        String[] expected = {
            "0|MT.Pb|lead|4.0|4.0",
            "1|MT.Al|aluminium|2.0|2.0",
            "2|MT.Au|gold|3.0|3.0",
            "3|MT.Ag|silver|3.0|3.0",
            "4|MT.Pt|platinum|2.0|2.0",
            "5|MT.TinAlloy|tin_alloy|3.0|3.0",
            "6|MT.Invar|invar|4.0|4.0",
            "7|MT.Electrum|electrum|3.0|3.0",
            "8|MT.Brass|brass|2.5|2.5",
            "9|MT.Bronze|bronze|7.0|7.0",
            "10|MT.Steel|steel|6.0|6.0",
            "11|MT.StainlessSteel|stainless_steel|5.0|5.0",
            "12|MT.Ti|titanium|9.0|9.0",
            "13|MT.Cr|chromium|4.0|4.0",
            "14|MT.TungstenSteel|tungstensteel|12.5|12.5",
            "15|MT.Ir|iridium|15.0|15.0",
            "16|MT.Bi|bismuth|4.0|4.0",
            "17|MT.TungstenCarbide|tungsten_carbide|12.5|12.5",
            "18|MT.HSLA|hsla_steel|6.0|6.0",
            "19|MT.SteelGalvanized|steel_galvanized|6.0|6.0",
            "20|MT.GildedIron|gilded_iron|6.0|6.0",
            "21|MT.Co|cobalt|4.0|4.0",
            "22|MT.Ni|nickel|4.0|4.0",
            "23|MT.Ge|germanium|4.0|4.0",
            "24|MT.MeteoricSteel|meteoric_steel|8.0|8.0",
            "25|MT.Knightmetal|knightmetal|7.0|7.0",
            "26|ANY.W|tungsten|10.0|10.0",
            "27|MT.Thaumium|thaumium|9.0|9.0",
            "28|MT.VoidMetal|void_metal|30.0|30.0",
            "29|MT.Os|osmium_elemental|9.0|9.0",
            "30|MT.Desh|desh|15.0|15.0",
            "31|MT.DuraniumAlloy|duranium|20.0|20.0",
            "32|MT.TritaniumAlloy|tritanium|30.0|30.0",
            "33|MT.Ad|adamantium|100.0|100.0",
            "34|MT.Bedrock_HSLA_Alloy|bedrock_hsla_alloy|100.0|100.0",
            "35|MT.Draconium|draconium|50.0|50.0",
            "36|MT.DraconiumAwakened|draconium_awakened|100.0|100.0",
            "37|MT.Constantan|constantan|4.0|4.0",
            "38|MT.Ardite|ardite|2.0|2.0",
            "39|MT.Manyullyn|manyullyn|4.0|4.0",
            "40|MT.Manasteel|manasteel|9.0|9.0",
            "41|MT.ElvenElementium|elven_elementium|30.0|30.0",
            "42|MT.Terrasteel|terrasteel|15.0|15.0",
            "43|MT.Meteorite|meteorite|7.0|7.0",
            "44|MT.Syrmorite|syrmorite|4.0|4.0",
            "45|MT.Octine|octine|8.0|8.0",
            "46|MT.Mn|manganese|6.0|6.0",
            "47|MT.Sb|antimony|4.0|4.0",
            "48|MT.Ultimet|ultimet|12.5|12.5",
            "49|MT.Mo|molybdenum|6.0|6.0",
            "50|MT.Infinity|infinity|100.0|100.0",
            "51|MT.Netherite|netherite|10.0|10.0",
            "52|MT.TungstenAlloy|hsla_tungsten_alloy|8.0|8.0",
            "53|MT.Efrine|efrine|8.0|8.0",
            "54|MT.Lumium|lumium|2.0|2.0",
            "55|MT.DeshAlloy|workers_alloy|15.0|15.0",
            "56|MT.BismuthBronze|bismuth_bronze|8.0|8.0",
            "57|MT.ArsenicCopper|arsenic_copper|7.5|7.5",
            "58|MT.ArsenicBronze|arsenic_bronze|8.0|8.0",
            "59|MT.Pd|palladium|15.0|15.0",
        };
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json"))
            .getAsJsonObject().getAsJsonArray("machineDefinitions");
        var actual = new java.util.HashMap<Integer, JsonObject>();
        for (var raw : rows) {
            var row = raw.getAsJsonObject();
            if (Set.of(132, 133, 138).contains(row.get("sourceLine").getAsInt())) {
                assertTrue(actual.put(row.get("legacyId").getAsInt(), row) == null, "duplicate Chest/Locker source id");
            }
        }
        assertEquals(180, actual.size());
        for (String line : expected) {
            String[] fields = line.split("\\|"); int offset = Integer.parseInt(fields[0]);
            for (int base : new int[]{0, 500, 7300}) {
                var row = actual.get(base + offset); assertTrue(row != null, line);
                assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? (base == 0 ? "0177" : base == 500 ? "500178" : "7300183") : Integer.toString(base + offset)), row.get("modernBlockId").getAsString());
                assertEquals(fields[1], row.get("materialExpression").getAsString());
                assertEquals("gt6modern:" + fields[2], row.get("materialId").getAsString());
                assertEquals(base == 500 ? Float.toString(Float.parseFloat(fields[3]) / 2) : fields[3], row.get("hardness").getAsString());
                assertEquals(base == 500 ? Float.toString(Float.parseFloat(fields[4]) / 2) : fields[4], row.get("resistance").getAsString());
                assertEquals("storage_item", row.get("family").getAsString());
                assertEquals(base == 0 ? 132 : base == 500 ? 133 : 138, row.get("sourceLine").getAsInt());
                assertEquals(base != 7300 ? "MultiTileEntityChest" : "MultiTileEntityLocker", row.get("legacyClass").getAsString());
                assertEquals(base == 0 ? "metalchest" : base == 500 ? "woodchest" : "", row.get("texture").getAsString());
                assertEquals(base != 7300 ? 32745 : 32751, row.get("creativeTabId").getAsInt());
                assertEquals(base == 500 ? "aMat.contains(TD.Properties.UNBURNABLE)?0:100" : "", row.get("flammability").getAsString());
                assertFalse(row.get("hidden").getAsBoolean());
            }
        }
    }

    @Test void drawerAndStandardMassExpandExactlyTheSameSixtyMaterialCallsWithoutLogistics() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject()
            .getAsJsonArray("machineDefinitions");
        var targets = new java.util.HashMap<Integer, JsonObject>();
        var metalChests = new java.util.HashMap<Integer, JsonObject>();
        int logistics = 0;
        for (var value : rows) {
            var row = value.getAsJsonObject(); int line = row.get("sourceLine").getAsInt();
            if (line == 140 || line == 141) assertTrue(targets.put(row.get("legacyId").getAsInt(), row) == null);
            if (line == 132) metalChests.put(row.get("legacyId").getAsInt(), row);
            if (line == 142) {
                logistics++;
                assertEquals("gt6modern:machine/storage_item/6200187", row.get("modernBlockId").getAsString());
            }
        }
        assertEquals(120, targets.size()); assertEquals(60, metalChests.size()); assertEquals(1, logistics);
        java.util.List<String> calls;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            calls = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root),
                "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java"), java.nio.charset.StandardCharsets.UTF_8)
                    .lines().toList().subList(185, 245);
        }
        Set<Integer> offsets = new HashSet<>();
        for (String call : calls) {
            String[] args = call.substring(call.indexOf('(') + 1, call.lastIndexOf(')')).split(",");
            int offset = Integer.parseInt(args[6].trim()); assertTrue(offsets.add(offset));
            var chest = metalChests.get(offset); assertTrue(chest != null);
            for (int base : new int[]{4000, 6000}) {
                var row = targets.get(base + offset); assertTrue(row != null, call);
                String id = "gt6modern:machine/storage_item/" + (offset == 0 ? (base == 4000 ? "4000185" : "6000186") : Integer.toString(base + offset));
                assertEquals(id, row.get("modernBlockId").getAsString());
                assertEquals(args[5].trim(), row.get("materialExpression").getAsString(), id);
                assertEquals(chest.get("materialId"), row.get("materialId"), id);
                assertEquals(Float.toString(Float.parseFloat(args[7].trim().replace("F", ""))), row.get("hardness").getAsString(), id);
                assertEquals(Float.toString(Float.parseFloat(args[8].trim().replace("F", ""))), row.get("resistance").getAsString(), id);
                assertEquals("storage_item", row.get("family").getAsString(), id);
                assertEquals(base == 4000 ? 140 : 141, row.get("sourceLine").getAsInt(), id);
                assertEquals(base == 4000 ? "MultiTileEntityDrawerQuad" : "MultiTileEntityMassStorageStandard", row.get("legacyClass").getAsString(), id);
                assertEquals(32751, row.get("creativeTabId").getAsInt(), id);
                assertEquals("", row.get("flammability").getAsString(), id);
                assertEquals(0, row.get("capacity").getAsLong(), "The million default belongs to the runtime, not invented source NBT: " + id);
                assertFalse(row.get("hidden").getAsBoolean(), id);
            }
        }
        assertEquals(java.util.stream.IntStream.range(0, 60).boxed().collect(java.util.stream.Collectors.toSet()), offsets);
    }

    @Test void hoppersExpandExactlySixtyMaterialsWithoutChangingSourceStrength() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var generated = LegacyMachineCatalogGenerator.generate(root);
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject()
            .getAsJsonArray("machineDefinitions");
        var targets = new java.util.HashMap<Integer, JsonObject>();
        var metalChests = new java.util.HashMap<Integer, JsonObject>();
        int logistics = 0;
        for (var value : rows) {
            var row = value.getAsJsonObject(); int line = row.get("sourceLine").getAsInt();
            if (line == 145 || line == 146) assertTrue(targets.put(row.get("legacyId").getAsInt(), row) == null);
            if (line == 132) metalChests.put(row.get("legacyId").getAsInt(), row);
            if (line == 142) {
                logistics++;
                assertEquals("gt6modern:machine/storage_item/6200187", row.get("modernBlockId").getAsString());
            }
        }
        assertEquals(120, targets.size()); assertEquals(60, metalChests.size()); assertEquals(1, logistics);
        java.util.List<String> calls;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            calls = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root),
                "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java"), java.nio.charset.StandardCharsets.UTF_8)
                    .lines().toList().subList(185, 245);
        }
        Set<Integer> offsets = new HashSet<>();
        for (String call : calls) {
            String[] args = call.substring(call.indexOf('(') + 1, call.lastIndexOf(')')).split(",");
            int offset = Integer.parseInt(args[6].trim()); assertTrue(offsets.add(offset));
            var chest = metalChests.get(offset); assertTrue(chest != null);
            for (int base : new int[]{8000, 8200}) {
                var row = targets.get(base + offset); assertTrue(row != null, call);
                String id = "gt6modern:machine/storage_item/" + (offset == 0 ? (base == 8000 ? "8000190" : "8200191") : Integer.toString(base + offset));
                assertEquals(id, row.get("modernBlockId").getAsString());
                assertEquals(args[5].trim(), row.get("materialExpression").getAsString(), id);
                assertEquals(chest.get("materialId"), row.get("materialId"), id);
                assertEquals(Float.toString(Float.parseFloat(args[7].trim().replace("F", ""))), row.get("hardness").getAsString(), id);
                assertEquals(Float.toString(Float.parseFloat(args[8].trim().replace("F", ""))), row.get("resistance").getAsString(), id);
                assertEquals("storage_item", row.get("family").getAsString(), id);
                assertEquals(base == 8000 ? 145 : 146, row.get("sourceLine").getAsInt(), id);
                assertEquals(base == 8000 ? "MultiTileEntityHopper" : "MultiTileEntityQueueHopper", row.get("legacyClass").getAsString(), id);
                assertEquals(8010, row.get("creativeTabId").getAsInt(), id);
                assertEquals("", row.get("flammability").getAsString(), id);
                assertEquals(0, row.get("capacity").getAsLong(), "Slot count is a source profile, not a tank capacity: " + id);
                assertFalse(row.get("hidden").getAsBoolean(), id);
            }
        }
        assertEquals(java.util.stream.IntStream.range(0, 60).boxed().collect(java.util.stream.Collectors.toSet()), offsets);
    }

    @Test
    void nativeWoodRowsHaveExactSourceIndicesAndNeverAliasForeignBeech() throws IOException {
        var generated = LegacyMachineCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var rows = JsonParser.parseString(generated.files().get("migration/generated/machine-catalog.json")).getAsJsonObject()
            .getAsJsonArray("machineDefinitions");
        var byId = new java.util.HashMap<String, JsonObject>();
        for (var value : rows) { var row = value.getAsJsonObject(); byId.put(row.get("modernBlockId").getAsString(), row); }
        int[] indices = {6,7,37,38,39,97,98,99,54,55,62,63,100,101,102,103,239};
        for (int index : indices) for (boolean shelf : new boolean[]{true,false}) {
            int legacy = shelf ? (index < 100 ? 7000+index : index < 200 ? 7900+index-100 : 7800+index-200) : 8700+index;
            String id = "gt6modern:machine/storage_item/" + (shelf && index == 100 ? "7900227" : Integer.toString(legacy));
            var row = byId.get(id); assertTrue(row != null, id);
            assertEquals(legacy, row.get("legacyId").getAsInt());
            assertEquals(shelf ? (index < 100 ? 181 : index < 200 ? 182 : 183) : 184, row.get("sourceLine").getAsInt());
            assertEquals("", row.get("materialId").getAsString()); assertEquals("", row.get("materialExpression").getAsString());
            assertEquals(shelf ? "2.0" : "0.5", row.get("hardness").getAsString()); assertEquals("2.0", row.get("resistance").getAsString());
            assertEquals("150", row.get("flammability").getAsString()); assertFalse(row.get("hidden").getAsBoolean());
        }
        assertFalse(byId.containsKey("gt6modern:machine/storage_item/7900"));
        assertEquals(7800, byId.get("gt6modern:machine/storage_item/7800228").get("legacyId").getAsInt());
    }

}
