// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.localization;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Converts a reviewed subset of a legacy GT6 language file into modern JSON. */
public final class LegacyLocalizationImporter {
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyLocalizationImporter() {
    }

    public static void main(String[] args) throws Exception {
        Map<String, Path> options = parseArguments(args);
        Path input = required(options, "input");
        LegacyKeyMapping mapping = LegacyKeyMapping.load(required(options, "mapping"));
        verifyPinnedInput(input, mapping);

        MigrationResult result;
        try (Reader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8)) {
            result = migrate(
                new LegacyLangParser().parse(reader),
                mapping,
                loadCatalog(required(options, "catalog"))
            );
        }
        writeJson(required(options, "output"), result.catalog());
        writeJson(required(options, "report"), result.report());
    }

    public static MigrationResult migrate(
        List<LegacyLangEntry> entries,
        LegacyKeyMapping mapping,
        Map<String, String> canonicalCatalog
    ) {
        Map<String, List<LegacyLangEntry>> byLegacyKey = new TreeMap<>();
        for (LegacyLangEntry entry : entries) {
            byLegacyKey.computeIfAbsent(entry.normalizedKey(), ignored -> new ArrayList<>())
                .add(entry);
        }

        Set<String> ambiguousKeys = new TreeSet<>();
        Map<String, String> ambiguityReasons = new TreeMap<>();
        Map<String, Set<String>> targetSources = new TreeMap<>();
        for (Map.Entry<String, List<LegacyLangEntry>> group : byLegacyKey.entrySet()) {
            String legacyKey = group.getKey();
            List<String> targets = mapping.mappings().get(legacyKey);
            if (targets != null && targets.size() > 1) {
                ambiguousKeys.add(legacyKey);
                ambiguityReasons.put(legacyKey, "mapping_has_multiple_targets");
            }
            if (group.getValue().stream().map(LegacyLangEntry::value).distinct().count() > 1) {
                ambiguousKeys.add(legacyKey);
                ambiguityReasons.put(legacyKey, "duplicate_values_disagree");
            }
            if (targets != null && targets.size() == 1
                    && canonicalCatalog.containsKey(targets.getFirst())) {
                targetSources.computeIfAbsent(targets.getFirst(), ignored -> new TreeSet<>())
                    .add(legacyKey);
            }
        }
        for (Map.Entry<String, Set<String>> target : targetSources.entrySet()) {
            if (target.getValue().size() > 1) {
                for (String legacyKey : target.getValue()) {
                    ambiguousKeys.add(legacyKey);
                    ambiguityReasons.put(legacyKey, "multiple_legacy_keys_share_modern_target");
                }
            }
        }

        Map<String, String> imported = new TreeMap<>();
        Map<LegacyLangEntry, String> classifications = new LinkedHashMap<>();
        List<JsonObject> exactImports = new ArrayList<>();
        for (Map.Entry<String, List<LegacyLangEntry>> group : byLegacyKey.entrySet()) {
            String legacyKey = group.getKey();
            List<LegacyLangEntry> occurrences = group.getValue();
            List<String> targets = mapping.mappings().get(legacyKey);

            if (mapping.obsolete().contains(legacyKey)) {
                occurrences.forEach(entry -> classifications.put(entry, "obsolete"));
                continue;
            }
            if (targets == null || targets.isEmpty()
                    || (targets.size() == 1 && !canonicalCatalog.containsKey(targets.getFirst()))) {
                occurrences.forEach(entry -> classifications.put(entry, "no_modern_target"));
                continue;
            }
            if (ambiguousKeys.contains(legacyKey) || targets.size() != 1) {
                occurrences.forEach(entry -> classifications.put(entry, "ambiguous"));
                continue;
            }

            LegacyLangEntry selected = occurrences.getFirst();
            String modernKey = targets.getFirst();
            imported.put(modernKey, selected.value());
            classifications.put(selected, "imported");
            for (int index = 1; index < occurrences.size(); index++) {
                classifications.put(occurrences.get(index), "duplicate");
            }

            JsonObject exactImport = new JsonObject();
            exactImport.addProperty("legacy_key", legacyKey);
            exactImport.addProperty("modern_key", modernKey);
            exactImport.addProperty("source_line", selected.line());
            exactImport.addProperty("value_sha256", sha256(selected.value()));
            exactImports.add(exactImport);
        }

        Set<String> missingModern = new TreeSet<>(canonicalCatalog.keySet());
        missingModern.removeAll(imported.keySet());

        JsonObject catalog = new JsonObject();
        imported.forEach(catalog::addProperty);

        JsonObject report = new JsonObject();
        report.addProperty("schema", 1);
        report.add("source", mapping.sourceCopy());
        report.add("distribution", mapping.distributionCopy());
        report.add("summary", summary(entries, classifications, imported, missingModern));
        report.add("exact_imports", objectArray(exactImports));
        report.add("remapped_keys", remappedKeys(exactImports));
        report.add("duplicates", duplicates(byLegacyKey));
        report.add("ambiguous_keys", ambiguous(ambiguousKeys, ambiguityReasons, mapping));
        report.add("obsolete_keys", classifiedKeys(classifications, "obsolete"));
        report.add("modern_keys_lacking_translation", stringArray(missingModern));
        report.add(
            "legacy_translations_without_modern_target",
            classifiedKeys(classifications, "no_modern_target")
        );
        report.add("input_entries", inputEntries(entries, classifications, mapping));
        return new MigrationResult(catalog, report);
    }

    private static JsonObject summary(
        List<LegacyLangEntry> entries,
        Map<LegacyLangEntry, String> classifications,
        Map<String, String> imported,
        Set<String> missingModern
    ) {
        JsonObject summary = new JsonObject();
        summary.addProperty("input_entries", entries.size());
        summary.addProperty("imported_modern_keys", imported.size());
        summary.addProperty("modern_keys_lacking_translation", missingModern.size());
        Map<String, Integer> counts = new TreeMap<>();
        classifications.values().forEach(
            classification -> counts.merge(classification, 1, Integer::sum)
        );
        JsonObject classificationCounts = new JsonObject();
        counts.forEach(classificationCounts::addProperty);
        summary.add("input_classifications", classificationCounts);
        return summary;
    }

    private static JsonArray remappedKeys(List<JsonObject> exactImports) {
        JsonArray remapped = new JsonArray();
        exactImports.stream()
            .sorted((left, right) -> left.get("legacy_key").getAsString().compareTo(
                right.get("legacy_key").getAsString()
            ))
            .forEach(exact -> {
                JsonObject item = new JsonObject();
                item.addProperty("legacy_key", exact.get("legacy_key").getAsString());
                item.addProperty("modern_key", exact.get("modern_key").getAsString());
                remapped.add(item);
            });
        return remapped;
    }

    private static JsonArray duplicates(Map<String, List<LegacyLangEntry>> byLegacyKey) {
        JsonArray duplicates = new JsonArray();
        byLegacyKey.forEach((legacyKey, occurrences) -> {
            if (occurrences.size() < 2) {
                return;
            }
            JsonObject duplicate = new JsonObject();
            duplicate.addProperty("legacy_key", legacyKey);
            JsonArray lines = new JsonArray();
            JsonArray valueHashes = new JsonArray();
            occurrences.forEach(entry -> {
                lines.add(entry.line());
                valueHashes.add(sha256(entry.value()));
            });
            duplicate.add("source_lines", lines);
            duplicate.add("value_sha256", valueHashes);
            duplicates.add(duplicate);
        });
        return duplicates;
    }

    private static JsonArray ambiguous(
        Set<String> keys,
        Map<String, String> reasons,
        LegacyKeyMapping mapping
    ) {
        JsonArray ambiguous = new JsonArray();
        for (String key : keys) {
            JsonObject item = new JsonObject();
            item.addProperty("legacy_key", key);
            item.addProperty("reason", reasons.getOrDefault(key, "ambiguous"));
            item.add("modern_targets", stringArray(mapping.mappings().getOrDefault(key, List.of())));
            ambiguous.add(item);
        }
        return ambiguous;
    }

    private static JsonArray classifiedKeys(
        Map<LegacyLangEntry, String> classifications,
        String wanted
    ) {
        Set<String> keys = new TreeSet<>();
        classifications.forEach((entry, classification) -> {
            if (classification.equals(wanted)) {
                keys.add(entry.normalizedKey());
            }
        });
        return stringArray(keys);
    }

    private static JsonArray inputEntries(
        List<LegacyLangEntry> entries,
        Map<LegacyLangEntry, String> classifications,
        LegacyKeyMapping mapping
    ) {
        JsonArray inputEntries = new JsonArray();
        entries.stream()
            .sorted((left, right) -> Integer.compare(left.line(), right.line()))
            .forEach(entry -> {
                JsonObject item = new JsonObject();
                item.addProperty("source_line", entry.line());
                item.addProperty("raw_key", entry.rawKey());
                item.addProperty("normalized_key", entry.normalizedKey());
                item.addProperty("classification", classifications.get(entry));
                item.addProperty("value_sha256", sha256(entry.value()));
                item.add(
                    "modern_targets",
                    stringArray(mapping.mappings().getOrDefault(entry.normalizedKey(), List.of()))
                );
                inputEntries.add(item);
            });
        return inputEntries;
    }

    private static JsonArray objectArray(List<JsonObject> values) {
        JsonArray array = new JsonArray();
        values.stream()
            .sorted((left, right) -> left.get("modern_key").getAsString().compareTo(
                right.get("modern_key").getAsString()
            ))
            .forEach(array::add);
        return array;
    }

    private static JsonArray stringArray(Iterable<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private static Map<String, Path> parseArguments(String[] args) {
        if (args.length % 2 != 0) {
            throw usage("Every option requires a path");
        }
        Set<String> accepted = Set.of("input", "mapping", "catalog", "output", "report");
        Map<String, Path> options = new TreeMap<>();
        for (int index = 0; index < args.length; index += 2) {
            String option = args[index];
            if (!option.startsWith("--") || !accepted.contains(option.substring(2))) {
                throw usage("Unknown option: " + option);
            }
            String key = option.substring(2);
            if (options.putIfAbsent(key, Path.of(args[index + 1])) != null) {
                throw usage("Duplicate option: " + option);
            }
        }
        accepted.forEach(key -> required(options, key));
        return Collections.unmodifiableMap(options);
    }

    private static Path required(Map<String, Path> options, String key) {
        Path value = options.get(key);
        if (value == null) {
            throw usage("Missing --" + key);
        }
        return value;
    }

    private static IllegalArgumentException usage(String problem) {
        return new IllegalArgumentException(
            problem + "\n"
                + "Usage: --input <GregTech.lang> --mapping <mapping.json> "
                + "--catalog <en_us.json> --output <zh_cn.json> --report <report.json>"
        );
    }

    private static Map<String, String> loadCatalog(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            Map<String, String> catalog = new TreeMap<>();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (!entry.getValue().isJsonPrimitive()
                        || !entry.getValue().getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException(
                        "Canonical catalog values must be strings: " + entry.getKey()
                    );
                }
                catalog.put(entry.getKey(), entry.getValue().getAsString());
            }
            return Collections.unmodifiableMap(catalog);
        }
    }

    /**
     * Gate the local input file against the pinned upstream source hash.
     *
     * <p>Contract (D165, issue #355): {@code mapping.source().sha256} must be
     * the SHA-256 of the source repository's pinned revision blob content (the
     * same value a {@code git cat-file blob} of that revision yields), never a
     * working-tree checkout digest. The local {@code input} is an externally
     * fetched byte-exact copy of that blob (e.g. a raw download), so this
     * comparison rejects any locally re-encoded copy, including one whose line
     * endings were rewritten by a CRLF checkout or editor.</p>
     */
    private static void verifyPinnedInput(Path input, LegacyKeyMapping mapping) throws IOException {
        JsonElement expectedElement = mapping.source().get("sha256");
        if (expectedElement == null) {
            return;
        }
        String expected = expectedElement.getAsString().toLowerCase();
        String actual = sha256(Files.readAllBytes(input));
        if (!expected.equals(actual)) {
            throw new IllegalArgumentException(
                "Legacy input SHA-256 does not match the pinned source revision's git blob"
                    + " (blob contract, D165); expected="
                    + expected + ", actual=" + actual
            );
        }
    }

    private static void writeJson(Path path, JsonElement value) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, GSON.toJson(value) + "\n", StandardCharsets.UTF_8);
    }

    private static String sha256(String value) {
        return sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by Java", exception);
        }
    }

    public record MigrationResult(JsonObject catalog, JsonObject report) {
        public MigrationResult {
            catalog = catalog.deepCopy();
            report = report.deepCopy();
        }
    }
}
