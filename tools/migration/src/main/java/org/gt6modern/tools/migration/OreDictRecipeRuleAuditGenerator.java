// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Deterministic T128 audit of the recipe registrations inside
 * {@code Loader_Recipes_OreDict.java}.
 *
 * <p>The pinned loader does not declare 74 standalone recipes. Its 74 T120
 * candidates are call sites inside 16 OreDict registration listeners. Each
 * listener expands once per concrete registered stack and some listeners add
 * further water-family, optional-item, configuration, metadata or item-owner
 * gates. This generator records that rule boundary without pretending that a
 * static list of the call sites is the legacy expansion.</p>
 *
 * <p>No runtime recipe is emitted here. D086 requires legacy-expansion parity
 * before a listener rule can become a terminal migration. The generated T128
 * audit therefore leaves every source key {@code UNREVIEWED} and makes the
 * zero-ready-subset result explicit. A resolution batch is not emitted:
 * blocker evidence alone is not a proven migrated slice.</p>
 */
public final class OreDictRecipeRuleAuditGenerator {
    static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";
    static final String CATALOG_SOURCE_PATH = "legacy-reference/" + SOURCE_PATH;
    static final String EXPECTED_SOURCE_SHA256 =
        "b56a2e24bff741edb1b029cccb00bf8ce9b5a7c194110723d20831b7ebef76c5";
    static final String AUDIT_PATH =
        "migration/generated/t128-recipes-oredict-rule-audit.json";
    static final String PLANNED_RESOLUTION_PATH =
        "migration/resolutions/023-t128-recipes-oredict.json";

    static final String DYNAMIC_BUCKET = "listener-rule-expansion-pending";
    static final String LOOP_BUCKET = "listener-water-expansion-pending";
    static final String MULTI_INPUT_BUCKET = "multi-input-extraction-pending";

    private static final Gson GSON = new GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create();

    private OreDictRecipeRuleAuditGenerator() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !args[1].equals("--repo-root")) {
            throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
        }
        Path root = Path.of(args[2]).toAbsolutePath().normalize();
        GeneratedFiles generated = generate(root);
        switch (args[0]) {
            case "generate" -> generated.writeTo(root);
            case "verify" -> generated.verifyAgainst(root);
            default -> throw new IllegalArgumentException("Unknown operation: " + args[0]);
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = loadObject(root.resolve("migration/generated/legacy-inventory.json"));
        String legacyCommit = requiredString(inventory, "legacyCommit");
        List<SourceEntry> entries = sourceEntries(inventory);
        Map<Integer, String> catalogReasons = catalogReasons(root);
        List<RuleSpec> rules = rules();
        Map<Integer, RuleSpec> rulesByLine = validateSurface(entries, catalogReasons, rules);

        JsonObject audit = renderAudit(legacyCommit, entries, catalogReasons, rules);
        Map<String, String> files = new LinkedHashMap<>();
        files.put(
            AUDIT_PATH,
            GSON.toJson(renderEntryBuckets(audit, entries, catalogReasons, rulesByLine)) + "\n"
        );
        return new GeneratedFiles(files);
    }

    private static List<SourceEntry> sourceEntries(JsonObject inventory) {
        JsonObject categories = inventory.getAsJsonObject("categories");
        if (categories == null || !categories.has("recipes")) {
            throw new IllegalArgumentException("T120 inventory has no recipes category");
        }
        List<SourceEntry> entries = new ArrayList<>();
        for (JsonElement element : categories.getAsJsonArray("recipes")) {
            JsonObject item = element.getAsJsonObject();
            JsonObject source = item.getAsJsonObject("source");
            if (!requiredString(source, "path").equals(SOURCE_PATH)) {
                continue;
            }
            SourceEntry entry = new SourceEntry(
                requiredString(item, "entryKey"),
                source.get("line").getAsInt(),
                requiredString(source, "fileSha256"),
                requiredString(source, "evidence")
            );
            if (!entry.fileSha256().equals(EXPECTED_SOURCE_SHA256)) {
                throw new IllegalArgumentException(
                    "Pinned OreDict loader SHA drift at line " + entry.line()
                );
            }
            if (!entry.evidence().contains("aEvent.mStack")) {
                throw new IllegalArgumentException(
                    "Recipe call no longer exposes the listener event stack at line " + entry.line()
                );
            }
            entries.add(entry);
        }
        entries.sort(java.util.Comparator.comparingInt(SourceEntry::line));
        if (entries.size() != 74) {
            throw new IllegalArgumentException(
                "Expected 74 pinned OreDict recipe keys, found " + entries.size()
            );
        }
        return List.copyOf(entries);
    }

    private static Map<Integer, String> catalogReasons(Path root) throws IOException {
        JsonObject catalog = loadObject(root.resolve("migration/generated/recipe-catalog.json"));
        Map<Integer, String> reasons = new TreeMap<>();
        Set<Integer> multiInputLines = new TreeSet<>();
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            JsonObject source = call.getAsJsonObject("source");
            if (!requiredString(source, "path").equals(CATALOG_SOURCE_PATH)) {
                continue;
            }
            int line = source.get("line").getAsInt();
            if (requiredString(call, "method").equals("addRecipeX")) multiInputLines.add(line);
            if (!requiredString(call, "status").equals("unresolved")) {
                throw new IllegalArgumentException(
                    "OreDict listener call unexpectedly became statically resolved at line " + line
                );
            }
            String previous = reasons.put(line, requiredString(call, "unresolvedReason"));
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate recipe-catalog line " + line);
            }
        }
        if (!multiInputLines.equals(Set.of(107, 108, 116, 117))) {
            throw new IllegalArgumentException("Unexpected pinned OreDict addRecipeX lines: " + multiInputLines);
        }
        if (reasons.size() != 74) {
            throw new IllegalArgumentException(
                "Expected 74 cataloged OreDict calls, found " + reasons.size()
            );
        }
        return Map.copyOf(reasons);
    }

    private static Map<Integer, RuleSpec> validateSurface(
        List<SourceEntry> entries,
        Map<Integer, String> catalogReasons,
        List<RuleSpec> rules
    ) {
        Map<Integer, RuleSpec> byLine = new TreeMap<>();
        for (RuleSpec rule : rules) {
            for (int line : rule.lines()) {
                if (byLine.put(line, rule) != null) {
                    throw new IllegalArgumentException("Rule audit duplicates line " + line);
                }
            }
        }
        Set<Integer> inventoryLines = new TreeSet<>();
        entries.forEach(entry -> inventoryLines.add(entry.line()));
        if (!byLine.keySet().equals(inventoryLines)) {
            throw new IllegalArgumentException(
                "Rule audit does not exactly partition the 74 source lines"
            );
        }

        Set<Integer> missingFromCatalog = new TreeSet<>(inventoryLines);
        missingFromCatalog.removeAll(catalogReasons.keySet());
        if (!missingFromCatalog.isEmpty() || !inventoryLines.equals(catalogReasons.keySet())) {
            throw new IllegalArgumentException(
                "Unexpected no-catalog extraction surface: " + missingFromCatalog
            );
        }
        for (SourceEntry entry : entries) {
            String reason = catalogReasons.get(entry.line());
            if (reason == null) {
                if (!entry.evidence().contains("addRecipeX")) {
                    throw new IllegalArgumentException(
                        "Non-addRecipeX call missing from recipe catalog at line " + entry.line()
                    );
                }
            } else if (!reason.equals("dynamic-argument") && !reason.equals("loop-context")) {
                throw new IllegalArgumentException(
                    "Unexpected catalog reason at line " + entry.line() + ": " + reason
                );
            }
        }
        long dynamicCount = catalogReasons.values().stream()
            .filter("dynamic-argument"::equals)
            .count();
        long loopCount = catalogReasons.values().stream().filter("loop-context"::equals).count();
        if (dynamicCount != 67 || loopCount != 7) {
            throw new IllegalArgumentException(
                "Expected catalog split 67 dynamic + 7 loop, found "
                    + dynamicCount + " + " + loopCount
            );
        }
        return Map.copyOf(byLine);
    }

    private static JsonObject renderAudit(
        String legacyCommit,
        List<SourceEntry> entries,
        Map<Integer, String> catalogReasons,
        List<RuleSpec> rules
    ) {
        JsonObject audit = new JsonObject();
        audit.addProperty("schemaVersion", 1);
        audit.addProperty("batchId", "T128-RCP-SRC-OREDICT");
        audit.addProperty("legacyCommit", legacyCommit);
        audit.addProperty("sourcePath", SOURCE_PATH);
        audit.addProperty("sourceFileSha256", EXPECTED_SOURCE_SHA256);
        audit.addProperty("sourceEntryCount", entries.size());
        audit.addProperty("listenerRuleCount", rules.size());
        audit.addProperty("catalogCallCount", catalogReasons.size());
        audit.addProperty("noCatalogExtractionCount", entries.size() - catalogReasons.size());
        audit.addProperty("runtimeRecipeCount", 0);
        audit.addProperty("readySourceEntryCount", 0);
        audit.addProperty("legacyExpansionParity", "NOT_ESTABLISHED");
        audit.addProperty("resolutionBatchEmitted", false);
        audit.addProperty("plannedResolutionBatch", PLANNED_RESOLUTION_PATH);
        audit.addProperty(
            "boundary",
            "Each rule expands once per concrete OreDict registration event. The registered "
                + "aEvent.mStack, listener order, duplicate registrations and all rule guards "
                + "remain semantic inputs; the 74 call sites are not a static recipe expansion."
        );
        audit.addProperty(
            "outcome",
            "No current-main runtime subset is ready: ProcessingRecipe item inputs and outputs "
                + "are MaterialFormVariant-only, while this surface requires arbitrary registered "
                + "item/tag identities and several raw vanilla/standalone outputs. D086 parity "
                + "proof is absent, so every source key remains non-terminal."
        );

        JsonObject catalogCounts = new JsonObject();
        catalogCounts.addProperty("dynamic-argument", 67);
        catalogCounts.addProperty("loop-context", 7);
        catalogCounts.addProperty("not-extracted-addRecipeX", 0);
        audit.add("catalogClassificationCounts", catalogCounts);

        JsonArray ruleArray = new JsonArray();
        for (RuleSpec rule : rules) {
            JsonObject item = new JsonObject();
            item.addProperty("ruleId", rule.id());
            item.addProperty("trigger", rule.trigger());
            item.add("sourceLines", ints(rule.lines()));
            item.addProperty("sourceEntryCount", rule.lines().size());
            item.addProperty(
                "expansionBoundary",
                "one application per matching OreDict registration; concrete aEvent.mStack retained"
            );
            item.add("guards", strings(rule.guards()));
            item.add("blockers", strings(rule.blockers()));
            ruleArray.add(item);
        }
        audit.add("rules", ruleArray);
        return audit;
    }

    private static JsonObject renderEntryBuckets(
        JsonObject audit,
        List<SourceEntry> entries,
        Map<Integer, String> catalogReasons,
        Map<Integer, RuleSpec> rulesByLine
    ) {
        JsonArray bucketEntries = new JsonArray();
        for (SourceEntry entry : entries) {
            RuleSpec rule = rulesByLine.get(entry.line());
            String catalogReason = catalogReasons.get(entry.line());
            String bucket;
            String catalogClassification;
            if (catalogReason == null) {
                bucket = MULTI_INPUT_BUCKET;
                catalogClassification = "not-extracted-addRecipeX";
            } else if (catalogReason.equals("loop-context")) {
                bucket = LOOP_BUCKET;
                catalogClassification = catalogReason;
            } else {
                bucket = DYNAMIC_BUCKET;
                catalogClassification = catalogReason;
            }

            JsonObject item = new JsonObject();
            item.addProperty("sourceEntryKey", entry.entryKey());
            item.addProperty("sourceLine", entry.line());
            item.addProperty("ruleId", rule.id());
            item.addProperty("bucket", bucket);
            item.addProperty("catalogClassification", catalogClassification);
            item.addProperty("ledgerResolution", "UNREVIEWED");
            item.addProperty("readiness", "BLOCKED_NO_PARITY");
            item.addProperty(
                "evidence",
                entry.evidence()
            );
            bucketEntries.add(item);
        }
        audit.add("entries", bucketEntries);
        return audit;
    }

    private static List<RuleSpec> rules() {
        return List.of(
            rule(
                "white-lens-engraving",
                "DYE_OREDICTS_LENS[DYE_INDEX_White]",
                List.of(75, 76, 77, 78),
                List.of("zero-count registered lens remains a non-consumed template"),
                List.of("arbitrary registered lens identity", "module and fallback item outputs")
            ),
            rule(
                "obsidian-block-processing",
                "OP.blockSolid.dat(MT.Obsidian)",
                List.of(81, 82, 84),
                List.of("Railcraft/HBM output fallback", "Twilight Forest giant-pick existence"),
                List.of("listener input expansion", "optional output identity", "chance outputs")
            ),
            rule(
                "nether-brick-processing",
                "stoneNetherBrick",
                List.of(87, 88),
                List.of(),
                List.of("arbitrary registered stone identity", "vanilla item outputs")
            ),
            rule(
                "netherrack-rock-processing",
                "stoneNetherrack",
                List.of(91, 92),
                List.of(),
                List.of("arbitrary registered stone identity", "listener expansion parity")
            ),
            rule(
                "endstone-rock-processing",
                "stoneEndstone",
                List.of(95, 96),
                List.of(),
                List.of("arbitrary registered stone identity", "listener expansion parity")
            ),
            rule(
                "fur-slicing",
                "OD.craftingFur",
                List.of(99),
                List.of("flat slicer shape is a zero-count template"),
                List.of("arbitrary fur identity", "template/raw item recipe representation")
            ),
            rule(
                "tar-processing",
                "OD.itemTar",
                List.of(103, 105, 107, 108),
                List.of("ST.ingredable", "FL.waters(250, 200) family"),
                List.of("listener input expansion", "water family", "ST.array multi-inputs")
            ),
            rule(
                "generic-slime-processing",
                "OD.slimeball",
                List.of(113, 114, 116, 117, 119, 124, 125, 126, 127, 128),
                List.of(
                    "itemTar and non-ingredient rejection",
                    "owner and slime subtype early return",
                    "FL.waters(250, 200) family"
                ),
                List.of("listener input expansion", "water family", "raw/foreign item outputs")
            ),
            rule(
                "blue-slime-processing",
                "OD.slimeballBlue",
                List.of(132, 133, 134, 135, 136),
                List.of("FL.waters(250, 200) family", "fluid fallback to green slime"),
                List.of("listener input expansion", "water family", "foreign drying output")
            ),
            rule(
                "pink-slime-processing",
                "OD.slimeballPink",
                List.of(141, 142, 143, 144, 145),
                List.of("FL.waters(250, 200) family", "fluid fallback to green slime"),
                List.of("listener input expansion", "water family", "foreign drying output")
            ),
            rule(
                "swet-slime-processing",
                "OD.slimeballSwet",
                List.of(150, 151, 152, 153, 154),
                List.of("FL.waters(250, 200) family"),
                List.of("listener input expansion", "water family", "foreign drying output")
            ),
            rule(
                "animal-slime-processing",
                "OD.slimeballAnimal",
                List.of(159, 160),
                List.of("FL.waters(250, 200) family"),
                List.of("listener input expansion", "water family")
            ),
            rule(
                "raw-jellyfish-processing",
                "foodJellyfishraw",
                List.of(163, 164, 165),
                List.of("9000/7000 basis-point item-output chances"),
                List.of("arbitrary food identity", "raw vanilla item output")
            ),
            rule(
                "rubber-log-squeezing",
                "OD.logRubber",
                List.of(177),
                List.of("Resin_Rubber existence", "IC2/GT resin output fallback"),
                List.of("listener input expansion", "optional fluid/item identities")
            ),
            rule(
                "log-processing",
                "OD.logWood + OD.logRubber",
                List.of(185, 186, 189, 190, 191, 204, 205),
                List.of(
                    "wood2charcoalsmelting configuration",
                    "BlocksGT.Log1 exclusion",
                    "WoodDictionary ignored-registration set",
                    "rubber/non-rubber material branch",
                    "FL.waters(1000) family",
                    "runtime metadata and crafting-result lookup outside T120 recipe calls"
                ),
                List.of("listener input expansion", "water family", "dynamic wood/material outputs")
            ),
            rule(
                "plank-processing",
                "OD.plankSkyroot + OD.plankWeedwood + OD.plankWood",
                List.of(237, 238, 242, 243, 244, 245, 246, 247, 248, 253, 254, 257, 258, 259, 260, 261, 262, 263),
                List.of(
                    "WoodDictionary ignored-registration set",
                    "Magic Cookies polished-plank existence",
                    "Immersive Engineering/GT treated-plank fallback"
                ),
                List.of(
                    "listener input expansion",
                    "circuit selectors",
                    "vanilla and optional standalone outputs"
                )
            )
        );
    }

    private static RuleSpec rule(
        String id,
        String trigger,
        List<Integer> lines,
        List<String> guards,
        List<String> blockers
    ) {
        return new RuleSpec(id, trigger, List.copyOf(lines), List.copyOf(guards), List.copyOf(blockers));
    }

    private static JsonArray ints(List<Integer> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static JsonArray strings(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static JsonObject loadObject(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Missing required input: " + path);
        }
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing string field " + key);
        }
        String value = object.get(key).getAsString();
        if (value.isBlank()) {
            throw new IllegalArgumentException("Blank string field " + key);
        }
        return value;
    }

    record SourceEntry(String entryKey, int line, String fileSha256, String evidence) {
    }

    record RuleSpec(
        String id,
        String trigger,
        List<Integer> lines,
        List<String> guards,
        List<String> blockers
    ) {
    }

    record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(files));
        }

        void writeTo(Path repoRoot) throws IOException {
            requireNoBlockerOnlyResolution(repoRoot);
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = repoRoot.resolve(file.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
            }
        }

        void verifyAgainst(Path repoRoot) throws IOException {
            requireNoBlockerOnlyResolution(repoRoot);
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = repoRoot.resolve(file.getKey());
                if (!Files.isRegularFile(target)) {
                    throw new IllegalStateException("Missing tracked audit file: " + target);
                }
                String tracked = Files.readString(target, StandardCharsets.UTF_8);
                if (!tracked.equals(file.getValue())) {
                    throw new IllegalStateException(
                        "Stale tracked audit file (rerun generator): " + target
                    );
                }
            }
        }

        private static void requireNoBlockerOnlyResolution(Path repoRoot) {
            Path resolution = repoRoot.resolve(PLANNED_RESOLUTION_PATH);
            if (Files.exists(resolution)) {
                throw new IllegalStateException(
                    "Blocker audit has zero runtime/proven keys; resolution 023 must remain absent: "
                        + resolution
                );
            }
        }
    }
}
