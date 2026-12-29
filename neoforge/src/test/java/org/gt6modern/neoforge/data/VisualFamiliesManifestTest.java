// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        "top-bottom-side", "translucent-elements"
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
        long generated = countGeneratedBlockstates();
        assertEquals(generated, members,
            "manifest members must sum to every generated blockstate, subtree included");
        assertTrue(members >= 3240, "member census covers the full blockstate surface");
        assertTrue(
            manifest.has("skipped") && manifest.getAsJsonArray("skipped").isEmpty(),
            "no blockstate may be silently skipped (skips are recorded in manifest.skipped)"
        );
        assertTrue(
            countBlockstatesUnder("machine") > 0 && countBlockstatesUnder("transport") > 0,
            "the census source carries the machine/ and transport/ subtrees"
        );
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

    /**
     * D214: the plain-cube representative must exercise a real textured cube. Its
     * alphabetical first member was bars_adamantium, still on the vanilla stone
     * placeholder (a material-driven/geometry row owned elsewhere), so the capture only
     * showed the fallback cube. The derivation now picks the first plain-cube member
     * whose cube_all model uses a non-vanilla {@code all} texture.
     */
    @Test
    void plainCubeRepresentativeIsARealTexturedCube() throws IOException {
        JsonObject manifest = loadManifest();
        JsonObject family = null;
        for (var element : manifest.getAsJsonArray("families")) {
            if (element.getAsJsonObject().get("family").getAsString().equals("plain-cube")) {
                family = element.getAsJsonObject();
            }
        }
        assertNotNull(family, "plain-cube family present");
        String representative = family.get("representative").getAsString();
        JsonObject variants = resourceJson(
            "assets/gt6modern/blockstates/" + representative + ".json"
        ).getAsJsonObject("variants");
        var value = variants.entrySet().iterator().next().getValue();
        String modelRef = (value.isJsonArray()
            ? value.getAsJsonArray().get(0).getAsJsonObject()
            : value.getAsJsonObject()).get("model").getAsString();
        assertTrue(modelRef.startsWith("gt6modern:block/"),
            "plain-cube representative is a generated mod model: " + modelRef);
        JsonObject model = resourceJson(
            "assets/gt6modern/models/block/" + modelRef.substring("gt6modern:block/".length()) + ".json");
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString(),
            "plain-cube representative is a cube_all model");
        String all = model.getAsJsonObject("textures").get("all").getAsString();
        assertTrue(all.startsWith("gt6modern:"),
            "plain-cube representative renders a non-vanilla texture: " + all);
        assertFalse(all.startsWith("minecraft:block/"),
            "plain-cube representative is not a vanilla placeholder: " + all);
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
            source.contains("docs/evidence/screenshots/visual-families-manifest.json"),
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
            source.contains("publish_dir=") && source.contains("docs/evidence/screenshots"),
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
        // D214: each of the four families withdrawn under the earlier coordination ruling
        // has its own case branch, and each branch itself must call the state, control
        // difference and unpublished-control gates (a file-wide substring check would
        // accept a branch whose assertions were deleted).
        List<String> sceneFamilies = List.of(
            "cross-plant", "custom-element-cutout", "multipart-connection", "plain-cube"
        );
        int caseStart = source.indexOf("    case \"$family\" in");
        int caseEnd = source.indexOf("\n    esac", caseStart);
        assertTrue(caseStart > 0 && caseEnd > caseStart, "family scene case block present");
        for (String family : sceneFamilies) {
            int branchStart = source.indexOf("\n        " + family + ")\n", caseStart);
            assertTrue(branchStart > caseStart && branchStart < caseEnd,
                "capture lane has a dedicated scene branch for " + family);
            int branchEnd = caseEnd;
            for (String other : sceneFamilies) {
                int otherStart = source.indexOf("\n        " + other + ")\n", caseStart);
                if (otherStart > branchStart && otherStart < branchEnd) {
                    branchEnd = otherStart;
                }
            }
            String branch = source.substring(branchStart, branchEnd);
            assertTrue(branch.contains("assert_block_state"),
                family + " scene asserts its placed server block state");
            assertTrue(branch.contains("assert_scene_differs_from_control"),
                family + " scene compares the capture against its same-camera control");
            assertTrue(branch.contains("t127h-control-"),
                family + " scene captures an unpublished control frame");
        }
        // Compare calls in a single-line normal form so a check binds the whole call
        // (file, crop, mode, range), not one crop string and one mode string somewhere
        // in the branch.
        String normalized = source.replace("\\\n", " ").replaceAll("\\s+", " ");
        int multipartStart = source.indexOf("\n        multipart-connection)\n", caseStart);
        int multipartEnd = source.indexOf("\n        plain-cube)", multipartStart);
        String multipartBranch = source.substring(multipartStart, multipartEnd);
        String multipartFlat = multipartBranch.replace("\\\n", " ").replaceAll("\\s+", " ");
        for (String arm : List.of("737", "807")) {
            assertTrue(multipartFlat.contains(
                    "assert_family_pixel_range \"$family\" \"t127h-family-$family.png\" '31x34+"
                        + arm + "+273' pipe-yellow 900 4000"),
                "multipart-connection binds connected-frame arm gap " + arm
                    + " to crop, mode and range");
            assertTrue(multipartFlat.contains(
                    "assert_family_pixel_range \"$family\" 't127h-control-multipart-connection-isolated.png' '31x34+"
                        + arm + "+273' pipe-yellow 0 60"),
                "multipart-connection binds isolated-control arm gap " + arm
                    + " to crop, mode and range");
        }
        // D215: the cutout family's green tint count is bound to the ore face interior,
        // not to a background-containing crop whose foliage varies by world seed. Both
        // the family and the stone-control calls must carry the full face-crop arguments.
        int cutoutStart = source.indexOf("\n        custom-element-cutout)\n", caseStart);
        int cutoutEnd = source.indexOf("\n        multipart-connection)", cutoutStart);
        String cutoutBranch = source.substring(cutoutStart, cutoutEnd);
        String cutoutFlat = cutoutBranch.replace("\\\n", " ").replaceAll("\\s+", " ");
        assertTrue(cutoutFlat.contains(
                "assert_family_pixel_range \"$family\" \"t127h-family-$family.png\" '240x150+520+275' green-dominant 500 100000"),
            "custom-element-cutout binds the family frame to the face crop, green-dominant mode and range");
        assertTrue(cutoutFlat.contains(
                "assert_family_pixel_range \"$family\" 't127h-control-custom-element-cutout-stone.png' '240x150+520+275' green-dominant 0 50"),
            "custom-element-cutout binds the stone control to the face crop, green-dominant mode and range");
        assertFalse(cutoutFlat.contains("420x360+430+150' green-dominant"),
            "custom-element-cutout does not pair the wide background crop with green-dominant mode");
        assertTrue(normalized.contains("assert_scene_differs_from_control \"$family\" '420x360+430+150'"),
            "custom-element-cutout keeps the wide background-cancelling frame difference");
    }

    /**
     * P2-4 (#455): the translucent element models must be their own family with a portal
     * representative. Before this split the nineteen miniature portals counted into
     * {@code single-variant}, whose representative is a boiler tank, so the capture lane could
     * never place a portal and the shape was never observed on a client.
     */
    @Test
    void translucentElementFamilySelectsAPortalRepresentative() throws IOException {
        JsonObject manifest = loadManifest();
        JsonObject translucent = null;
        for (var element : manifest.getAsJsonArray("families")) {
            if (element.getAsJsonObject().get("family").getAsString()
                    .equals("translucent-elements")) {
                translucent = element.getAsJsonObject();
            }
        }
        assertNotNull(translucent, "translucent-elements family present");
        assertTrue(translucent.get("members").getAsInt() >= 19,
            "at least the nineteen portal rows are in the family");
        assertTrue(translucent.get("representative").getAsString().startsWith("machine/portal/"),
            "representative is a portal row: " + translucent.get("representative"));
    }

    private static JsonObject loadManifest() throws IOException {
        Path manifest = repoRoot().resolve("docs/evidence/screenshots/visual-families-manifest.json");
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

    /**
     * Counts the generated blockstates the derivation walks. The derivation reads the
     * unpacked generation output, so this is the census input rather than a classpath
     * resource view (the machine/ and transport/ subtrees are 3,178 of the 9,868 files).
     */
    private static long countGeneratedBlockstates() throws IOException {
        Path root = repoRoot().resolve(
            "neoforge/src/generated/resources/assets/gt6modern/blockstates");
        assertTrue(Files.isDirectory(root), "generated blockstate directory present: " + root);
        try (var paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .count();
        }
    }

    /** Counts the generated blockstates under one subtree of the census source. */
    private static long countBlockstatesUnder(String subtree) throws IOException {
        Path root = repoRoot().resolve(
            "neoforge/src/generated/resources/assets/gt6modern/blockstates/" + subtree);
        if (!Files.isDirectory(root)) {
            return 0;
        }
        try (var paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .count();
        }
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

    private static JsonObject resourceJson(String path) throws IOException {
        try (InputStream stream = VisualFamiliesManifestTest.class.getResourceAsStream("/" + path)) {
            assertNotNull(stream, "missing classpath resource " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
    }
}
