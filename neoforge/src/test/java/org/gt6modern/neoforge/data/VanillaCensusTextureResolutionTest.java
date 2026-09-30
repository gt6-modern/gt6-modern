// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Issue #319 acceptance tests for the census guard's texture path resolution:
 * the verified texture is pinned by the row's model chain to an exact path,
 * an unrelated same-named copy can never stand in for it, and unresolvable
 * rows fail loudly (listing same-named candidates) instead of passing.
 *
 * <p>Fixture tests run against a synthetic assets tree ({@code @TempDir});
 * {@code everyStandaloneImportedRowResolvesThroughItsRealModelChain} anchors
 * the resolver on the shipped census so the fixtures cannot drift away from
 * reality.</p>
 */
class VanillaCensusTextureResolutionTest {

    private static final byte[] TARGET_BYTES = {1, 2, 3, 4, 5};
    private static final byte[] UNRELATED_BYTES = {9, 9, 9, 9};
    private static final byte[] CORRUPTED_BYTES = {7, 7, 7};

    @TempDir
    Path root;

    private record Fixture(Path generatedAssets, Path mainTextureDir) {
    }

    /**
     * Layout: gen/assets/gt6modern (generated blockstates + models) and
     * main/assets/gt6modern/textures/block (imported textures), mirroring the
     * module's two source sets.
     */
    private Fixture fixtureWithTargetAndUnrelatedCopy() throws IOException {
        Path generatedAssets = root.resolve("gen/assets/gt6modern");
        Path mainTextureDir = root.resolve("main/assets/gt6modern/textures/block");
        write(generatedAssets.resolve("blockstates/form_x.json"), """
            {
              "variants": {
                "": {
                  "model": "gt6modern:block/form_x"
                }
              }
            }
            """);
        write(generatedAssets.resolve("models/block/form_x.json"), """
            {
              "parent": "minecraft:block/cube_all",
              "textures": {
                "all": "gt6modern:block/material/metallic/bricks"
              }
            }
            """);
        write(mainTextureDir.resolve("material/metallic/bricks.png"), TARGET_BYTES);
        write(mainTextureDir.resolve("legacy/stone_hosts/gt.stone.basalt/bricks.png"),
            UNRELATED_BYTES);
        return new Fixture(generatedAssets, mainTextureDir);
    }

    private static VanillaCensusLedgerGuardTest.ProvenanceEntry targetProvenance() {
        return new VanillaCensusLedgerGuardTest.ProvenanceEntry(
            "bricks.png", "stones/gt.stone.andesite/BRICKS.png",
            sha256Hex(TARGET_BYTES));
    }

    @Test
    void modelChainResolvesToExactTexturePath() throws IOException {
        Fixture fixture = fixtureWithTargetAndUnrelatedCopy();

        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(
                fixture.generatedAssets(), "form_x");

        assertTrue(chain.problems().isEmpty(), () -> String.join("; ", chain.problems()));
        assertEquals(List.of("material/metallic/bricks"), chain.textureRefs());
    }

    @Test
    void variantModelSetsAreCollectedAndDeduplicated() throws IOException {
        Path generatedAssets = root.resolve("gen/assets/gt6modern");
        write(generatedAssets.resolve("blockstates/asphalt.json"), """
            {
              "variants": {
                "color=0": { "model": "gt6modern:block/asphalt_variant_0" },
                "color=1": { "model": "gt6modern:block/asphalt_variant_1" }
              }
            }
            """);
        for (int i = 0; i < 2; i++) {
            write(generatedAssets.resolve("models/block/asphalt_variant_" + i + ".json"), """
                {
                  "parent": "minecraft:block/block",
                  "textures": {
                    "all": "gt6modern:block/legacy/standalone/iconsets/asphalt"
                  }
                }
                """);
        }

        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(generatedAssets, "asphalt");

        assertTrue(chain.problems().isEmpty(), () -> String.join("; ", chain.problems()));
        assertEquals(List.of("legacy/standalone/iconsets/asphalt"), chain.textureRefs());
    }

    @Test
    void parentChainTexturesAreCollectedAndVanillaParentsStopTheWalk() throws IOException {
        Path generatedAssets = root.resolve("gen/assets/gt6modern");
        write(generatedAssets.resolve("blockstates/layered.json"), """
            {
              "variants": {
                "": { "model": "gt6modern:block/layered" }
              }
            }
            """);
        write(generatedAssets.resolve("models/block/layered.json"), """
            {
              "parent": "gt6modern:block/layered_base",
              "textures": {
                "overlay": "gt6modern:block/material/metallic/overlay"
              }
            }
            """);
        write(generatedAssets.resolve("models/block/layered_base.json"), """
            {
              "parent": "minecraft:block/cube_all",
              "textures": {
                "all": "gt6modern:block/material/metallic/bricks"
              }
            }
            """);

        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(generatedAssets, "layered");

        assertTrue(chain.problems().isEmpty(), () -> String.join("; ", chain.problems()));
        // The gt6modern parent is followed; the minecraft parent stops the walk.
        // Order is an implementation detail (BFS over the model chain), assert
        // as a set.
        assertEquals(java.util.Set.of("material/metallic/bricks", "material/metallic/overlay"),
            java.util.Set.copyOf(chain.textureRefs()));
    }

    /** Issue #319 acceptance 1: corrupting the target must fail the row. */
    @Test
    void corruptingTheTargetFileFailsTheRow() throws IOException {
        Fixture fixture = fixtureWithTargetAndUnrelatedCopy();
        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(
                fixture.generatedAssets(), "form_x");

        // Baseline: the intact target passes while the unrelated copy differs.
        assertTrue(VanillaCensusLedgerGuardTest.verifyExactTextureSha(
                1, "form_x", chain, fixture.mainTextureDir(), targetProvenance()).isEmpty());

        // Corrupt the model-referenced target only -> the row must fail.
        Files.write(
            fixture.mainTextureDir().resolve("material/metallic/bricks.png"), CORRUPTED_BYTES);
        List<String> failures = VanillaCensusLedgerGuardTest.verifyExactTextureSha(
            1, "form_x", chain, fixture.mainTextureDir(), targetProvenance());
        assertEquals(1, failures.size(), String.join("\n", failures));
        assertTrue(failures.get(0).contains("does not match the recorded import SHA"),
            failures.get(0));

        // Corrupt only the unrelated same-named copy -> the row stays green.
        Files.write(
            fixture.mainTextureDir().resolve("material/metallic/bricks.png"), TARGET_BYTES);
        Files.write(fixture.mainTextureDir()
                .resolve("legacy/stone_hosts/gt.stone.basalt/bricks.png"), CORRUPTED_BYTES);
        assertTrue(VanillaCensusLedgerGuardTest.verifyExactTextureSha(
                1, "form_x", chain, fixture.mainTextureDir(), targetProvenance()).isEmpty(),
            "an unrelated same-named copy must not influence the row");
    }

    /**
     * Issue #319 acceptance 2: an unresolvable row with several same-named
     * copies reports them as ambiguous destinations instead of passing.
     */
    @Test
    void unresolvableRowWithMultipleCandidatesReportsAmbiguous() throws IOException {
        Fixture fixture = fixtureWithTargetAndUnrelatedCopy();
        Files.delete(fixture.generatedAssets().resolve("models/block/form_x.json"));

        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(
                fixture.generatedAssets(), "form_x");

        assertTrue(!chain.problems().isEmpty());
        String report = VanillaCensusLedgerGuardTest.describeUnresolvableDestination(
            chain, fixture.mainTextureDir(), targetProvenance());
        assertTrue(report.contains("ambiguous destination for bricks.png"), report);
        assertTrue(report.contains("legacy/stone_hosts/gt.stone.basalt/bricks.png"), report);
        assertTrue(report.contains("material/metallic/bricks.png"), report);
    }

    /** Issue #319 acceptance 3: a deleted referenced texture is not masked. */
    @Test
    void missingModelReferencedTextureIsReportedNotMasked() throws IOException {
        Fixture fixture = fixtureWithTargetAndUnrelatedCopy();
        VanillaCensusLedgerGuardTest.ResolvedChain chain =
            VanillaCensusLedgerGuardTest.resolveModelTextureRefs(
                fixture.generatedAssets(), "form_x");
        Files.delete(fixture.mainTextureDir().resolve("material/metallic/bricks.png"));

        List<String> failures = VanillaCensusLedgerGuardTest.verifyExactTextureSha(
            1, "form_x", chain, fixture.mainTextureDir(), targetProvenance());

        assertEquals(1, failures.size(), String.join("\n", failures));
        assertTrue(failures.get(0)
            .contains("model-referenced texture gt6modern:block/material/metallic/bricks does not exist"),
            failures.get(0));
    }

    /**
     * Real-data anchor (issue #319 acceptance 4 prerequisite): every
     * standalone A-legacy-imported census row resolves through its model
     * chain to a texture carrying the provenance file name.
     */
    @Test
    void everyStandaloneImportedRowResolvesThroughItsRealModelChain() throws IOException {
        Path repoRoot = VanillaCensusLedgerGuardTest.findRepoRoot();
        Path moduleDir = VanillaCensusLedgerGuardTest.moduleDir();
        Path generatedAssets = moduleDir.resolve("src/generated/resources/assets/gt6modern");
        Path mainTextureDir =
            moduleDir.resolve("src/main/resources/assets/gt6modern/textures/block");
        Map<String, VanillaCensusLedgerGuardTest.ProvenanceEntry> provenance =
            VanillaCensusLedgerGuardTest.readProvenanceTable(
                repoRoot.resolve(VanillaCensusLedgerGuardTest.PROVENANCE_RELATIVE_PATH));

        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (VanillaCensusLedgerGuardTest.CensusRow row :
                VanillaCensusLedgerGuardTest.readCensusRows(
                    repoRoot.resolve(VanillaCensusLedgerGuardTest.CENSUS_RELATIVE_PATH))) {
            if (!"A-legacy-imported".equals(row.sourceClass())
                    || row.note().contains(VanillaCensusLedgerGuardTest.NO_STANDALONE_MARKER)) {
                continue;
            }
            String legacyPath = row.legacyCandidate().trim();
            VanillaCensusLedgerGuardTest.ProvenanceEntry entry = provenance.get(legacyPath);
            if (entry == null) {
                continue; // reported by the main guard; not this test's concern
            }
            checked++;
            VanillaCensusLedgerGuardTest.ResolvedChain chain =
                VanillaCensusLedgerGuardTest.resolveModelTextureRefs(
                    generatedAssets, row.modelPath());
            if (!chain.problems().isEmpty()) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath() + "): "
                    + VanillaCensusLedgerGuardTest.describeUnresolvableDestination(
                        chain, mainTextureDir, entry));
                continue;
            }
            boolean pinned = chain.textureRefs().stream().anyMatch(ref ->
                mainTextureDir.resolve(ref + ".png").getFileName()
                    .toString().equalsIgnoreCase(entry.modernFile()));
            if (!pinned) {
                failures.add("line " + row.lineNumber() + " (" + row.modelPath()
                    + "): model chain references no texture named " + entry.modernFile());
            }
        }
        assertTrue(checked >= 30, "expected the full standalone import set, checked " + checked);
        assertTrue(failures.isEmpty(),
            () -> "model-chain resolution violations:\n" + String.join("\n", failures));
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static void write(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, content);
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            java.security.MessageDigest digest =
                java.security.MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest(bytes)) {
                hex.append(String.format("%02X", b));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
