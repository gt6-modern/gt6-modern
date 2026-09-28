// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.List;
import java.util.Map;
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
            List<Path> textures = findByName(mainAssets.resolve("textures/block"), entry.modernFile());
            if (textures.isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): provenance-modern texture " + entry.modernFile() + " not found");
            } else {
                // Multiple same-named copies exist by design: unrelated stone
                // families (e.g. gt.stone.basalt vs gt.stone.andesite) legitimately
                // import distinct legacy assets under one modern file name such as
                // bricks.png or smooth.png, and those batch imports are recorded in
                // ASSET_PROVENANCE.md directory-style rows this table cannot
                // parse. The fail-closed invariant each row can assert is that at
                // least one copy still matches its own recorded import SHA.
                boolean ownRecordPresent = false;
                for (Path texture : textures) {
                    if (sha256(texture).equalsIgnoreCase(entry.sha256Hex())) {
                        ownRecordPresent = true;
                        break;
                    }
                }
                if (!ownRecordPresent) {
                    failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                        + "): no copy of " + entry.modernFile()
                        + " matches the recorded import SHA " + entry.sha256Hex());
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
            // Same-name copies may come from unrelated stone-family imports; the
            // row asserts its own import, so at least one copy must be
            // byte-identical to its pinned legacy file.
            List<Path> textures = findByName(
                moduleDir.resolve("src/main/resources/assets/gt6modern/textures/block"),
                entry.modernFile());
            boolean ownLegacyPresent = false;
            for (Path texture : textures) {
                if (Arrays.equals(Files.readAllBytes(legacyFile), Files.readAllBytes(texture))) {
                    ownLegacyPresent = true;
                    break;
                }
            }
            if (!ownLegacyPresent) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): no copy of " + entry.modernFile()
                    + " is byte-identical to pinned " + legacyPath);
            }
        }
        assertTrue(failures.isEmpty(),
            () -> "byte-identity violations:\n" + String.join("\n", failures));
    }
}
