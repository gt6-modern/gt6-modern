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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.LegacyShape;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.PrefixConversion;

/**
 * D086 parity prover for the 64 pinned crafting-handler registrations.
 *
 * <p>This deliberately uses two inputs: the executable core rule catalog and
 * an independent oracle parsed from the pinned legacy source plus the tracked
 * raw form/variant catalog. A static transcription therefore cannot pass by
 * merely agreeing with itself.
 */
public final class HandlerRecipeRuleAuditGenerator {
    static final String OUTPUT = "migration/generated/handler-recipe-rule-audit.json";
    static final String REVIEWED_BATCH = "migration/reviewed/batch-014-handler-rules.json";
    private static final String INVENTORY = "migration/generated/legacy-inventory.json";
    private static final String FORM_CATALOG = "migration/generated/form-item-block-catalog.json";
    private static final Pattern ONE = Pattern.compile(
        "AdvancedCrafting1ToY\\(\\s*(\\w+)\\s*,\\s*(\\w+)\\s*,\\s*(\\d+)\\s*,\\s*F\\s*\\)"
    );
    private static final Pattern MANY = Pattern.compile(
        "AdvancedCraftingXToY\\(\\s*(\\w+)\\s*,\\s*(\\d+)\\s*,\\s*(\\w+)\\s*,\\s*(\\d+)\\s*,\\s*F\\s*\\)"
    );
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private HandlerRecipeRuleAuditGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        String generated = generate(cli.repoRoot(), cli.legacyRoot(), cli.legacyCommit());
        Path output = cli.repoRoot().resolve(OUTPUT);
        if (cli.operation().equals("generate")) {
            Files.createDirectories(output.getParent());
            Files.writeString(output, generated, StandardCharsets.UTF_8);
        } else {
            if (!Files.exists(output) || !Files.readString(output, StandardCharsets.UTF_8).equals(generated)) {
                throw new IllegalStateException("Stale tracked handler-rule audit: " + output);
            }
        }
    }

    static String generate(Path repoRoot, Path legacyRoot, String legacyCommit) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        Path legacy = legacyRoot.toAbsolutePath().normalize();
        JsonObject inventory = readObject(root.resolve(INVENTORY));
        JsonObject rawCatalog = readObject(root.resolve(FORM_CATALOG));
        JsonObject reviewed = readObject(root.resolve(REVIEWED_BATCH));
        require(legacyCommit.equals(inventory.get("legacyCommit").getAsString()), "inventory pin differs");
        require(legacyCommit.equals(reviewed.get("legacyCommit").getAsString()), "reviewed batch pin differs");

        Path sourceFile = legacy.resolve(HandlerCraftingRuleCatalog.LEGACY_SOURCE);
        List<String> sourceLines = Files.readAllLines(sourceFile, StandardCharsets.UTF_8);
        // D165 / issue #355: the fingerprint pins the git blob content at the
        // pinned legacy commit (same contract as every committed ledger), not
        // the working-tree bytes; the line-based parse above stays on the
        // working tree because readAllLines is line-ending agnostic.
        String sourceSha;
        try (LegacyGitBlobDigests blobDigests = LegacyGitBlobDigests.open(legacy)) {
            sourceSha = blobDigests.sha256(legacyCommit, HandlerCraftingRuleCatalog.LEGACY_SOURCE);
        }
        List<InventoryEntry> entries = inventoryEntries(inventory, sourceSha);
        Map<Integer, InventoryEntry> inventoryByLine = uniqueByLine(entries);

        List<MaterialFormConversionRule> rules = HandlerCraftingRuleCatalog.rules();
        require(rules.size() == 64, "expected 64 rules, got " + rules.size());
        require(rules.stream().map(MaterialFormConversionRule::legacySourceLine).collect(java.util.stream.Collectors.toSet())
            .equals(inventoryByLine.keySet()), "rule source lines differ from inventory");

        Map<String, String> legacyFormPaths = legacyFormPaths(rawCatalog);
        Map<String, Set<String>> rawVariants = rawVariants(rawCatalog);
        CompleteContentCatalog coreCatalog = CompleteContentCatalog.loadDefault();
        Set<Integer> reviewedLines = validateReviewedBatch(reviewed, inventoryByLine);
        Set<Integer> runtimeLines = HandlerCraftingRuleCatalog.runtimeRules().stream()
            .map(MaterialFormConversionRule::legacySourceLine)
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        require(reviewedLines.equals(runtimeLines), "reviewed handlerRules differ from runtime rule catalog");

        JsonArray reportRules = new JsonArray();
        List<String> allExpandedRows = new ArrayList<>();
        int prefixMappings = 0;
        int expandedRecipes = 0;
        for (MaterialFormConversionRule rule : rules) {
            String sourceLine = sourceLines.get(rule.legacySourceLine() - 1).trim();
            List<PrefixConversion> oraclePrefixes = oraclePrefixes(rule, sourceLine, sourceLines, legacyFormPaths, rawCatalog);
            List<PrefixConversion> actualPrefixes = rule.resolvePrefixConversions(coreCatalog);
            require(actualPrefixes.equals(oraclePrefixes), "prefix parity differs at legacy line " + rule.legacySourceLine());

            List<String> oracleRows = expandOracle(rule, oraclePrefixes, rawVariants);
            List<String> actualRows = rule.expand(coreCatalog).stream().map(expanded -> row(
                expanded.sourceLine(), expanded.materialId().toString(), expanded.inputForm(),
                expanded.inputCount(), expanded.outputForm(), expanded.outputCount()
            )).sorted().toList();
            require(actualRows.equals(oracleRows), "material-set expansion differs at legacy line " + rule.legacySourceLine());

            prefixMappings += actualPrefixes.size();
            expandedRecipes += actualRows.size();
            allExpandedRows.addAll(actualRows);
            JsonObject item = new JsonObject();
            item.addProperty("sourceEntryKey", inventoryByLine.get(rule.legacySourceLine()).key());
            item.addProperty("sourceLine", rule.legacySourceLine());
            item.addProperty("ruleId", rule.id());
            item.addProperty("legacyShape", rule.legacyShape().name());
            item.addProperty("prefixMappingCount", actualPrefixes.size());
            item.addProperty("expandedRecipeCount", actualRows.size());
            item.addProperty("expansionSha256", digestRows(actualRows));
            item.addProperty("runtimeStatus", runtimeLines.contains(rule.legacySourceLine())
                ? "MIGRATED_RUNTIME" : "AUDIT_ONLY_UNREVIEWED");
            item.addProperty("legacyEvidence", sourceLine);
            reportRules.add(item);
        }
        allExpandedRows.sort(String::compareTo);

        JsonObject output = new JsonObject();
        output.addProperty("schemaVersion", 1);
        output.addProperty("taskId", "T128-RCP-SRC-HANDLERS");
        output.addProperty("decision", "D086");
        output.addProperty("legacyCommit", legacyCommit);
        output.addProperty("legacySourcePath", HandlerCraftingRuleCatalog.LEGACY_SOURCE);
        output.addProperty("legacySourceSha256", sourceSha);
        output.addProperty("sourceEntryCount", entries.size());
        output.addProperty("ruleCount", rules.size());
        output.addProperty("runtimeRuleCount", runtimeLines.size());
        output.addProperty("auditOnlyRuleCount", rules.size() - runtimeLines.size());
        output.addProperty("prefixMappingCount", prefixMappings);
        output.addProperty("expandedRecipeCount", expandedRecipes);
        output.addProperty("expansionSha256", digestRows(allExpandedRows));
        output.addProperty("materialSetPolicy", "REGISTERED_INPUT_AND_OUTPUT");
        output.addProperty("reviewedBatch", REVIEWED_BATCH);
        output.addProperty("runtimeRecipe", "gt6modern:handler_material_conversion");

        JsonObject blocker = new JsonObject();
        blocker.addProperty("legacyShape", "ADVANCED_CRAFTING_1_TO_Y");
        blocker.addProperty("legacyEmptySlotModuloSelector", "NOT_MODELED");
        blocker.addProperty("runtimeRegistration", "ABSENT");
        blocker.addProperty("terminalEligible", false);
        blocker.addProperty("reason", "Legacy AdvancedCrafting1ToY uses empty-slot modulo disambiguation; prefix/material expansion alone is not runtime parity.");
        JsonArray blockedLines = new JsonArray();
        rules.stream().filter(rule -> !runtimeLines.contains(rule.legacySourceLine()))
            .map(MaterialFormConversionRule::legacySourceLine).forEach(blockedLines::add);
        blocker.add("sourceLines", blockedLines);
        output.add("auditOnlyBlocker", blocker);
        output.add("rules", reportRules);
        return GSON.toJson(output) + "\n";
    }

    private static List<InventoryEntry> inventoryEntries(JsonObject inventory, String sourceSha) {
        List<InventoryEntry> result = new ArrayList<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            if (!HandlerCraftingRuleCatalog.LEGACY_SOURCE.equals(source.get("path").getAsString())) {
                continue;
            }
            require("UNREVIEWED".equals(entry.get("reviewState").getAsString()), "inventory baseline is not UNREVIEWED");
            require(sourceSha.equals(source.get("fileSha256").getAsString()), "inventory source hash differs");
            result.add(new InventoryEntry(entry.get("entryKey").getAsString(), source.get("line").getAsInt()));
        }
        result.sort(Comparator.comparingInt(InventoryEntry::line));
        require(result.size() == 64, "expected 64 pinned inventory entries, got " + result.size());
        return List.copyOf(result);
    }

    private static Map<Integer, InventoryEntry> uniqueByLine(List<InventoryEntry> entries) {
        Map<Integer, InventoryEntry> byLine = new TreeMap<>();
        entries.forEach(entry -> require(byLine.put(entry.line(), entry) == null, "duplicate inventory line " + entry.line()));
        return Map.copyOf(byLine);
    }

    private static Set<Integer> validateReviewedBatch(JsonObject reviewed, Map<Integer, InventoryEntry> inventory) {
        require(reviewed.get("schemaVersion").getAsInt() == 1, "reviewed schema differs");
        require("batch-014-handler-rules".equals(reviewed.get("batchId").getAsString()), "reviewed batch id differs");
        require("handler-rules".equals(reviewed.get("kind").getAsString()), "reviewed batch kind differs");
        require("APPROVED_FOR_GENERATION".equals(reviewed.get("reviewStatus").getAsString()), "reviewed status differs");
        require("gt6modern:handler_material_conversion".equals(reviewed.get("runtimeRecipe").getAsString()),
            "reviewed runtime recipe differs");
        Set<Integer> lines = new TreeSet<>();
        Set<String> keys = new LinkedHashSet<>();
        for (JsonElement element : reviewed.getAsJsonArray("handlerRules")) {
            JsonObject item = element.getAsJsonObject();
            int line = item.get("sourceLine").getAsInt();
            String key = item.get("sourceEntryKey").getAsString();
            require(inventory.containsKey(line), "reviewed line not in inventory: " + line);
            require(inventory.get(line).key().equals(key), "reviewed key/line mismatch at " + line);
            require(lines.add(line), "duplicate reviewed line " + line);
            require(keys.add(key), "duplicate reviewed key " + key);
        }
        require(lines.size() == HandlerCraftingRuleCatalog.runtimeRules().size(),
            "reviewed runtime rule count differs from executable catalog");
        return Set.copyOf(lines);
    }

    private static Map<String, String> legacyFormPaths(JsonObject catalog) {
        Map<String, String> result = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("forms")) {
            JsonObject form = element.getAsJsonObject();
            if (form.get("active").getAsBoolean()) {
                result.put(form.get("legacyId").getAsString(), form.get("modernPath").getAsString());
            }
        }
        return Map.copyOf(result);
    }

    private static Map<String, Set<String>> rawVariants(JsonObject catalog) {
        Map<String, Set<String>> result = new TreeMap<>();
        for (JsonElement element : catalog.getAsJsonArray("materialFormVariants")) {
            JsonObject item = element.getAsJsonObject();
            Set<String> forms = new TreeSet<>();
            item.getAsJsonArray("formPaths").forEach(form -> forms.add(form.getAsString()));
            result.put(item.get("materialId").getAsString(), Set.copyOf(forms));
        }
        return Map.copyOf(result);
    }

    private static List<PrefixConversion> oraclePrefixes(
        MaterialFormConversionRule rule,
        String sourceLine,
        List<String> sourceLines,
        Map<String, String> legacyPaths,
        JsonObject rawCatalog
    ) {
        if (rule.legacySourceLine() <= 612) {
            Matcher matcher = (rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y ? ONE : MANY).matcher(sourceLine);
            require(matcher.find(), "cannot parse legacy rule at line " + rule.legacySourceLine());
            PrefixConversion parsed;
            if (rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y) {
                parsed = new PrefixConversion(path(legacyPaths, matcher.group(1)), 1,
                    path(legacyPaths, matcher.group(2)), Integer.parseInt(matcher.group(3)));
            } else {
                parsed = new PrefixConversion(path(legacyPaths, matcher.group(1)), Integer.parseInt(matcher.group(2)),
                    path(legacyPaths, matcher.group(3)), Integer.parseInt(matcher.group(4)));
            }
            return List.of(parsed);
        }
        if (rule.legacySourceLine() == 615 || rule.legacySourceLine() == 616) {
            String tag = rule.legacySourceLine() == 615 ? "STANDARD_ORE" : "DENSE_ORE";
            int outputCount = rule.legacySourceLine() == 615 ? 1 : 2;
            require(sourceLines.get(613).contains("tPrefix != OP.oreRaw"), "legacy oreRaw exclusion changed");
            require(sourceLine.contains("contains(" + tag) && sourceLine.contains("AdvancedCrafting1ToY(tPrefix, oreRaw, " + outputCount),
                "legacy tagged-prefix rule changed at line " + rule.legacySourceLine());
            List<PrefixConversion> result = new ArrayList<>();
            for (JsonElement element : rawCatalog.getAsJsonArray("forms")) {
                JsonObject form = element.getAsJsonObject();
                if (!form.get("active").getAsBoolean() || "oreRaw".equals(form.get("legacyId").getAsString())) {
                    continue;
                }
                boolean tagged = false;
                for (JsonElement tagElement : form.getAsJsonArray("tags")) {
                    tagged |= tag.equals(tagElement.getAsString());
                }
                if (tagged) {
                    result.add(new PrefixConversion(form.get("modernPath").getAsString(), 1, "ore_raw", outputCount));
                }
            }
            return sortedPrefixes(result);
        }
        require(rule.legacySourceLine() == 624 || rule.legacySourceLine() == 625, "unexpected dynamic rule line");
        require(sourceLines.get(618).contains("tBig <= 16") && sourceLines.get(618).contains("tBig % tSmall == 0"),
            "legacy wire loop bounds changed");
        require(sourceLines.get(619).contains("tBig/tSmall"), "legacy wire ratio changed");
        if (rule.legacySourceLine() == 624) {
            require(sourceLines.get(622).contains("tAmount < 10"), "legacy wire packing bound changed");
        }
        List<PrefixConversion> result = new ArrayList<>();
        for (int big = 1; big <= 16; big++) {
            for (int small = 1; small < big; small++) {
                if (big % small != 0) {
                    continue;
                }
                int ratio = big / small;
                String smallForm = "wire_gt" + String.format(java.util.Locale.ROOT, "%02d", small);
                String bigForm = "wire_gt" + String.format(java.util.Locale.ROOT, "%02d", big);
                if (rule.legacySourceLine() == 624 && ratio < 10) {
                    result.add(new PrefixConversion(smallForm, ratio, bigForm, 1));
                } else if (rule.legacySourceLine() == 625) {
                    result.add(new PrefixConversion(bigForm, 1, smallForm, ratio));
                }
            }
        }
        return sortedPrefixes(result);
    }

    private static List<PrefixConversion> sortedPrefixes(List<PrefixConversion> prefixes) {
        return prefixes.stream().sorted(Comparator.comparing(PrefixConversion::inputForm)
            .thenComparingInt(PrefixConversion::inputCount).thenComparing(PrefixConversion::outputForm)
            .thenComparingInt(PrefixConversion::outputCount)).toList();
    }

    private static List<String> expandOracle(
        MaterialFormConversionRule rule,
        List<PrefixConversion> prefixes,
        Map<String, Set<String>> rawVariants
    ) {
        List<String> rows = new ArrayList<>();
        prefixes.forEach(prefix -> rawVariants.forEach((material, forms) -> {
            if (forms.contains(prefix.inputForm()) && forms.contains(prefix.outputForm())) {
                rows.add(row(rule.legacySourceLine(), material, prefix.inputForm(), prefix.inputCount(),
                    prefix.outputForm(), prefix.outputCount()));
            }
        }));
        rows.sort(String::compareTo);
        return List.copyOf(rows);
    }

    private static String row(int line, String material, String input, int inputCount, String output, int outputCount) {
        return line + "|" + material + "|" + input + "|" + inputCount + "|" + output + "|" + outputCount;
    }

    private static String path(Map<String, String> legacyPaths, String legacyId) {
        String path = legacyPaths.get(legacyId);
        if (path == null) {
            throw new IllegalStateException("No active modern form for legacy prefix " + legacyId);
        }
        return path;
    }

    private static JsonObject readObject(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String digestRows(List<String> rows) {
        return sha256(String.join("\n", rows).getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private record InventoryEntry(String key, int line) {
    }

    private record Cli(String operation, Path repoRoot, Path legacyRoot, String legacyCommit) {
        static Cli parse(String[] args) {
            if (args.length != 7 || !(args[0].equals("generate") || args[0].equals("verify"))) {
                throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH --legacy-root PATH --legacy-commit SHA");
            }
            Map<String, String> options = new LinkedHashMap<>();
            for (int index = 1; index < args.length; index += 2) {
                options.put(args[index], args[index + 1]);
            }
            return new Cli(args[0], Path.of(required(options, "--repo-root")),
                Path.of(required(options, "--legacy-root")), required(options, "--legacy-commit"));
        }

        private static String required(Map<String, String> options, String key) {
            String value = options.get(key);
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Missing " + key);
            }
            return value;
        }
    }
}
