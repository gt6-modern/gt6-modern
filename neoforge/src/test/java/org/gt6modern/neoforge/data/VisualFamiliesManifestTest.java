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
        "cross-plant", "custom-element-cutout", "liquid-fallback",
        "machine-oriented", "multipart-connection", "plain-cube",
        "rotated-multi-variant", "single-variant", "top-bottom-side"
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
        // the machine/ and transport/ subtrees (3,245 blockstates total).
        assertTrue(members >= 3240, "member census covers the full blockstate surface");
        assertTrue(
            manifest.has("skipped") && manifest.getAsJsonArray("skipped").isEmpty(),
            "no blockstate may be silently skipped (skips are recorded in manifest.skipped)"
        );
        boolean subtreeRepresentative = manifest.getAsJsonArray("families").asList().stream()
            .map(e -> e.getAsJsonObject().get("representative").getAsString())
            .anyMatch(id -> id.contains("/"));
        assertTrue(subtreeRepresentative,
            "at least one representative comes from the machine/ or transport/ subtree");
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
