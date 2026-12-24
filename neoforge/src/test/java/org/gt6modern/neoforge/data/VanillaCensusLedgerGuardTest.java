// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 B3 fail-closed consistency guard for the hand-maintained vanilla
 * placeholder-model census ledger
 * (docs/archive/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv). The census is a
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
 *   <li>Texture path resolution (issue #319): the imported texture to verify
 *       is pinned by walking the row's model chain (blockstate -&gt; model
 *       -&gt; texture reference) down to exact gt6modern:block/ paths, never
 *       by searching the texture directory for same-named copies. If the
 *       chain cannot be resolved the row fails loudly (listing same-named
 *       candidates when several exist) instead of silently passing on an
 *       unrelated copy.</li>
 * </ul>
 *
 * Missing modern assets for an asserted import fail the build (fail-closed);
 * they are never auto-healed here. See C1ThirdBlockShapeAssetsTest for the
 * method-level assume pattern used for the legacy-reference checks.
 */
class VanillaCensusLedgerGuardTest {

    static final String CENSUS_RELATIVE_PATH =
        "docs/archive/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv";
    static final String PROVENANCE_RELATIVE_PATH = "docs/assets/ASSET_PROVENANCE.md";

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
    static final String NO_STANDALONE_MARKER = "no standalone modern blockstate/model exists";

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

    record CensusRow(int lineNumber, String modelPath, String vanillaTexture,
                             String sourceClass, String legacyCandidate, String note) {
    }

    record ProvenanceEntry(String modernFile, String legacyPath, String sha256Hex) {
    }

    static Path findRepoRoot() {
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

    static Path moduleDir() {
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

    static List<CensusRow> readCensusRows(Path census) throws IOException {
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
    static Map<String, ProvenanceEntry> readProvenanceTable(Path provenance) throws IOException {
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

    /** Finds regular files named name (case-insensitive) anywhere under dir. */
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
     * Result of walking a census row's model chain. Either textureRefs is
     * non-empty (exact gt6modern:block-relative texture paths, e.g.
     * "material/metallic/bricks"), or problems explains why the chain could
     * not be pinned - never both empty.
     */
    record ResolvedChain(List<String> textureRefs, List<String> problems) {
    }

    /**
     * Resolves the exact gt6modern texture references a census row's modern
     * artifact consumes, by walking blockstates/&lt;modelPath&gt;.json -&gt; every
     * referenced gt6modern model (including "_variant_" sets) -&gt; gt6modern
     * parent models, collecting every gt6modern:block/ texture value.
     * Unresolvable chains return problems instead of guessing (issue #319
     * fail-closed: a same-named copy must never be accepted in place of the
     * model-referenced texture).
     */
    static ResolvedChain resolveModelTextureRefs(Path generatedAssets, String modelPath)
            throws IOException {
        List<String> problems = new ArrayList<>();
        LinkedHashSet<String> refs = new LinkedHashSet<>();
        Path blockstate = generatedAssets.resolve("blockstates").resolve(modelPath + ".json");
        if (!Files.isRegularFile(blockstate)) {
            problems.add("blockstates/" + modelPath + ".json not found");
            return new ResolvedChain(List.of(), problems);
        }
        JsonObject state = parseJsonObject(blockstate, problems, "blockstates/" + modelPath);
        if (state == null) {
            return new ResolvedChain(List.of(), problems);
        }
        List<String> modelRefs = new ArrayList<>();
        collectStringValues(state, "model", modelRefs);
        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        for (String ref : modelRefs) {
            String gtRel = gt6modernModelRelativePath(ref);
            if (gtRel != null) {
                queue.add(gtRel);
            }
        }
        if (queue.isEmpty() && problems.isEmpty()) {
            problems.add("blockstate declares no gt6modern:block/ model reference");
        }
        while (!queue.isEmpty()) {
            String rel = queue.poll();
            if (!visited.add(rel)) {
                continue;
            }
            Path modelJson = generatedAssets.resolve("models/block").resolve(rel + ".json");
            if (!Files.isRegularFile(modelJson)) {
                problems.add("model gt6modern:block/" + rel + ".json not found");
                continue;
            }
            JsonObject model = parseJsonObject(modelJson, problems, "models/block/" + rel);
            if (model == null) {
                continue;
            }
            String parent = model.has("parent") && model.get("parent").isJsonPrimitive()
                ? model.get("parent").getAsString()
                : null;
            if (parent != null) {
                String parentRel = gt6modernModelRelativePath(parent);
                if (parentRel != null) {
                    queue.add(parentRel);
                }
            }
            if (model.has("textures") && model.get("textures").isJsonObject()) {
                for (Map.Entry<String, JsonElement> tex
                        : model.getAsJsonObject("textures").entrySet()) {
                    if (tex.getValue().isJsonPrimitive()) {
                        String value = tex.getValue().getAsString();
                        if (value.startsWith("gt6modern:block/")) {
                            refs.add(value.substring("gt6modern:block/".length()));
                        }
                    }
                }
            }
        }
        if (refs.isEmpty() && problems.isEmpty()) {
            problems.add("model chain declares no gt6modern:block/ texture reference");
        }
        return new ResolvedChain(List.copyOf(refs), List.copyOf(problems));
    }

    /** Parses a JSON file, appending a readable problem on malformed content. */
    private static JsonObject parseJsonObject(Path file, List<String> problems, String label)
            throws IOException {
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        } catch (RuntimeException e) {
            problems.add(label + ".json is not a valid JSON object (" + e.getMessage() + ")");
            return null;
        }
    }

    /**
     * Recursively collects string values stored under the given key anywhere
     * in the JSON tree (covers variants objects, arrays and multipart lists).
     */
    private static void collectStringValues(JsonElement element, String key, List<String> into) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has(key) && object.get(key).isJsonPrimitive()) {
                into.add(object.get(key).getAsString());
            }
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                collectStringValues(entry.getValue(), key, into);
            }
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                collectStringValues(item, key, into);
            }
        }
    }

    /**
     * Maps a model reference to its path relative to models/block, or null
     * when the reference does not point at a gt6modern model (minecraft: or
     * unnamespaced references belong to vanilla resources and are skipped).
     */
    private static String gt6modernModelRelativePath(String modelRef) {
        if (modelRef.startsWith("gt6modern:")) {
            String path = modelRef.substring("gt6modern:".length());
            if (path.startsWith("models/block/")) {
                return path.substring("models/block/".length());
            }
            if (path.startsWith("block/")) {
                return path.substring("block/".length());
            }
            return path;
        }
        return null;
    }

    /**
     * Verifies a resolved row against its provenance record using exact
     * paths only: every model-referenced texture must exist, at least one
     * must carry the provenance file name, and that exact file - not any
     * same-named copy elsewhere - must match the recorded import SHA.
     */
    static List<String> verifyExactTextureSha(int lineNumber, String modelPath,
                                              ResolvedChain chain, Path mainTextureDir,
                                              ProvenanceEntry entry) throws IOException {
        List<String> failures = new ArrayList<>();
        boolean provenanceFilePinned = false;
        for (String ref : chain.textureRefs()) {
            Path exact = mainTextureDir.resolve(ref + ".png");
            boolean isProvenanceName =
                exact.getFileName().toString().equalsIgnoreCase(entry.modernFile());
            if (isProvenanceName) {
                provenanceFilePinned = true;
            }
            if (!Files.isRegularFile(exact)) {
                failures.add("line " + lineNumber + " (" + modelPath
                    + "): model-referenced texture gt6modern:block/" + ref + " does not exist");
                continue;
            }
            if (isProvenanceName && !sha256(exact).equalsIgnoreCase(entry.sha256Hex())) {
                failures.add("line " + lineNumber + " (" + modelPath + "): pinned texture "
                    + entry.modernFile() + " does not match the recorded import SHA "
                    + entry.sha256Hex());
            }
        }
        if (!provenanceFilePinned) {
            failures.add("line " + lineNumber + " (" + modelPath
                + "): model chain references no texture named " + entry.modernFile()
                + "; provenance and model have drifted");
        }
        return failures;
    }

    /**
     * Byte-identity variant of {@link #verifyExactTextureSha}: the exact
     * model-referenced file carrying the provenance name must be byte-identical
     * to the pinned legacy file.
     */
    static List<String> verifyExactByteIdentity(int lineNumber, String modelPath,
                                                ResolvedChain chain, Path mainTextureDir,
                                                Path legacyFile, ProvenanceEntry entry)
            throws IOException {
        List<String> failures = new ArrayList<>();
        boolean provenanceFilePinned = false;
        byte[] legacyBytes = Files.readAllBytes(legacyFile);
        for (String ref : chain.textureRefs()) {
            Path exact = mainTextureDir.resolve(ref + ".png");
            boolean isProvenanceName =
                exact.getFileName().toString().equalsIgnoreCase(entry.modernFile());
            if (isProvenanceName) {
                provenanceFilePinned = true;
            }
            if (!Files.isRegularFile(exact)) {
                failures.add("line " + lineNumber + " (" + modelPath
                    + "): model-referenced texture gt6modern:block/" + ref + " does not exist");
                continue;
            }
            if (isProvenanceName && !Arrays.equals(legacyBytes, Files.readAllBytes(exact))) {
                failures.add("line " + lineNumber + " (" + modelPath + "): pinned texture "
                    + entry.modernFile() + " is not byte-identical to pinned "
                    + entry.legacyPath());
            }
        }
        if (!provenanceFilePinned) {
            failures.add("line " + lineNumber + " (" + modelPath
                + "): model chain references no texture named " + entry.modernFile()
                + "; provenance and model have drifted");
        }
        return failures;
    }

    /**
     * Fail-closed report for a row whose model chain could not be resolved.
     * When several same-named texture copies exist, the message lists them as
     * ambiguous destinations instead of letting any copy stand in.
     */
    static String describeUnresolvableDestination(ResolvedChain chain, Path mainTextureDir,
                                                  ProvenanceEntry entry) throws IOException {
        StringBuilder message = new StringBuilder(
            "cannot pin texture path via model chain: " + String.join("; ", chain.problems()));
        List<Path> candidates = findByName(mainTextureDir, entry.modernFile());
        List<String> relative = new ArrayList<>();
        for (Path candidate : candidates) {
            relative.add(mainTextureDir.relativize(candidate).toString().replace('\\', '/'));
        }
        relative.sort(String::compareTo);
        if (relative.size() > 1) {
            message.append("; ambiguous destination for ").append(entry.modernFile())
                .append(": ").append(String.join(" | ", relative));
        } else if (relative.size() == 1) {
            message.append("; single same-named copy at ").append(relative.get(0));
        }
        return message.toString();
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
            // Issue #319: pin the verified texture by the row's model chain,
            // never by same-named file search - an unrelated copy must not be
            // able to stand in for the model-referenced texture.
            ResolvedChain chain = resolveModelTextureRefs(generatedAssets, row.modelPath());
            if (!chain.problems().isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath() + "): "
                    + describeUnresolvableDestination(chain,
                        mainAssets.resolve("textures/block"), entry));
                continue;
            }
            failures.addAll(verifyExactTextureSha(row.lineNumber(), row.modelPath(), chain,
                mainAssets.resolve("textures/block"), entry));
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
            // Issue #319: byte-compare the exact model-referenced file - an
            // unrelated same-named copy must not satisfy this row.
            Path generatedAssets =
                moduleDir.resolve("src/generated/resources/assets/gt6modern");
            ResolvedChain chain = resolveModelTextureRefs(generatedAssets, row.modelPath());
            if (!chain.problems().isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath() + "): "
                    + describeUnresolvableDestination(chain,
                        moduleDir.resolve("src/main/resources/assets/gt6modern/textures/block"),
                        entry));
                continue;
            }
            failures.addAll(verifyExactByteIdentity(row.lineNumber(), row.modelPath(), chain,
                moduleDir.resolve("src/main/resources/assets/gt6modern/textures/block"),
                legacyFile, entry));
        }
        assertTrue(failures.isEmpty(),
            () -> "byte-identity violations:\n" + String.join("\n", failures));
    }
}
