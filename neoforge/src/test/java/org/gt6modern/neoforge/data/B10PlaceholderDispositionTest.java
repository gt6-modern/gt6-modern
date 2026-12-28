// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * B10 (D217): every remaining generated vanilla placeholder must be declared in
 * docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv with a disposition and a
 * substantive reason. This is the fail-closed backstop for "no undeclared
 * placeholders": a new vanilla-item icon, whole-model cube_all placeholder or
 * transport neutral shell that is not declared fails here, and a ledger row whose
 * placeholder was fixed must be removed from the ledger.
 *
 * <p>The scan deliberately distinguishes whole-model placeholders from intentional
 * vanilla host layers (for example the stone/deepslate host inside a formed ore
 * model) and from intentional vanilla portal textures. The three scanned classes
 * are: cube_all block models whose only texture is a vanilla block texture;
 * transport/{@code _shell} element models referencing a vanilla block texture; and
 * item models whose every texture layer is a vanilla item texture.</p>
 */
class B10PlaceholderDispositionTest {
    private static final Path ROOT = repoRoot();
    private static final Path ASSETS =
        ROOT.resolve("neoforge/src/generated/resources/assets/gt6modern");
    private static final Path LEDGER =
        ROOT.resolve("docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv");
    private static final List<String> HEADER =
        List.of("kind", "path", "texture", "group", "disposition", "reason");
    private static final Set<String> DISPOSITIONS = Set.of(
        "by-design",
        "material-custom-geometry",
        "deferred-variants",
        "generic-form-carrier",
        "metadata-carrier",
        "transport-neutral-shell",
        "item-deferred-standalone",
        "declared-placeholder"
    );
    private static final int EXPECTED_ROWS = 1504;
    private static final Map<String, Set<String>> ALLOWED_DISPOSITIONS = Map.of(
        "block", Set.of(
            "by-design", "material-custom-geometry", "deferred-variants",
            "generic-form-carrier", "metadata-carrier"),
        "transport_shell", Set.of("transport-neutral-shell"),
        "item", Set.of("item-deferred-standalone", "generic-form-carrier", "declared-placeholder")
    );

    private record Scanned(String kind, String texture) {
    }

    @Test
    void everyRemainingVanillaPlaceholderIsDeclaredWithADisposition() throws IOException {
        Map<String, Scanned> scanned = scanPlaceholders();
        Map<String, String[]> declared = readLedger();
        Set<String> missing = new TreeSet<>(scanned.keySet());
        missing.removeAll(declared.keySet());
        Set<String> stale = new TreeSet<>(declared.keySet());
        stale.removeAll(scanned.keySet());
        assertTrue(missing.isEmpty(),
            () -> "undeclared vanilla placeholder(s) (declare them in the ledger or replace the art):\n"
                + String.join("\n", missing));
        assertTrue(stale.isEmpty(),
            () -> "declared placeholder(s) no longer present in the generated resources; update the ledger:\n"
                + String.join("\n", stale));
        assertEquals(EXPECTED_ROWS, scanned.size(),
            "vanilla placeholder census changed; review the affected artifacts and update the ledger");
        for (var entry : declared.entrySet()) {
            Scanned found = scanned.get(entry.getKey());
            assertEquals(found.kind(), entry.getValue()[0],
                "kind drift for " + entry.getKey());
            assertEquals(found.texture(), entry.getValue()[2],
                "texture column drift for " + entry.getKey());
        }
    }

    @Test
    void dispositionsReasonsAndCountsAreComplete() throws IOException {
        Map<String, String[]> rows = readLedger();
        assertEquals(EXPECTED_ROWS, rows.size());
        Map<String, Integer> byKind = new TreeMap<>();
        Map<String, Integer> byDisposition = new TreeMap<>();
        for (var entry : rows.entrySet()) {
            String path = entry.getKey();
            String[] fields = entry.getValue();
            assertEquals(6, fields.length, path);
            assertTrue(path.startsWith(
                    "neoforge/src/generated/resources/assets/gt6modern/models/"), path);
            assertTrue(fields[2].startsWith("minecraft:"),
                path + ": not a vanilla texture reference: " + fields[2]);
            assertFalse(fields[3].isBlank(), path + ": missing group");
            assertTrue(DISPOSITIONS.contains(fields[4]),
                path + ": unknown disposition " + fields[4]);
            assertTrue(ALLOWED_DISPOSITIONS.getOrDefault(fields[0], Set.of()).contains(fields[4]),
                path + ": disposition " + fields[4] + " is not allowed for kind " + fields[0]);
            assertTrue(fields[5].length() >= 20,
                path + ": missing a substantive disposition reason");
            byKind.merge(fields[0], 1, Integer::sum);
            byDisposition.merge(fields[4], 1, Integer::sum);
        }
        assertEquals(Map.of("block", 83, "item", 1323, "transport_shell", 98), byKind);
        assertEquals(Map.of(
            "by-design", 4,
            "material-custom-geometry", 13,
            "deferred-variants", 1,
            "generic-form-carrier", 67,
            "metadata-carrier", 52,
            "transport-neutral-shell", 98,
            "item-deferred-standalone", 1243,
            "declared-placeholder", 26), byDisposition);
    }

    private static Map<String, String[]> readLedger() throws IOException {
        List<String> lines = Files.readAllLines(LEDGER, StandardCharsets.UTF_8);
        int headerIndex = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).startsWith("#")) {
                headerIndex = i;
                break;
            }
        }
        assertTrue(headerIndex >= 0, "ledger has a header");
        assertEquals(HEADER, List.of(lines.get(headerIndex).split("\t", -1)), "ledger header");
        Map<String, String[]> rows = new LinkedHashMap<>();
        for (int i = headerIndex + 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isEmpty()) {
                continue;
            }
            assertFalse(line.startsWith("#"), "unexpected comment after header at line " + (i + 1));
            String[] fields = line.split("\t", -1);
            assertEquals(6, fields.length,
                "line " + (i + 1) + " must have 6 tab-separated fields");
            assertTrue(rows.put(fields[1], fields) == null, "duplicate ledger path " + fields[1]);
        }
        return rows;
    }

    private static Map<String, Scanned> scanPlaceholders() throws IOException {
        Map<String, Scanned> out = new TreeMap<>();
        try (var paths = Files.walk(ASSETS.resolve("models"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String rel = ROOT.relativize(path).toString().replace('\\', '/');
                boolean isBlock = rel.startsWith(
                    "neoforge/src/generated/resources/assets/gt6modern/models/block/");
                boolean isItem = rel.startsWith(
                    "neoforge/src/generated/resources/assets/gt6modern/models/item/");
                if (!isBlock && !isItem) {
                    continue;
                }
                JsonObject json = JsonParser.parseString(
                    Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject textures = json.has("textures") && json.get("textures").isJsonObject()
                    ? json.getAsJsonObject("textures") : new JsonObject();
                if (isBlock) {
                    if (rel.contains("/models/block/transport/_shell/")) {
                        Set<String> vanilla = new TreeSet<>();
                        for (var entry : textures.entrySet()) {
                            if (entry.getValue().isJsonPrimitive()
                                && entry.getValue().getAsString().startsWith("minecraft:block/")) {
                                vanilla.add(entry.getValue().getAsString());
                            }
                        }
                        if (!vanilla.isEmpty()) {
                            assertEquals(1, vanilla.size(),
                                rel + " mixes distinct vanilla shell textures: " + vanilla);
                            out.put(rel, new Scanned(
                                "transport_shell", vanilla.iterator().next()));
                        }
                        continue;
                    }
                    if ("minecraft:block/cube_all".equals(text(json, "parent"))
                        && text(textures, "all").startsWith("minecraft:block/")) {
                        out.put(rel, new Scanned("block", text(textures, "all")));
                    }
                    continue;
                }
                List<String> values = new ArrayList<>();
                for (var entry : textures.entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        values.add(entry.getValue().getAsString());
                    }
                }
                if (!values.isEmpty()
                    && values.stream().allMatch(v -> v.startsWith("minecraft:item/"))) {
                    Set<String> distinct = new TreeSet<>(values);
                    assertEquals(1, distinct.size(),
                        rel + " mixes distinct vanilla item textures: " + distinct);
                    out.put(rel, new Scanned("item", distinct.iterator().next()));
                }
            }
        }
        return out;
    }

    private static String text(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive()
            ? object.get(key).getAsString() : "";
    }

    private static Path repoRoot() {
        String configured = System.getProperty("gt6modern.repoRoot");
        Path dir = configured != null && !configured.isBlank()
            ? Path.of(configured).toAbsolutePath()
            : Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null) {
            if (Files.exists(dir.resolve("settings.gradle"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("repository root not found above " + configured);
    }
}
