// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.junit.jupiter.api.Test;

/**
 * T127H-VISUAL regression lock for the visual-family manifest: the manifest
 * must exist, cover every derived family with at least one entry, keep the
 * deterministic fields (representative/members/status), and every
 * representative must resolve to a generated blockstate so the capture
 * lane always has a renderable subject.
 */
class VisualFamiliesManifestTest {
    private static final List<String> EXPECTED_FAMILIES = List.of(
        "cross-plant", "custom-element-cutout", "liquid-fallback", "low-tinted-table",
        "machine-oriented", "multi-variant", "multipart-connection",
        "plain-cube", "rotatable-pillar", "single-variant",
        "top-bottom-side"
    );

    @Test
    void manifestCoversEveryDerivedFamilyWithAtLeastOneEntry() throws IOException {
        JsonObject manifest = loadManifest();
        assertEquals(1, manifest.get("schemaVersion").getAsInt());
        assertTrue(
            manifest.get("captureCommand").getAsString().contains("run-visual-qa.sh"),
            "reproducible capture command"
        );
        List<String> seen = new ArrayList<>();
        int members = 0;
        for (var element : manifest.getAsJsonArray("families")) {
            JsonObject family = element.getAsJsonObject();
            String name = family.get("family").getAsString();
            seen.add(name);
            assertTrue(family.get("members").getAsInt() >= 1, "family " + name + " non-empty");
            members += family.get("members").getAsInt();
            assertNotNull(family.get("representative"), "family " + name + " representative");
            assertNotNull(family.get("status"), "family " + name + " status");
            assertNotNull(family.get("screenshot"), "family " + name + " screenshot field");
            assertTrue(
                resourceNonEmpty("assets/gt6modern/blockstates/"
                    + family.get("representative").getAsString() + ".json"),
                "representative blockstate exists: " + name
            );
        }
        assertEquals(EXPECTED_FAMILIES, seen.stream().sorted().toList(),
            "family census must match the derivation script");
        // R1: the census must cover the FULL blockstate surface including
        // the machine/ and transport/ subtrees.
        //
        // This used to be asserted as "at least one representative contains a
        // slash", i.e. is a machine/ or transport/ id. That check only held by
        // alphabetical luck (a family's representative is its first member by
        // sort order): once bumble_hive joined single-variant it sorted ahead of
        // machine/boiler_tank/1200 and the assertion broke even though nothing
        // was lost. Counting the surface directly is order-independent and
        // strictly stronger - it fails if any blockstate is dropped anywhere,
        // subtrees included.
        int generated = countGeneratedBlockstates();
        assertEquals(generated, members,
            "manifest members must sum to every generated blockstate, subtree included");
        assertTrue(members >= 3240, "member census covers the full blockstate surface");
        assertTrue(
            manifest.has("skipped") && manifest.getAsJsonArray("skipped").isEmpty(),
            "no blockstate may be silently skipped (skips are recorded in manifest.skipped)"
        );
    }

    /** Number of {@code .json} files under the generated blockstate directory. */
    private static int countGeneratedBlockstates() throws IOException {
        Path dir = repoRoot().resolve(
            "neoforge/src/generated/resources/assets/gt6modern/blockstates");
        try (var stream = Files.walk(dir)) {
            return (int) stream.filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().endsWith(".json"))
                .count();
        }
    }

    /**
     * B10: the 39 tool crossings are a low tinted sparse table, not a generic single-variant cube.
     * Without their own family the capture lane keeps loading machine/boiler_tank/1200 and never
     * renders a crossing; a representative outside the crossing subtree, or a member count that
     * drifts off the 39 catalog rows, fails here.
     */
    @Test
    void toolCrossingsGetTheirOwnCaptureFamilyAndRepresentative() throws IOException {
        JsonObject manifest = loadManifest();
        JsonObject family = null;
        for (var element : manifest.getAsJsonArray("families")) {
            if (element.getAsJsonObject().get("family").getAsString().equals("low-tinted-table")) {
                family = element.getAsJsonObject();
            }
        }
        assertNotNull(family, "the tool crossings need their own visual family");
        assertEquals(39, family.get("members").getAsInt(),
            "exactly the 39 MultiTileEntityCrossing rows, not a neighbouring shape");
        String representative = family.get("representative").getAsString();
        assertTrue(representative.startsWith("machine/placeable/"),
            "the crossing representative comes from the crossing subtree: " + representative);
        assertEquals(
            "MultiTileEntityCrossing",
            MachineCatalog.loadDefault().entries().stream()
                .filter(e -> e.id().toString().equals("gt6modern:" + representative))
                .map(MachineCatalogEntry::legacyClass).findFirst().orElse("missing"),
            "the representative is a MultiTileEntityCrossing row");
        assertTrue(
            resourceNonEmpty("assets/gt6modern/blockstates/" + representative + ".json"),
            "the crossing representative blockstate is generated"
        );
    }

    @Test
    void derivationScriptStaysWiredToTheManifest() throws IOException {
        Path script = repoRoot().resolve("qa/derive-visual-families.js");
        assertTrue(Files.exists(script), "qa/derive-visual-families.js present");
        String source = Files.readString(script, StandardCharsets.UTF_8);
        assertTrue(
            source.contains("visual-families-manifest.json"),
            "script writes the tracked manifest"
        );
    }

    /**
     * R2 freshness gate: the tracked manifest must be the byte-exact output
     * of the deterministic derivation. A hand-edited or stale manifest fails
     * here (the old guard only checked that the generator source mentions
     * the file name, which a hand edit could still pass).
     */
    @Test
    void trackedManifestIsTheExactDeterministicDerivation() throws IOException, InterruptedException {
        Path script = repoRoot().resolve("qa/derive-visual-families.js");
        Process process = new ProcessBuilder("node", script.toString(), "--check")
            .directory(repoRoot().toFile())
            .redirectErrorStream(true)
            .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int code = process.waitFor();
        assertTrue(code == 0,
            () -> "manifest freshness check failed (node qa/derive-visual-families.js --check): " + output);
    }

    /**
     * R2 consumption guard: the capture lane must actually be driven by the
     * manifest - reading it, iterating every family's representative,
     * capturing per-family PNGs into the tracked screenshot directory and
     * flipping manifest entries to captured. Without this wiring the
     * manifest policy claims a capture path that does not exist.
     */
    @Test
    void captureLaneConsumesTheManifest() throws IOException {
        Path script = repoRoot().resolve("qa/run-visual-qa.sh");
        assertTrue(Files.exists(script), "qa/run-visual-qa.sh present");
        String source = Files.readString(script, StandardCharsets.UTF_8);
        assertTrue(
            source.contains("docs/reports/screenshots/visual-families-manifest.json"),
            "capture lane reads the tracked visual-families manifest"
        );
        assertTrue(
            source.contains("t127h-family-"),
            "capture lane writes per-family screenshots"
        );
        assertTrue(
            source.contains("setblock 0 70 0 gt6modern:$representative"),
            "capture lane places each family representative from the manifest"
        );

        // R3: the lane must NOT mutate the tracked manifest (the byte-exact
        // freshness gate would fail); progress is recorded in the lane's own
        // report artifacts and the PNGs are published to the screenshot dir.
        assertTrue(
            source.contains("publish_dir=") && source.contains("docs/reports/screenshots"),
            "capture lane publishes per-family PNGs into the tracked screenshot directory"
        );
        assertTrue(
            !source.contains("'captured'") && !source.contains("\"captured\""),
            "capture lane must not flip manifest entries (tracked manifest stays generator-pure)"
        );
        assertTrue(
            source.contains("assert_family_screenshot_has_content"),
            "capture lane verifies family screenshots contain rendered pixels, not mere existence"
        );
    }

    private static JsonObject loadManifest() throws IOException {
        Path manifest = repoRoot().resolve("docs/reports/screenshots/visual-families-manifest.json");
        assertTrue(Files.exists(manifest), "tracked manifest exists");
        try (var reader = Files.newBufferedReader(manifest, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Path repoRoot() {
        // Walk up from the test JVM working directory until the Gradle
        // settings file marks the repository root (robust to per-module
        // and configuration-cache working-directory variations).
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found above " + System.getProperty("user.dir"));
        }
        return dir;
    }

    private static boolean resourceNonEmpty(String path) throws IOException {
        InputStream stream = VisualFamiliesManifestTest.class.getResourceAsStream("/" + path);
        if (stream == null) {
            return false;
        }
        boolean nonEmpty = stream.readAllBytes().length > 0;
        stream.close();
        return nonEmpty;
    }
}
