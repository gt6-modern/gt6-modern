// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 B3 fail-closed consistency guard for the hand-maintained vanilla
 * placeholder-model census ledger
 * (docs/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv). The census is a
 * human-annotated ledger with no generator, so this guard is the drift
 * backstop:
 *
 * <ul>
 *   <li>Structural: exact header, 5 tab-separated fields per line, known
 *       source_class vocabulary, unique model paths, LF-only encoding, no
 *       merge-conflict markers.</li>
 *   <li>Semantic (classification-driven): A-legacy-imported rows assert a
 *       byte-identical legacy import, so the declared modern blockstate/model
 *       and texture must really exist (generated resources + imported
 *       textures), the texture must be recorded in ASSET_PROVENANCE.md with a
 *       matching SHA-256, and - when the pinned legacy-reference checkout is
 *       available - the bytes must match the pinned legacy file.
 *       by-design rows assert the absence of a modern artifact is intentional
 *       and carry no existence requirement; A-legacy-candidate / B-original /
 *       B-review / deferred* rows get structural checks only.</li>
 *   <li>Target-path integrity (#319): a byte-identical import is asserted
 *       against the exact texture file the row's blockstate/model chain
 *       targets (blockstate variants/multipart -> block models -> concrete
 *       {@code gt6modern:block/...} texture references), so an unrelated
 *       same-named copy can no longer satisfy the row. Only when that chain
 *       cannot pin a path does the guard fall back to a name search, and an
 *       ambiguous fallback (more than one same-named candidate) fails with
 *       the candidate list instead of accepting "any copy matches".</li>
 * </ul>
 *
 * Missing modern assets for an asserted import fail the build (fail-closed);
 * they are never auto-healed here. See C1ThirdBlockShapeAssetsTest for the
 * method-level assume pattern used for the legacy-reference checks.
 */
class VanillaCensusLedgerGuardTest {

    private static final String CENSUS_RELATIVE_PATH =
        "docs/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv";
    private static final String PROVENANCE_RELATIVE_PATH = "docs/topics/ASSET_PROVENANCE.md";

    /** The ledger literal header line (its 3rd column label is "by-design"). */
    private static final String EXPECTED_HEADER =
        "model_path\tvanilla_texture\tby-design\t\t"
            + "G06-accepted - world/decor block; G06 merged presentation; final art P12-H04";

    private static final Set<String> SOURCE_CLASSES = Set.of(
        "A-legacy-imported",
        "A-legacy-candidate",
        "A-design",
        "B-original",
        "B-review",
        "by-design",
        "deferred",
        "deferred-A-candidate");

    /** Notes on A-legacy-imported rows that declare no standalone modern artifact. */
    private static final String NO_STANDALONE_MARKER = "no standalone modern blockstate/model exists";

    /** gt6modern:block/... texture references quoted inside census notes. */
    private static final Pattern MODERN_TEXTURE_REF =
        Pattern.compile("gt6modern:block/([a-z0-9_/]+)");

    /**
     * ASSET_PROVENANCE.md per-file rows of the P12-H02 C1-second mapping
     * table: pipe-delimited rows of the shape
     * modern.png | legacy.png | ... | SHA-256 hex | batch.
     */
    private static final Pattern PROVENANCE_ROW = Pattern.compile(
        "^\\|\\s*([A-Za-z0-9_.-]+\\.png)\\s*\\|\\s*([A-Za-z0-9_/.-]+\\.png)\\s*\\|"
            + ".*SHA-256\\s+([0-9A-Fa-f]{64})");

    private record CensusRow(int lineNumber, String modelPath, String vanillaTexture,
                             String sourceClass, String legacyCandidate, String note) {
    }

    private record ProvenanceEntry(String modernFile, String legacyPath, String sha256Hex) {
    }

    private static Path findRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve(CENSUS_RELATIVE_PATH))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException(
            "Could not locate repository root holding " + CENSUS_RELATIVE_PATH);
    }

    private static Path moduleDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("src/main/resources/assets/gt6modern"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate neoforge module dir");
    }

    private static Path findLegacyReferenceRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference/src"))) {
                return current.resolve("legacy-reference");
            }
            current = current.getParent();
        }
        return null;
    }

    private static List<CensusRow> readCensusRows(Path census) throws IOException {
        String raw = Files.readString(census, StandardCharsets.UTF_8);
        String[] lines = raw.split("\n", -1);
        List<CensusRow> rows = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            rows.add(new CensusRow(i + 1, fields[0], fields[1], fields[2], fields[3], fields[4]));
        }
        return rows;
    }

    /** Maps legacy candidate path (e.g. iconsets/ASPHALT.png) to its provenance entry. */
    private static Map<String, ProvenanceEntry> readProvenanceTable(Path provenance) throws IOException {
        Map<String, ProvenanceEntry> byLegacyPath = new HashMap<>();
        for (String line : Files.readAllLines(provenance, StandardCharsets.UTF_8)) {
            Matcher matcher = PROVENANCE_ROW.matcher(line);
            if (matcher.find()) {
                ProvenanceEntry entry =
                    new ProvenanceEntry(matcher.group(1), matcher.group(2), matcher.group(3));
                ProvenanceEntry previous = byLegacyPath.put(entry.legacyPath(), entry);
                if (previous != null && !previous.equals(entry)) {
                    throw new AssertionError(
                        "Conflicting ASSET_PROVENANCE.md rows for " + entry.legacyPath());
                }
            }
        }
        return byLegacyPath;
    }

    private static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        try (var input = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest()) {
            hex.append(String.format("%02X", b));
        }
        return hex.toString();
    }

    /**
     * Finds regular files named name (case-insensitive) anywhere under dir.
     * This is the #319 Stage 1 fallback only: the model-chain resolution below
     * is authoritative, and callers must treat a multi-candidate result as
     * ambiguous rather than as "some copy matches".
     */
    private static List<Path> findByName(Path dir, String name) throws IOException {
        List<Path> found = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return found;
        }
        try (var stream = Files.walk(dir)) {
            stream.filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().equalsIgnoreCase(name))
                .forEach(found::add);
        }
        return found;
    }

    /**
     * Resolves the exact modern texture files a census row's model chain
     * targets (#319 Stage 2-A): blockstate variants/multipart -> referenced
     * block models (following {@code gt6modern} parents) -> concrete
     * {@code gt6modern:block/...} texture references, including
     * {@code #variable} indirection. Returns empty when the chain cannot pin a
     * target (missing blockstate/model, unresolved variable, or no modern
     * texture reference at all) and records why in problems.
     */
    private static Optional<List<String>> resolveModelTextures(
        Path moduleDir, String modelPath, List<String> problems) throws IOException {
        Path generated = moduleDir.resolve("src/generated/resources/assets/gt6modern");
        Path main = moduleDir.resolve("src/main/resources/assets/gt6modern");
        Path blockstate = firstRegularFile(
            generated.resolve("blockstates/" + modelPath + ".json"),
            main.resolve("blockstates/" + modelPath + ".json"));
        if (blockstate == null) {
            problems.add("no blockstate json");
            return Optional.empty();
        }
        JsonObject state = readJson(blockstate);
        Set<String> modelRefs = new LinkedHashSet<>();
        JsonObject variants = state.getAsJsonObject("variants");
        if (variants != null) {
            for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
                collectModelRefs(variant.getValue(), modelRefs);
            }
        }
        JsonArray multipart = state.getAsJsonArray("multipart");
        if (multipart != null) {
            for (JsonElement part : multipart) {
                if (part.isJsonObject()) {
                    collectModelRefs(part.getAsJsonObject().get("apply"), modelRefs);
                }
            }
        }
        List<String> textures = new ArrayList<>();
        for (String ref : modelRefs) {
            if (!ref.startsWith("gt6modern:")) {
                continue; // a vanilla model cannot reference a modern block texture
            }
            String name = ref.substring("gt6modern:".length());
            Path model = firstRegularFile(
                generated.resolve("models/" + name + ".json"),
                main.resolve("models/" + name + ".json"));
            if (model == null) {
                problems.add("model " + ref + " not found");
                return Optional.empty();
            }
            if (!collectModelTexturePaths(model, generated, main, textures, new HashSet<>(), problems)) {
                return Optional.empty();
            }
        }
        if (textures.isEmpty()) {
            problems.add("model chain references no gt6modern texture");
            return Optional.empty();
        }
        return Optional.of(textures.stream().distinct().sorted().toList());
    }

    /** Recursively collects {@code model} references from a variants/multipart entry. */
    private static void collectModelRefs(JsonElement element, Set<String> into) {
        if (element == null) {
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                collectModelRefs(child, into);
            }
        } else if (element.isJsonObject()) {
            JsonElement model = element.getAsJsonObject().get("model");
            if (model != null && model.isJsonPrimitive()) {
                into.add(model.getAsString());
            }
        }
    }

    /**
     * Appends every concrete modern texture path (relative to
     * {@code textures/block}) referenced by one model file. Returns false when
     * a {@code #variable} cannot be resolved, which makes the chain unpinnable.
     */
    private static boolean collectModelTexturePaths(
        Path modelFile, Path generated, Path main, List<String> out, Set<Path> visited,
        List<String> problems) throws IOException {
        Map<String, String> variables =
            effectiveTextureVariables(modelFile, generated, main, visited);
        for (String raw : variables.values()) {
            String value = raw;
            for (int hop = 0; value.startsWith("#"); hop++) {
                if (hop >= 8) {
                    problems.add("texture variable cycle at " + value
                        + " in " + modelFile.getFileName());
                    return false;
                }
                String resolved = variables.get(value.substring(1));
                if (resolved == null) {
                    problems.add("unresolved texture variable " + value
                        + " in " + modelFile.getFileName());
                    return false;
                }
                value = resolved;
            }
            if (value.startsWith("gt6modern:")) {
                String path = value.substring("gt6modern:".length());
                if (path.startsWith("block/")) {
                    path = path.substring("block/".length());
                }
                out.add(path + ".png");
            }
        }
        return true;
    }

    /** Child-overrides-parent texture scope of one model file. */
    private static Map<String, String> effectiveTextureVariables(
        Path modelFile, Path generated, Path main, Set<Path> visited) throws IOException {
        Map<String, String> variables = new HashMap<>();
        JsonObject model = readJson(modelFile);
        JsonElement parent = model.get("parent");
        if (parent != null && parent.isJsonPrimitive()
            && parent.getAsString().startsWith("gt6modern:")
            && visited.add(modelFile)) {
            String name = parent.getAsString().substring("gt6modern:".length());
            Path parentFile = firstRegularFile(
                generated.resolve("models/" + name + ".json"),
                main.resolve("models/" + name + ".json"));
            if (parentFile != null) {
                variables.putAll(effectiveTextureVariables(parentFile, generated, main, visited));
            }
        }
        JsonObject textures = model.getAsJsonObject("textures");
        if (textures != null) {
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    variables.put(entry.getKey(), entry.getValue().getAsString());
                }
            }
        }
        return variables;
    }

    /**
     * Resolves the modern texture files a census row's import assertion must
     * target: the model chain is authoritative, and the name-search fallback is
     * accepted only while it is unambiguous (#319 fail-closed). Returns empty
     * after recording a failure when no unambiguous target exists.
     */
    private static Optional<List<Path>> resolveImportTargets(
        Path moduleDir, Path texturesRoot, CensusRow row, ProvenanceEntry entry,
        List<String> failures) throws IOException {
        List<String> problems = new ArrayList<>();
        Optional<List<String>> pinned =
            resolveModelTextures(moduleDir, row.modelPath(), problems);
        if (pinned.isEmpty()) {
            List<Path> candidates = findByName(texturesRoot, entry.modernFile());
            if (candidates.size() > 1) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): the model chain does not pin a texture path ("
                    + String.join("; ", problems) + ") and " + candidates.size()
                    + " same-named copies of " + entry.modernFile()
                    + " exist; the row must pin its exact path. candidates: "
                    + relativePaths(texturesRoot, candidates));
                return Optional.empty();
            }
            if (candidates.isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): provenance-modern texture " + entry.modernFile() + " not found");
                return Optional.empty();
            }
            return Optional.of(candidates);
        }
        List<String> targets = pinned.get().stream()
            .filter(path -> path.substring(path.lastIndexOf('/') + 1)
                .equalsIgnoreCase(entry.modernFile()))
            .toList();
        if (targets.isEmpty()) {
            failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                + "): the model chain resolves to " + pinned.get()
                + " and does not reference the recorded import " + entry.modernFile());
            return Optional.empty();
        }
        List<Path> files = new ArrayList<>();
        for (String target : targets) {
            Path file = texturesRoot.resolve(target);
            if (!Files.isRegularFile(file)) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): model-referenced texture " + target + " is missing");
                return Optional.empty();
            }
            files.add(file);
        }
        return Optional.of(files);
    }

    private static JsonObject readJson(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static Path firstRegularFile(Path... candidates) {
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static String relativePaths(Path root, List<Path> files) {
        List<String> relative = new ArrayList<>();
        for (Path file : files) {
            relative.add(root.relativize(file).toString().replace('\\', '/'));
        }
        return String.join(", ", relative);
    }

    @Test
    void censusLedgerStructureIsIntact() throws IOException {
        Path census = findRepoRoot().resolve(CENSUS_RELATIVE_PATH);
        String raw = Files.readString(census, StandardCharsets.UTF_8);

        assertTrue(raw.endsWith("\n"), "census must end with a trailing LF");
        assertFalse(raw.contains("\r"), "census must be LF-only encoded (no CR bytes)");

        List<String> failures = new ArrayList<>();
        String[] lines = raw.split("\n", -1);
        assertEquals(EXPECTED_HEADER, lines[0],
            "census header drifted; update the guard together with the ledger");

        Set<String> seenPaths = new HashSet<>();
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("<<<<<<<") || line.equals("=======") || line.startsWith(">>>>>>>")) {
                failures.add("line " + (i + 1) + ": unresolved merge-conflict marker");
                continue;
            }
            String[] fields = line.split("\t", -1);
            if (fields.length != 5) {
                failures.add("line " + (i + 1)
                    + ": expected 5 tab-separated fields, found " + fields.length);
                continue;
            }
            if (!fields[0].matches("[a-z0-9_/-]+")) {
                failures.add("line " + (i + 1) + ": model_path '" + fields[0] + "' is not a normalized id");
            }
            if (!seenPaths.add(fields[0])) {
                failures.add("line " + (i + 1) + ": duplicate model_path '" + fields[0] + "'");
            }
            if (!SOURCE_CLASSES.contains(fields[2])) {
                failures.add("line " + (i + 1) + ": unknown source_class '" + fields[2] + "'");
            }
            if (fields[1].isBlank()) {
                failures.add("line " + (i + 1) + ": empty vanilla_texture column");
            }
        }
        assertTrue(failures.isEmpty(),
            () -> "census structural violations:\n" + String.join("\n", failures));
    }

    @Test
    void importedCensusRowsResolveToModernAssets() throws IOException {
        Path repoRoot = findRepoRoot();
        Path moduleDir = moduleDir();
        Path generatedAssets = moduleDir.resolve("src/generated/resources/assets/gt6modern");
        Path mainAssets = moduleDir.resolve("src/main/resources/assets/gt6modern");
        Path blockstates = generatedAssets.resolve("blockstates");
        Path blockModels = generatedAssets.resolve("models/block");
        Set<String> modelNames = new HashSet<>();
        try (var stream = Files.list(blockModels)) {
            stream.map(p -> p.getFileName().toString()).forEach(modelNames::add);
        }
        Map<String, ProvenanceEntry> provenance =
            readProvenanceTable(repoRoot.resolve(PROVENANCE_RELATIVE_PATH));

        List<String> failures = new ArrayList<>();
        for (CensusRow row : readCensusRows(repoRoot.resolve(CENSUS_RELATIVE_PATH))) {
            if (!"A-legacy-imported".equals(row.sourceClass())) {
                continue;
            }
            String note = row.note();
            if (note.contains(NO_STANDALONE_MARKER)) {
                // The row declares modern consumers reference an imported texture
                // directly (no standalone blockstate/model); every declared
                // gt6modern:block/... reference must exist as a texture file.
                List<String> refs = new ArrayList<>();
                Matcher matcher = MODERN_TEXTURE_REF.matcher(note);
                while (matcher.find()) {
                    refs.add(matcher.group(1));
                }
                if (refs.isEmpty()) {
                    failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                        + "): declares no standalone modern model but quotes no gt6modern:block/ texture");
                }
                for (String ref : refs) {
                    if (!Files.isRegularFile(mainAssets.resolve("textures/block").resolve(ref + ".png"))) {
                        failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                            + "): declared modern texture gt6modern:block/" + ref + " not found");
                    }
                }
                continue;
            }
            // Standalone import: blockstate + at least one block model.
            if (!Files.isRegularFile(blockstates.resolve(row.modelPath() + ".json"))) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): A-legacy-imported asserts a modern artifact but blockstates/"
                    + row.modelPath() + ".json is missing");
            }
            boolean hasModel = modelNames.contains(row.modelPath() + ".json")
                || modelNames.stream().anyMatch(name ->
                    name.startsWith(row.modelPath() + "_variant_") && name.endsWith(".json"));
            if (!hasModel) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): A-legacy-imported asserts a modern artifact but no block model exists");
            }
            // Every byte-identical import must be traceable in ASSET_PROVENANCE.md.
            String legacyPath = row.legacyCandidate().trim();
            if (legacyPath.isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): A-legacy-imported row has no legacy candidate path");
                continue;
            }
            ProvenanceEntry entry = provenance.get(legacyPath);
            if (entry == null) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): import of " + legacyPath + " is not recorded in ASSET_PROVENANCE.md");
                continue;
            }
            Path texturesRoot = mainAssets.resolve("textures/block");
            Optional<List<Path>> targets =
                resolveImportTargets(moduleDir, texturesRoot, row, entry, failures);
            if (targets.isEmpty()) {
                continue; // resolveImportTargets already recorded the failure
            }
            for (Path texture : targets.get()) {
                String actual = sha256(texture);
                if (!actual.equalsIgnoreCase(entry.sha256Hex())) {
                    failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                        + "): model-chain target " + relativePaths(texturesRoot, List.of(texture))
                        + " has SHA " + actual + " but the recorded import SHA is "
                        + entry.sha256Hex());
                }
            }
        }
        assertTrue(failures.isEmpty(),
            () -> "A-legacy-imported semantic violations:\n" + String.join("\n", failures));
    }

    @Test
    void importedCensusTexturesAreByteIdenticalToPinnedLegacy() throws IOException {
        Path legacyReferenceRoot = findLegacyReferenceRoot();
        org.junit.jupiter.api.Assumptions.assumeTrue(legacyReferenceRoot != null,
            "pinned legacy-reference checkout not present; skipped");
        Path legacyTextures =
            legacyReferenceRoot.resolve("src/main/resources/assets/gregtech/textures/blocks");
        Path repoRoot = findRepoRoot();
        Path moduleDir = moduleDir();
        Map<String, ProvenanceEntry> provenance =
            readProvenanceTable(repoRoot.resolve(PROVENANCE_RELATIVE_PATH));

        List<String> failures = new ArrayList<>();
        for (CensusRow row : readCensusRows(repoRoot.resolve(CENSUS_RELATIVE_PATH))) {
            if (!"A-legacy-imported".equals(row.sourceClass())) {
                continue;
            }
            String legacyPath = row.legacyCandidate().trim();
            if (legacyPath.isEmpty() || row.note().contains(NO_STANDALONE_MARKER)) {
                continue;
            }
            Path legacyFile = legacyTextures.resolve(legacyPath);
            if (!Files.isRegularFile(legacyFile)) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): pinned legacy file missing: " + legacyPath);
                continue;
            }
            ProvenanceEntry entry = provenance.get(legacyPath);
            if (entry == null) {
                continue; // reported by importedCensusRowsResolveToModernAssets
            }
            Path texturesRoot =
                moduleDir.resolve("src/main/resources/assets/gt6modern/textures/block");
            Optional<List<Path>> targets =
                resolveImportTargets(moduleDir, texturesRoot, row, entry, failures);
            if (targets.isEmpty()) {
                continue; // resolveImportTargets already recorded the failure
            }
            byte[] legacyBytes = Files.readAllBytes(legacyFile);
            for (Path texture : targets.get()) {
                if (!Arrays.equals(legacyBytes, Files.readAllBytes(texture))) {
                    failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                        + "): model-chain target "
                        + relativePaths(texturesRoot, List.of(texture))
                        + " is not byte-identical to pinned " + legacyPath);
                }
            }
        }
        assertTrue(failures.isEmpty(),
            () -> "byte-identity violations:\n" + String.join("\n", failures));
    }
}
