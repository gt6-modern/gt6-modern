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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Builds the fail-closed T128 semantic coverage ledger from human-reviewed resolutions. */
public final class SemanticCoverageGenerator {
    public static final int SCHEMA_VERSION = 1;
    public static final String APPROVED = "APPROVED_FOR_COVERAGE";
    public static final String UNREVIEWED = "UNREVIEWED";
    public static final String PARTIALLY_MIGRATED = "PARTIALLY_MIGRATED";
    public static final Set<String> TERMINAL_RESOLUTIONS = Set.of(
        "MIGRATED",
        "CANONICAL_ALIAS",
        "MODERN_REPLACEMENT",
        "PHASE_13_COMPAT",
        "DROP_PENDING",
        "INTENTIONAL_DROP"
    );

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private static final Gson COMPACT_GSON = new GsonBuilder()
        .disableHtmlEscaping()
        .create();

    private SemanticCoverageGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot(), cli.resolutions());
        switch (cli.operation()) {
            case "generate" -> {
                generated.writeTo(cli.repoRoot());
                System.out.printf(
                    Locale.ROOT,
                    "Generated T128 semantic coverage ledger (%s).%n",
                    generated.digest()
                );
            }
            case "verify" -> {
                generated.verifyAgainst(cli.repoRoot());
                System.out.printf(
                    Locale.ROOT,
                    "Verified current T128 semantic coverage ledger (%s).%n",
                    generated.digest()
                );
            }
            case "verify-complete" -> {
                generated.verifyAgainst(cli.repoRoot());
                generated.requireComplete();
                System.out.printf(
                    Locale.ROOT,
                    "Verified complete T129 semantic coverage gate (%s).%n",
                    generated.digest()
                );
            }
            default -> throw new IllegalStateException("Unsupported operation: " + cli.operation());
        }
    }

    static GeneratedFiles generate(Path repoRoot, Path resolutionsDirectory) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = loadObject(root.resolve("migration/generated/legacy-inventory.json"));
        String legacyCommit = requiredString(inventory, "legacyCommit");
        JsonObject categories = inventory.getAsJsonObject("categories");
        if (categories == null || categories.size() == 0) {
            throw new IllegalArgumentException("T120 inventory has no categories");
        }

        LinkedHashMap<String, InventoryEntry> inventoryEntries = new LinkedHashMap<>();
        LinkedHashMap<String, Integer> inventoryCategoryCounts = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> category : categories.entrySet()) {
            JsonArray values = category.getValue().getAsJsonArray();
            inventoryCategoryCounts.put(category.getKey(), values.size());
            for (JsonElement value : values) {
                JsonObject entry = value.getAsJsonObject();
                JsonObject source = entry.getAsJsonObject("source");
                InventoryEntry parsed = new InventoryEntry(
                    requiredString(entry, "entryKey"),
                    requiredString(entry, "category"),
                    requiredString(entry, "legacyId"),
                    requiredString(entry, "kind"),
                    requiredString(source, "path"),
                    source.get("line").getAsInt()
                );
                if (!parsed.category().equals(category.getKey())) {
                    throw new IllegalArgumentException("Inventory category mismatch: " + parsed.entryKey());
                }
                if (inventoryEntries.put(parsed.entryKey(), parsed) != null) {
                    throw new IllegalArgumentException("Duplicate T120 entry key: " + parsed.entryKey());
                }
            }
        }

        List<ResolutionBatch> batches = loadBatches(resolutionsDirectory, legacyCommit);
        LinkedHashMap<String, ReviewedResolution> resolutions = new LinkedHashMap<>();
        for (ResolutionBatch batch : batches) {
            for (ReviewedResolution resolution : batch.entries()) {
                InventoryEntry inventoryEntry = inventoryEntries.get(resolution.sourceEntryKey());
                if (inventoryEntry == null) {
                    throw new IllegalArgumentException(
                        "Unknown T120 source key in " + batch.batchId() + ": " + resolution.sourceEntryKey()
                    );
                }
                validateResolution(resolution, inventoryEntries.keySet());
                ReviewedResolution withSource = resolution.withReviewSource(batch.batchId());
                if (resolutions.put(resolution.sourceEntryKey(), withSource) != null) {
                    throw new IllegalArgumentException(
                        "Source key resolved more than once: " + resolution.sourceEntryKey()
                    );
                }
            }
        }

        JsonObject ledger = new JsonObject();
        ledger.addProperty("schemaVersion", SCHEMA_VERSION);
        ledger.addProperty("legacyCommit", legacyCommit);
        ledger.addProperty("inventoryEntryCount", inventoryEntries.size());
        ledger.addProperty("resolutionBatchCount", batches.size());
        JsonArray rows = new JsonArray();
        LinkedHashMap<String, Integer> statusCounts = emptyStatusCounts();
        LinkedHashMap<String, LinkedHashMap<String, Integer>> categoryStatusCounts = new LinkedHashMap<>();
        inventoryCategoryCounts.keySet().forEach(category ->
            categoryStatusCounts.put(category, emptyStatusCounts())
        );
        for (InventoryEntry entry : inventoryEntries.values()) {
            ReviewedResolution resolution = resolutions.get(entry.entryKey());
            String state = resolution == null ? UNREVIEWED : resolution.resolution();
            statusCounts.compute(state, (ignored, count) -> count + 1);
            categoryStatusCounts.get(entry.category()).compute(state, (ignored, count) -> count + 1);

            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", entry.entryKey());
            row.addProperty("category", entry.category());
            row.addProperty("legacyId", entry.legacyId());
            row.addProperty("kind", entry.kind());
            row.addProperty("sourcePath", entry.sourcePath());
            row.addProperty("sourceLine", entry.sourceLine());
            row.addProperty("resolution", state);
            if (resolution != null) {
                row.addProperty("target", resolution.target());
                row.addProperty("decision", resolution.decision());
                row.addProperty("evidence", resolution.evidence());
                row.add("testEvidence", strings(resolution.testEvidence()));
                row.addProperty("reviewSource", resolution.reviewSource());
            }
            rows.add(row);
        }
        ledger.add("entries", rows);

        int terminalCount = TERMINAL_RESOLUTIONS.stream().mapToInt(statusCounts::get).sum();
        int partialCount = statusCounts.get(PARTIALLY_MIGRATED);
        int unreviewedCount = statusCounts.get(UNREVIEWED);
        JsonObject summary = new JsonObject();
        summary.addProperty("schemaVersion", SCHEMA_VERSION);
        summary.addProperty("legacyCommit", legacyCommit);
        summary.addProperty("inventoryEntryCount", inventoryEntries.size());
        summary.addProperty("terminalEntryCount", terminalCount);
        summary.addProperty("partiallyMigratedEntryCount", partialCount);
        summary.addProperty("unreviewedEntryCount", unreviewedCount);
        summary.addProperty("pendingEntryCount", partialCount + unreviewedCount);
        summary.addProperty("complete", partialCount == 0 && unreviewedCount == 0);
        summary.addProperty(
            "coverageBasisPoints",
            inventoryEntries.isEmpty() ? 0 : (int) ((long) terminalCount * 10_000 / inventoryEntries.size())
        );
        summary.addProperty(
            "reviewedBasisPoints",
            inventoryEntries.isEmpty()
                ? 0
                : (int) ((long) (terminalCount + partialCount) * 10_000 / inventoryEntries.size())
        );
        summary.add("resolutionCounts", counts(statusCounts));
        JsonObject categorySummary = new JsonObject();
        for (String category : inventoryCategoryCounts.keySet()) {
            JsonObject item = new JsonObject();
            item.addProperty("inventory", inventoryCategoryCounts.get(category));
            int resolved = TERMINAL_RESOLUTIONS.stream()
                .mapToInt(categoryStatusCounts.get(category)::get)
                .sum();
            item.addProperty("terminal", resolved);
            item.addProperty("partiallyMigrated", categoryStatusCounts.get(category).get(PARTIALLY_MIGRATED));
            item.addProperty("unreviewed", categoryStatusCounts.get(category).get(UNREVIEWED));
            item.add("resolutionCounts", counts(categoryStatusCounts.get(category)));
            categorySummary.add(category, item);
        }
        summary.add("categories", categorySummary);
        summary.addProperty(
            "gate",
            "T129 requires zero UNREVIEWED entries and evidence-backed terminal resolutions"
        );

        LinkedHashMap<String, String> files = new LinkedHashMap<>();
        files.put("migration/generated/semantic-coverage-ledger.json", compactJson(ledger));
        files.put("migration/generated/semantic-coverage-summary.json", json(summary));
        return new GeneratedFiles(files, terminalCount, partialCount, unreviewedCount);
    }

    private static List<ResolutionBatch> loadBatches(Path directory, String legacyCommit)
        throws IOException {
        Path root = directory.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("Missing semantic resolution directory: " + root);
        }
        List<Path> files;
        try (Stream<Path> stream = Files.list(root)) {
            files = stream.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                .toList();
        }
        List<ResolutionBatch> batches = new ArrayList<>();
        Set<String> batchIds = new HashSet<>();
        for (Path file : files) {
            JsonObject object = loadObject(file);
            if (object.get("schemaVersion").getAsInt() != SCHEMA_VERSION) {
                throw new IllegalArgumentException("Unsupported resolution schema: " + file);
            }
            String batchId = requiredString(object, "batchId");
            if (!batchIds.add(batchId)) {
                throw new IllegalArgumentException("Duplicate resolution batch ID: " + batchId);
            }
            if (!requiredString(object, "legacyCommit").equals(legacyCommit)) {
                throw new IllegalArgumentException("Resolution/inventory commit mismatch: " + batchId);
            }
            if (!requiredString(object, "reviewStatus").equals(APPROVED)) {
                throw new IllegalArgumentException("Resolution batch is not approved: " + batchId);
            }
            JsonArray values = object.getAsJsonArray("entries");
            if (values == null || values.isEmpty()) {
                throw new IllegalArgumentException("Resolution batch is empty: " + batchId);
            }
            List<ReviewedResolution> entries = new ArrayList<>();
            for (JsonElement value : values) {
                JsonObject entry = value.getAsJsonObject();
                entries.add(new ReviewedResolution(
                    requiredString(entry, "sourceEntryKey"),
                    requiredString(entry, "resolution"),
                    optionalString(entry, "target"),
                    optionalString(entry, "decision"),
                    optionalString(entry, "evidence"),
                    stringList(entry, "testEvidence"),
                    ""
                ));
            }
            batches.add(new ResolutionBatch(batchId, List.copyOf(entries)));
        }
        return List.copyOf(batches);
    }

    private static void validateResolution(ReviewedResolution resolution, Set<String> inventoryKeys) {
        if (!TERMINAL_RESOLUTIONS.contains(resolution.resolution())
                && !resolution.resolution().equals(PARTIALLY_MIGRATED)) {
            throw new IllegalArgumentException(
                "Non-terminal/unknown resolution for " + resolution.sourceEntryKey()
                    + ": " + resolution.resolution()
            );
        }
        if (resolution.evidence().isBlank()) {
            throw new IllegalArgumentException("Missing evidence: " + resolution.sourceEntryKey());
        }
        switch (resolution.resolution()) {
            case PARTIALLY_MIGRATED -> {
                requireTarget(resolution);
                requireTests(resolution);
            }
            case "MIGRATED" -> {
                requireTarget(resolution);
                requireTests(resolution);
            }
            case "CANONICAL_ALIAS" -> {
                requireTarget(resolution);
                if (!inventoryKeys.contains(resolution.target())) {
                    throw new IllegalArgumentException(
                        "Canonical alias target is not a T120 entry: " + resolution.sourceEntryKey()
                    );
                }
            }
            case "MODERN_REPLACEMENT" -> {
                requireTarget(resolution);
                requireDecision(resolution);
                requireTests(resolution);
            }
            case "PHASE_13_COMPAT", "DROP_PENDING", "INTENTIONAL_DROP" -> requireDecision(resolution);
            default -> throw new IllegalStateException("Unreachable resolution state");
        }
    }

    private static void requireTarget(ReviewedResolution resolution) {
        if (resolution.target().isBlank()) {
            throw new IllegalArgumentException("Missing target: " + resolution.sourceEntryKey());
        }
    }

    private static void requireDecision(ReviewedResolution resolution) {
        if (resolution.decision().isBlank()) {
            throw new IllegalArgumentException("Missing decision: " + resolution.sourceEntryKey());
        }
    }

    private static void requireTests(ReviewedResolution resolution) {
        if (resolution.testEvidence().isEmpty()
                || resolution.testEvidence().stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Missing test evidence: " + resolution.sourceEntryKey());
        }
    }

    private static LinkedHashMap<String, Integer> emptyStatusCounts() {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        counts.put(UNREVIEWED, 0);
        counts.put(PARTIALLY_MIGRATED, 0);
        TERMINAL_RESOLUTIONS.stream().sorted().forEach(status -> counts.put(status, 0));
        return counts;
    }

    private static JsonObject counts(Map<String, Integer> values) {
        JsonObject result = new JsonObject();
        values.forEach(result::addProperty);
        return result;
    }

    private static JsonArray strings(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static JsonObject loadObject(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Missing JSON file: " + file);
        }
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing string field: " + key);
        }
        String value = object.get(key).getAsString();
        if (value.isBlank()) {
            throw new IllegalArgumentException("Blank string field: " + key);
        }
        return value;
    }

    private static String optionalString(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsString() : "";
    }

    private static List<String> stringList(JsonObject object, String key) {
        if (!object.has(key)) {
            return List.of();
        }
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (JsonElement value : object.getAsJsonArray(key)) {
            values.add(value.getAsString());
        }
        return List.copyOf(values);
    }

    private static String json(JsonObject object) {
        return GSON.toJson(object) + "\n";
    }

    private static String compactJson(JsonObject object) {
        return COMPACT_GSON.toJson(object) + "\n";
    }

    private static String digest(Map<String, String> files) {
        StringBuilder joined = new StringBuilder();
        files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
            joined.append(entry.getKey()).append('\0').append(entry.getValue()).append('\0')
        );
        try {
            byte[] value = MessageDigest.getInstance("SHA-256")
                .digest(joined.toString().getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(value);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    record InventoryEntry(
        String entryKey,
        String category,
        String legacyId,
        String kind,
        String sourcePath,
        int sourceLine
    ) {
    }

    record ReviewedResolution(
        String sourceEntryKey,
        String resolution,
        String target,
        String decision,
        String evidence,
        List<String> testEvidence,
        String reviewSource
    ) {
        ReviewedResolution withReviewSource(String source) {
            return new ReviewedResolution(
                sourceEntryKey,
                resolution,
                target,
                decision,
                evidence,
                testEvidence,
                source
            );
        }
    }

    record ResolutionBatch(String batchId, List<ReviewedResolution> entries) {
    }

    public record GeneratedFiles(
        Map<String, String> files,
        int terminalCount,
        int partialCount,
        int unreviewedCount
    ) {
        public GeneratedFiles {
            files = Map.copyOf(files);
        }

        public void writeTo(Path repoRoot) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path output = repoRoot.resolve(file.getKey());
                Files.createDirectories(output.getParent());
                Files.writeString(output, file.getValue(), StandardCharsets.UTF_8);
            }
        }

        public void verifyAgainst(Path repoRoot) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path output = repoRoot.resolve(file.getKey());
                if (!Files.isRegularFile(output)) {
                    throw new IllegalStateException("Missing generated coverage file: " + output);
                }
                if (!Files.readString(output, StandardCharsets.UTF_8).equals(file.getValue())) {
                    throw new IllegalStateException(
                        "Stale generated coverage file: " + output
                            + " (run :migration-tools:generateSemanticCoverage)"
                    );
                }
            }
        }

        public void requireComplete() {
            if (partialCount != 0 || unreviewedCount != 0) {
                throw new IllegalStateException(
                    "T129 coverage is incomplete: " + terminalCount + " terminal, "
                        + partialCount + " PARTIALLY_MIGRATED, "
                        + unreviewedCount + " UNREVIEWED"
                );
            }
        }

        public String digest() {
            return SemanticCoverageGenerator.digest(files);
        }
    }

    private record Cli(String operation, Path repoRoot, Path resolutions) {
        private static Cli parse(String[] args) {
            if (args.length < 1 || !Set.of("generate", "verify", "verify-complete").contains(args[0])) {
                throw new IllegalArgumentException(
                    "Usage: generate|verify|verify-complete --repo-root PATH --resolutions PATH"
                );
            }
            Map<String, String> values = new HashMap<>();
            for (int index = 1; index < args.length; index += 2) {
                if (index + 1 >= args.length || !args[index].startsWith("--")) {
                    throw new IllegalArgumentException("Malformed argument list");
                }
                if (values.put(args[index], args[index + 1]) != null) {
                    throw new IllegalArgumentException("Duplicate option: " + args[index]);
                }
            }
            Set<String> expected = Set.of("--repo-root", "--resolutions");
            if (!values.keySet().equals(expected)) {
                throw new IllegalArgumentException("Expected options " + expected + ", got " + values.keySet());
            }
            return new Cli(
                args[0],
                Path.of(values.get("--repo-root")),
                Path.of(values.get("--resolutions"))
            );
        }
    }
}
