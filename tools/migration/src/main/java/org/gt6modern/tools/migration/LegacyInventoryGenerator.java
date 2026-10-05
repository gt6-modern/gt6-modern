// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Produces deterministic, review-required candidates from the pinned GT6 source tree.
 * This is deliberately a syntax inventory rather than a source-to-source port.
 */
public final class LegacyInventoryGenerator {
    public static final int SCHEMA_VERSION = 2;
    public static final String EXTRACTOR_VERSION = "t127b-v4-loader-tool-and-armour-registrations";
    public static final String REVIEW_STATE = "UNREVIEWED";
    public static final String TRUST_NOTICE =
        "Generated candidates are not approved migration definitions; inspect their source evidence.";

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();
    private static final List<String> CATEGORIES = List.of(
        "materials",
        "prefixes_forms",
        "recipes",
        "machines",
        "fluids",
        "covers",
        "worldgen",
        "items",
        "blocks",
        "multitile_registrations",
        "entities",
        "energy_transport",
        "assets"
    );
    private static final Pattern PREFIX = Pattern.compile(
        "\\b([A-Za-z][A-Za-z0-9_]*)\\s*=\\s*(create|unused)\\s*\\(\\s*\"([^\"]+)\""
    );
    private static final Pattern RECIPE_MAP = Pattern.compile(
        "\\b([A-Z][A-Za-z0-9_]*)\\s*=\\s*new\\s+([A-Za-z0-9_]+)[^(]*\\([^\"\\r\\n]*"
            + "\"((?:gt|mc)\\.recipe\\.[^\"]+)\""
    );
    private static final Pattern RECIPE_CALL = Pattern.compile(
        "\\.\\s*(add(?:Fake)?Recipe[A-Za-z0-9_]*)\\s*\\("
    );
    private static final Pattern PUBLIC_CLASS = Pattern.compile(
        "\\bpublic\\s+(abstract\\s+)?class\\s+([A-Za-z][A-Za-z0-9_]*)"
    );
    private static final Pattern FLUID = Pattern.compile(
        "^\\s*,?\\s*([A-Z][A-Za-z0-9_]*)\\s*\\(\\s*\"([^\"]+)\""
    );
    private static final Pattern COVER_REGISTRATION = Pattern.compile(
        "CoverRegistry\\.put\\s*\\("
    );
    private static final Pattern WORLDGEN_REGISTRATION = Pattern.compile(
        "new\\s+(Worldgen[A-Za-z0-9_]+)\\s*\\(\\s*\"([^\"]+)\""
    );
    private static final Pattern PUBLIC_TYPE = Pattern.compile(
        "\\bpublic\\s+(abstract\\s+)?(class|interface|enum)\\s+([A-Za-z][A-Za-z0-9_]*)"
    );
    private static final Pattern ITEM_REGISTRATION = Pattern.compile(
        "\\baddItem\\s*\\(\\s*([^,\\r\\n]+)\\s*,\\s*\"([^\"]+)\""
    );
    private static final Pattern TOOL_REGISTRATION = Pattern.compile(
        "sMetaTool\\.addTool\\s*\\(\\s*ToolsGT\\.([A-Za-z0-9_]+)\\s*,\\s*(?:[A-Z_]+\\s*\\?\\s*\"[^\"]+\"\\s*:\\s*)?\"([^\"]+)\""
    );
    private static final Pattern ARMOUR_REGISTRATION = Pattern.compile(
        "new\\s+ItemArmorBase\\s*\\(\\s*MD\\.GT\\.mID\\s*,\\s*\"([^\"]+)\"\\s*,\\s*\"([^\"]+)\""
    );
    private static final Pattern BLOCK_REGISTRATION = Pattern.compile(
        "new\\s+(Block[A-Za-z0-9_]+)\\s*\\([^\"\\r\\n]*\"(gt\\.block\\.[^\"]+)\""
    );
    private static final Pattern MULTITILE_REGISTRATION = Pattern.compile(
        "\\baRegistry\\.add\\s*\\("
    );

    private LegacyInventoryGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.legacyRoot(), cli.legacyCommit());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.output());
            System.out.printf(
                Locale.ROOT,
                "Generated T120 inventory at %s (%s).%n",
                cli.output(),
                generated.digest()
            );
        } else {
            generated.verifyAgainst(cli.output());
            System.out.printf(
                Locale.ROOT,
                "Verified deterministic T120 inventory at %s (%s).%n",
                cli.output(),
                generated.digest()
            );
        }
    }

    public static GeneratedFiles generate(Path legacyRoot, String legacyCommit) throws IOException {
        Path root = legacyRoot.toAbsolutePath().normalize();
        validateCommit(legacyCommit);
        try (InventoryBuilder builder = new InventoryBuilder(root, legacyCommit)) {
            builder.scanMaterials();
            builder.scanPrefixes();
            builder.scanRecipes();
            builder.scanMachines();
            builder.scanFluids();
            builder.scanCovers();
            builder.scanWorldgen();
            builder.scanItems();
            builder.scanBlocks();
            builder.scanMultiTileRegistrations();
            builder.scanEntities();
            builder.scanEnergyAndTransport();
            builder.scanAssets();
            return builder.finish();
        }
    }

    private static void validateCommit(String commit) {
        if (commit == null || !commit.matches("[0-9a-f]{40}")) {
            throw new IllegalArgumentException("Legacy commit must be a lowercase 40-character SHA-1");
        }
    }

    public record SourceRef(String path, int line, String fileSha256, String evidence) {
    }

    public record Entry(
        String entryKey,
        String category,
        String legacyId,
        String kind,
        String label,
        String confidence,
        String reviewState,
        SourceRef source
    ) {
    }

    public record GeneratedFiles(Map<String, String> files) {
        public GeneratedFiles {
            files = Map.copyOf(files);
        }

        public void writeTo(Path output) throws IOException {
            Files.createDirectories(output);
            for (Map.Entry<String, String> file : files.entrySet()) {
                Files.writeString(
                    output.resolve(file.getKey()),
                    file.getValue(),
                    StandardCharsets.UTF_8
                );
            }
        }

        public void verifyAgainst(Path output) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path expected = output.resolve(file.getKey());
                if (!Files.isRegularFile(expected)) {
                    throw new IllegalStateException("Missing generated inventory file: " + expected);
                }
                String actual = Files.readString(expected, StandardCharsets.UTF_8);
                if (!actual.equals(file.getValue())) {
                    throw new IllegalStateException(
                        "Stale generated inventory file: " + expected
                            + " (run :migration-tools:generateLegacyInventory)"
                    );
                }
            }
        }

        public String digest() {
            StringBuilder joined = new StringBuilder();
            files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                joined.append(entry.getKey()).append('\0').append(entry.getValue()).append('\0')
            );
            return sha256(joined.toString());
        }
    }

    private static final class InventoryBuilder implements AutoCloseable {
        private final Path root;
        private final String legacyCommit;
        private final Map<String, List<Entry>> categories = new LinkedHashMap<>();
        private final Map<Path, String> fileHashes = new HashMap<>();
        private final LegacyGitBlobDigests blobDigests;
        private List<String> pinnedPathsCache;

        private InventoryBuilder(Path root, String legacyCommit) throws IOException {
            this.root = root;
            this.legacyCommit = legacyCommit;
            this.blobDigests = LegacyGitBlobDigests.open(root);
            for (String category : CATEGORIES) {
                categories.put(category, new ArrayList<>());
            }
        }

        @Override
        public void close() {
            blobDigests.close();
        }

        private void scanMaterials() throws IOException {
            Path file = required("src/main/java/gregapi/data/MT.java");
            for (LegacyMaterialParser.ParsedMaterial material
                    : LegacyMaterialParser.parse(pinnedText(relative(file))).materials()) {
                add(
                    "materials",
                    material.legacyId(),
                    "material-call:" + material.factory(),
                    material.oreDictionaryName(),
                    "EXACT_DECLARATION",
                    file,
                    material.line(),
                    material.sourceLine()
                );
            }
        }

        private void scanPrefixes() throws IOException {
            Path file = required("src/main/java/gregapi/data/OP.java");
            scanLines(file, (line, text) -> {
                Matcher matcher = PREFIX.matcher(text);
                while (matcher.find()) {
                    add(
                        "prefixes_forms",
                        matcher.group(3),
                        "prefix-call:" + matcher.group(2),
                        matcher.group(1),
                        "EXACT_SYNTAX",
                        file,
                        line,
                        text
                    );
                }
            });
        }

        private void scanRecipes() throws IOException {
            Path recipeMaps = required("src/main/java/gregapi/data/RM.java");
            scanLines(recipeMaps, (line, text) -> {
                Matcher matcher = RECIPE_MAP.matcher(text);
                while (matcher.find()) {
                    add(
                        "recipes",
                        matcher.group(3),
                        "recipe-map:" + matcher.group(2),
                        matcher.group(1),
                        "EXACT_SYNTAX",
                        recipeMaps,
                        line,
                        text
                    );
                }
            });

            for (Path file : javaFiles("src/main/java/gregtech/loaders", "src/main/java/gregtech/old")) {
                scanLines(file, (line, text) -> {
                    Matcher matcher = RECIPE_CALL.matcher(text);
                    while (matcher.find()) {
                        add(
                            "recipes",
                            relative(file) + ":" + line + ":c" + (matcher.start() + 1)
                                + ":" + matcher.group(1),
                            "recipe-registration-call",
                            matcher.group(1),
                            "HEURISTIC_REVIEW_REQUIRED",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanMachines() throws IOException {
            for (Path file : javaFiles("src/main/java/gregtech/tileentity")) {
                scanLines(file, (line, text) -> {
                    Matcher matcher = PUBLIC_CLASS.matcher(text);
                    while (matcher.find()) {
                        String name = matcher.group(2);
                        if (name.startsWith("MultiTileEntity")) {
                            add(
                                "machines",
                                name,
                                matcher.group(1) == null ? "concrete-class" : "abstract-class",
                                name,
                                "EXACT_SYNTAX",
                                file,
                                line,
                                text
                            );
                        }
                    }
                });
            }
        }

        private void scanFluids() throws IOException {
            Path file = required("src/main/java/gregapi/data/FL.java");
            scanLines(file, (line, text) -> {
                Matcher matcher = FLUID.matcher(text);
                if (matcher.find()) {
                    add(
                        "fluids",
                        matcher.group(2),
                        "fluid-alias",
                        matcher.group(1),
                        "EXACT_SYNTAX",
                        file,
                        line,
                        text
                    );
                }
            });
        }

        private void scanCovers() throws IOException {
            for (Path file : javaFiles("src/main/java/gregapi/cover/covers")) {
                scanLines(file, (line, text) -> {
                    Matcher matcher = PUBLIC_CLASS.matcher(text);
                    while (matcher.find()) {
                        String name = matcher.group(2);
                        if (name.startsWith("Cover") || name.startsWith("AbstractCover")) {
                            add(
                                "covers",
                                name,
                                matcher.group(1) == null ? "cover-class" : "abstract-cover-class",
                                name,
                                "EXACT_SYNTAX",
                                file,
                                line,
                                text
                            );
                        }
                    }
                });
            }
            for (Path file : javaFiles("src/main/java/gregtech/loaders")) {
                scanLines(file, (line, text) -> {
                    if (COVER_REGISTRATION.matcher(text).find()) {
                        add(
                            "covers",
                            relative(file) + ":" + line,
                            "cover-registration-call",
                            "CoverRegistry.put",
                            "HEURISTIC_REVIEW_REQUIRED",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanWorldgen() throws IOException {
            for (Path file : javaFiles("src/main/java/gregapi/worldgen", "src/main/java/gregtech/worldgen")) {
                scanLines(file, (line, text) -> {
                    Matcher matcher = PUBLIC_CLASS.matcher(text);
                    while (matcher.find()) {
                        String name = matcher.group(2);
                        if (name.startsWith("Worldgen")) {
                            add(
                                "worldgen",
                                name,
                                matcher.group(1) == null ? "worldgen-class" : "abstract-worldgen-class",
                                name,
                                "EXACT_SYNTAX",
                                file,
                                line,
                                text
                            );
                        }
                    }
                });
            }
            for (Path file : javaFiles("src/main/java/gregtech/loaders")) {
                scanLines(file, (line, text) -> {
                    Matcher matcher = WORLDGEN_REGISTRATION.matcher(text);
                    while (matcher.find()) {
                        add(
                            "worldgen",
                            matcher.group(2),
                            "worldgen-registration:" + matcher.group(1),
                            matcher.group(2),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanItems() throws IOException {
            for (Path file : javaFiles("src/main/java/gregtech/items")) {
                scanLines(file, (line, text) -> {
                    Matcher type = PUBLIC_TYPE.matcher(text);
                    while (type.find()) {
                        add(
                            "items",
                            type.group(3),
                            "item-" + type.group(2),
                            type.group(3),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                    Matcher registration = ITEM_REGISTRATION.matcher(text);
                    while (registration.find()) {
                        add(
                            "items",
                            relative(file) + ":" + line + ":" + registration.group(1).strip(),
                            "multi-item-registration",
                            registration.group(2),
                            "HEURISTIC_REVIEW_REQUIRED",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
            for (Path file : javaFiles("src/main/java/gregtech/loaders")) {
                scanLines(file, (line, text) -> {
                    Matcher tool = TOOL_REGISTRATION.matcher(text);
                    while (tool.find()) {
                        add(
                            "items",
                            "ToolsGT." + tool.group(1),
                            "standalone-tool-registration",
                            tool.group(2),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                    Matcher armour = ARMOUR_REGISTRATION.matcher(text);
                    while (armour.find()) {
                        add(
                            "items",
                            armour.group(1),
                            "standalone-armour-registration",
                            armour.group(2),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanBlocks() throws IOException {
            for (Path file : javaFiles("src/main/java/gregtech/blocks")) {
                scanLines(file, (line, text) -> {
                    Matcher type = PUBLIC_TYPE.matcher(text);
                    while (type.find()) {
                        add(
                            "blocks",
                            type.group(3),
                            "block-" + type.group(2),
                            type.group(3),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
            for (Path file : javaFiles("src/main/java/gregtech/loaders")) {
                scanLines(file, (line, text) -> {
                    Matcher registration = BLOCK_REGISTRATION.matcher(text);
                    while (registration.find()) {
                        add(
                            "blocks",
                            registration.group(2),
                            "block-registration:" + registration.group(1),
                            registration.group(2),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanMultiTileRegistrations() throws IOException {
            for (Path file : javaFiles("src/main/java/gregtech/loaders")) {
                scanLines(file, (line, text) -> {
                    Matcher registration = MULTITILE_REGISTRATION.matcher(text);
                    while (registration.find()) {
                        String label = firstQuotedText(text, "MultiTile registration");
                        add(
                            "multitile_registrations",
                            relative(file) + ":" + line + ":c" + (registration.start() + 1),
                            "multitile-registration-call",
                            label,
                            "HEURISTIC_REVIEW_REQUIRED",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanEntities() throws IOException {
            scanPublicTypes("entities", "entity", "src/main/java/gregtech/entities");
        }

        private void scanEnergyAndTransport() throws IOException {
            scanPublicTypes(
                "energy_transport",
                "energy-transport",
                "src/main/java/gregapi/tileentity/energy",
                "src/main/java/gregapi/tileentity/connectors",
                "src/main/java/gregtech/tileentity/energy"
            );
        }

        private void scanPublicTypes(String category, String kindPrefix, String... directories)
            throws IOException {
            for (Path file : javaFiles(directories)) {
                scanLines(file, (line, text) -> {
                    Matcher type = PUBLIC_TYPE.matcher(text);
                    while (type.find()) {
                        add(
                            category,
                            type.group(3),
                            kindPrefix + "-" + type.group(2),
                            type.group(3),
                            "EXACT_SYNTAX",
                            file,
                            line,
                            text
                        );
                    }
                });
            }
        }

        private void scanAssets() throws IOException {
            String prefix = "src/main/resources/assets/gregtech/";
            List<String> files = pinnedFiles(prefix);
            if (files.isEmpty()) {
                throw new IllegalArgumentException("Missing required legacy asset directory");
            }
            for (String path : files) {
                addResource(
                    "assets",
                    path.substring(prefix.length()),
                    "asset-file",
                    path.substring(path.lastIndexOf('/') + 1),
                    root.resolve(path).normalize()
                );
            }
        }

        private GeneratedFiles finish() {
            Comparator<Entry> order = Comparator.comparing(Entry::legacyId)
                .thenComparing(entry -> entry.source().path())
                .thenComparingInt(entry -> entry.source().line())
                .thenComparing(Entry::kind);
            categories.values().forEach(entries -> entries.sort(order));
            validateInventory();

            JsonObject inventory = new JsonObject();
            inventory.addProperty("schemaVersion", SCHEMA_VERSION);
            inventory.addProperty("extractorVersion", EXTRACTOR_VERSION);
            inventory.addProperty("legacyCommit", legacyCommit);
            inventory.addProperty("trust", TRUST_NOTICE);
            JsonObject categoryJson = new JsonObject();
            int total = 0;
            for (String category : CATEGORIES) {
                JsonArray entries = new JsonArray();
                for (Entry entry : categories.get(category)) {
                    entries.add(GSON.toJsonTree(entry));
                    total++;
                }
                categoryJson.add(category, entries);
            }
            inventory.addProperty("entryCount", total);
            inventory.add("categories", categoryJson);

            JsonObject provenance = new JsonObject();
            provenance.addProperty("schemaVersion", SCHEMA_VERSION);
            provenance.addProperty("legacyCommit", legacyCommit);
            JsonObject provenanceEntries = new JsonObject();
            categories.values().stream().flatMap(List::stream).forEach(entry -> {
                JsonObject item = new JsonObject();
                item.addProperty("category", entry.category());
                item.addProperty("legacyId", entry.legacyId());
                item.addProperty("kind", entry.kind());
                item.addProperty("confidence", entry.confidence());
                item.addProperty("reviewState", entry.reviewState());
                JsonArray sources = new JsonArray();
                sources.add(GSON.toJsonTree(entry.source()));
                item.add("sources", sources);
                provenanceEntries.add(entry.entryKey(), item);
            });
            provenance.add("entries", provenanceEntries);

            JsonObject summary = new JsonObject();
            summary.addProperty("schemaVersion", SCHEMA_VERSION);
            summary.addProperty("legacyCommit", legacyCommit);
            summary.addProperty("entryCount", total);
            summary.addProperty("approvedEntryCount", 0);
            summary.addProperty("reviewRequiredEntryCount", total);
            JsonObject counts = new JsonObject();
            for (String category : CATEGORIES) {
                counts.addProperty(category, categories.get(category).size());
            }
            summary.add("categoryCounts", counts);
            summary.addProperty("validation", "sentinels-present; unique-entry-keys; source-lines-bounded");
            summary.addProperty("trust", TRUST_NOTICE);

            Map<String, String> files = new LinkedHashMap<>();
            files.put("legacy-inventory.json", json(inventory));
            files.put("legacy-provenance.json", json(provenance));
            files.put("legacy-inventory-summary.json", json(summary));
            return new GeneratedFiles(files);
        }

        private void validateInventory() {
            for (String category : CATEGORIES) {
                if (categories.get(category).isEmpty()) {
                    throw new IllegalStateException("Inventory category is empty: " + category);
                }
            }
            requireSentinel("materials", entry -> entry.label().equals("Copper"), "Copper material");
            requireSentinel("prefixes_forms", entry -> entry.legacyId().equals("dust"), "dust prefix");
            requireSentinel("recipes", entry -> entry.legacyId().equals("gt.recipe.crusher"), "Crusher map");
            requireSentinel("machines", entry -> entry.legacyId().equals("MultiTileEntityEngineSteam"), "Steam Engine class");
            requireSentinel("fluids", entry -> entry.legacyId().equals("steam"), "steam fluid alias");
            requireSentinel("covers", entry -> entry.legacyId().equals("CoverShutter"), "Shutter cover class");
            requireSentinel("worldgen", entry -> entry.legacyId().equals("ore.large.copper"), "Copper vein");
            requireSentinel("items", entry -> entry.kind().equals("multi-item-registration"), "item registration");
            requireSentinel("blocks", entry -> entry.kind().startsWith("block-"), "block content");
            requireSentinel(
                "multitile_registrations",
                entry -> entry.kind().equals("multitile-registration-call"),
                "MultiTile registration"
            );
            requireSentinel("entities", entry -> entry.kind().startsWith("entity-"), "entity content");
            requireSentinel(
                "energy_transport",
                entry -> entry.kind().startsWith("energy-transport-"),
                "energy/transport content"
            );
            requireSentinel("assets", entry -> entry.kind().equals("asset-file"), "asset content");

            Set<String> keys = new HashSet<>();
            for (Entry entry : categories.values().stream().flatMap(List::stream).toList()) {
                if (!keys.add(entry.entryKey())) {
                    throw new IllegalStateException("Duplicate inventory entry key: " + entry.entryKey());
                }
                if (!entry.reviewState().equals(REVIEW_STATE)) {
                    throw new IllegalStateException("Generated entry was incorrectly approved: " + entry.entryKey());
                }
                if (entry.source().line() < 1 || entry.source().evidence().isBlank()) {
                    throw new IllegalStateException("Invalid source evidence: " + entry.entryKey());
                }
            }
        }

        private void requireSentinel(
            String category,
            java.util.function.Predicate<Entry> predicate,
            String description
        ) {
            if (categories.get(category).stream().noneMatch(predicate)) {
                throw new IllegalStateException("Extractor drift: missing " + description);
            }
        }

        private void add(
            String category,
            String legacyId,
            String kind,
            String label,
            String confidence,
            Path file,
            int line,
            String evidence
        ) {
            String path = relative(file);
            String normalizedEvidence = evidence.strip().replaceAll("\\s+", " ");
            if (normalizedEvidence.length() > 320) {
                normalizedEvidence = normalizedEvidence.substring(0, 320);
            }
            String entryKey = category + "/" + slug(legacyId) + "-" + sha256(
                category + "\0" + legacyId + "\0" + kind + "\0" + path + "\0" + line
            ).substring(0, 16);
            SourceRef source = new SourceRef(
                path,
                line,
                fileHashes.computeIfAbsent(file, key -> this.blobSha256(key)),
                normalizedEvidence
            );
            categories.get(category).add(new Entry(
                entryKey,
                category,
                legacyId,
                kind,
                label,
                confidence,
                REVIEW_STATE,
                source
            ));
        }

        private void addResource(
            String category,
            String legacyId,
            String kind,
            String label,
            Path file
        ) throws IOException {
            String path = relative(file);
            String entryKey = category + "/" + slug(legacyId) + "-" + sha256(
                category + "\0" + legacyId + "\0" + kind + "\0" + path + "\0" + 1
            ).substring(0, 16);
            SourceRef source = new SourceRef(
                path,
                1,
                fileHashes.computeIfAbsent(file, key -> this.blobSha256(key)),
                // D165: the evidence size pins the committed blob size, not
                // the working-tree file size (which differs under autocrlf).
                "resource-file size=" + blobDigests.info(legacyCommit, path).size()
                    + " path=" + path
            );
            categories.get(category).add(new Entry(
                entryKey,
                category,
                legacyId,
                kind,
                label,
                "EXACT_PATH",
                REVIEW_STATE,
                source
            ));
        }

        private static String firstQuotedText(String text, String fallback) {
            int start = text.indexOf('"');
            if (start < 0) {
                return fallback;
            }
            int end = text.indexOf('"', start + 1);
            return end > start ? text.substring(start + 1, end) : fallback;
        }

        private Path required(String relative) throws IOException {
            if (pinnedPaths().stream().noneMatch(relative::equals)) {
                throw new IllegalArgumentException("Missing required legacy source: " + relative);
            }
            return root.resolve(relative).normalize();
        }

        private List<Path> javaFiles(String... relativeDirectories) throws IOException {
            List<Path> files = new ArrayList<>();
            for (String relative : relativeDirectories) {
                List<String> pinned = pinnedFiles(relative + "/");
                if (pinned.isEmpty()) {
                    throw new IllegalArgumentException("Missing required legacy directory: " + relative);
                }
                for (String path : pinned) {
                    if (path.endsWith(".java")) {
                        files.add(root.resolve(path).normalize());
                    }
                }
            }
            files.sort(Comparator.comparing(this::relative));
            return files;
        }

        private void scanLines(Path file, LineConsumer consumer) throws IOException {
            String source = pinnedText(relative(file));
            List<String> lines = JavaSourceSanitizer.stripComments(source).lines().toList();
            for (int index = 0; index < lines.size(); index++) {
                consumer.accept(index + 1, lines.get(index));
            }
        }

        private String pinnedText(String path) {
            try {
                return new String(blobDigests.content(legacyCommit, path), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot read pinned legacy blob: " + path, exception);
            }
        }

        private List<String> pinnedPaths() throws IOException {
            if (pinnedPathsCache == null) {
                pinnedPathsCache = blobDigests.listBlobPaths(legacyCommit);
            }
            return pinnedPathsCache;
        }

        private List<String> pinnedFiles(String prefix) throws IOException {
            List<String> files = new ArrayList<>();
            for (String path : pinnedPaths()) {
                if (path.startsWith(prefix)) {
                    files.add(path);
                }
            }
            files.sort(Comparator.naturalOrder());
            return files;
        }

        private String relative(Path file) {
            return root.relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');
        }

        private String blobSha256(Path file) {
            // D165 / issue #355: fingerprints pin the git blob content at the
            // pinned legacy commit, never the working-tree bytes, so the same
            // digest reproduces on LF and CRLF checkouts alike.
            try {
                return blobDigests.sha256(legacyCommit, relative(file));
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot hash legacy blob: " + file, exception);
            }
        }
    }

    @FunctionalInterface
    private interface LineConsumer {
        void accept(int line, String text);
    }

    private record Cli(String operation, Path legacyRoot, String legacyCommit, Path output) {
        private static Cli parse(String[] args) {
            if (args.length < 1 || (!args[0].equals("generate") && !args[0].equals("verify"))) {
                throw new IllegalArgumentException(
                    "Usage: generate|verify --legacy-root PATH --legacy-commit SHA --output PATH"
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
            Set<String> expected = Set.of("--legacy-root", "--legacy-commit", "--output");
            if (!values.keySet().equals(expected)) {
                throw new IllegalArgumentException("Expected options " + expected + ", got " + values.keySet());
            }
            return new Cli(
                args[0],
                Path.of(values.get("--legacy-root")),
                values.get("--legacy-commit"),
                Path.of(values.get("--output"))
            );
        }
    }

    private static String json(JsonObject object) {
        return GSON.toJson(object) + "\n";
    }

    private static String slug(String value) {
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "-");
        slug = slug.replaceAll("^-+|-+$", "");
        return slug.isBlank() ? "entry" : slug;
    }

    private static String sha256(String text) {
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
