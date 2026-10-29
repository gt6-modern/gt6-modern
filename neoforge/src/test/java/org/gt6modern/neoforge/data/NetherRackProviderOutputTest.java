// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.junit.jupiter.api.Test;

/**
 * D185 provider-vs-tree lock for {@link NetherRackAssetsProvider}.
 *
 * <p><b>Why this class exists.</b> {@code NetherRackWorldgenResourcesTest} lives in
 * the {@code worldgen} package and parses only the checked-in models, so it never
 * touches the producer. Measured on the pre-lock tree, re-introducing the D185
 * regression in {@code NetherRackAssetsProvider.endTexture} (bare
 * {@code minecraft:block/basalt} / {@code minecraft:block/ancient_debris}, which do
 * not exist in 1.21.1) while leaving the committed JSON untouched left every
 * existing rack test green — the defect this PR fixes could return silently.</p>
 *
 * <p><b>How the lock avoids self-confirmation.</b> A lock that restates the
 * provider's texture choices in the test would agree with the provider by
 * construction and prove nothing, which is the very failure mode D185 describes.
 * Instead this test <em>runs</em> the provider's public entry point
 * {@code run(CachedOutput)} into a temporary {@link PackOutput}, then compares the
 * {@link CachedOutput} keys the provider actually chose against the committed tree.
 * The expected paths therefore come from the provider itself; only the committed
 * files are read from disk. {@code run} resolves every texture internally, so no
 * texture name appears anywhere in this class.</p>
 */
class NetherRackProviderOutputTest {

    /** Floor on the number of block models a full comparison must cover. */
    private static final int MINIMUM_PAYLOADS = 10;

    /**
     * Runs the provider into a temporary pack and hands back the exact
     * {@code path -> JSON} set it would write.
     *
     * <p>Keys are kept as written by the provider so the test can prove the
     * provider and the committed tree agree on where assets land, not just on what
     * they contain.</p>
     */
    private static java.util.Map<String, String> providerOutput() throws IOException {
        Path temporaryPack = Files.createTempDirectory("nether-rack-provider");
        PackOutput output = new PackOutput(temporaryPack);
        RecordingCache cache = new RecordingCache();
        NetherRackAssetsProvider provider = new NetherRackAssetsProvider(output);
        // run() serialises through DataProvider.saveStable, which may enqueue work on
        // the common pool; join so the recording is complete before it is compared.
        provider.run(cache).join();
        return cache.entries();
    }

    /**
     * Every asset the provider writes must already be committed, byte-equal in
     * content (key order normalised) under the same relative path.
     *
     * <p>A provider-only regression — the D185 wrong texture, a wrong end/side
     * mapping, a dropped {@code end} slot — changes the recorded output while the
     * committed tree is untouched, and fails here.</p>
     */
    @Test
    void providerOutputEqualsTheCommittedTree() throws IOException {
        java.util.Map<String, String> produced = providerOutput();

        var models = produced.entrySet().stream()
            .filter(entry -> entry.getKey().endsWith(".json"))
            .filter(entry -> entry.getKey().startsWith("assets/gt6modern/models/block/"))
            .toList();
        assertTrue(models.size() >= MINIMUM_PAYLOADS,
            "provider-vs-tree lock covered too few rack models: " + models.size());

        Set<String> mismatches = new TreeSet<>();
        for (var entry : produced.entrySet()) {
            String path = entry.getKey();
            String committed = committed(path);
            if (committed == null) {
                mismatches.add(path + " -> provider writes it but it is not committed");
                continue;
            }
            String producedNormalized = normalize(parse(entry.getValue()));
            String committedNormalized = normalize(parse(committed));
            if (!producedNormalized.equals(committedNormalized)) {
                mismatches.add(path + " -> provider output differs from the committed file");
            }
        }
        assertEquals(Set.of(), mismatches,
            "NetherRackAssetsProvider output no longer matches the committed tree; "
                + "run :neoforge:runData and commit the result:");
    }

    /**
     * The committed tree must not contain rack assets the provider no longer
     * writes, so a stale model cannot outlive the payload that produced it.
     */
    @Test
    void committedTreeHasNoRackAssetTheProviderNoLongerWrites() throws IOException {
        Set<String> producedPaths = providerOutput().keySet();
        Path generated = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources");
        Set<String> committedRackPaths = new TreeSet<>();
        try (Stream<Path> paths = Files.walk(generated)) {
            paths.filter(Files::isRegularFile)
                .map(path -> generated.relativize(path).toString().replace('\\', '/'))
                .filter(path -> path.contains("nether_rock_indicator"))
                .forEach(committedRackPaths::add);
        }
        Set<String> orphaned = new TreeSet<>(committedRackPaths);
        orphaned.removeAll(producedPaths);
        assertEquals(Set.of(), orphaned,
            "committed rack assets that NetherRackAssetsProvider no longer writes "
                + "(remove them or restore the provider branch):");
        assertEquals(committedRackPaths, new TreeSet<>(producedPaths),
            "committed rack asset set and provider output set must be identical");
    }

    /**
     * Coverage guard: the provider's output must still span every payload, so the
     * comparison above cannot shrink to a vacuous carry while staying green.
     */
    @Test
    void providerOutputCoversEveryPayload() throws IOException {
        Set<String> produced = providerOutput().keySet();
        Set<String> missing = new TreeSet<>();
        for (NetherRackPayload payload : NetherRackPayload.values()) {
            String expected =
                "assets/gt6modern/models/block/nether_rock_indicator_"
                    + payload.serializedName() + ".json";
            if (!produced.contains(expected)) {
                missing.add(expected);
            }
        }
        assertEquals(Set.of(), missing,
            "provider did not emit a model for these payloads:");
        assertTrue(produced.contains(
                "assets/gt6modern/blockstates/nether_rock_indicator.json"),
            "provider did not emit the rack blockstate");
        assertEquals(NetherRackPayload.values().length + 1, produced.size(),
            "provider output size must be one blockstate plus one model per payload");
    }

    @Test
    @org.junit.jupiter.api.Timeout(15)
    void recordingCacheRetainsEveryConcurrentWrite() throws Exception {
        // saveStable invokes this cache from multiple background workers. Distinct
        // paths must retain both their map entries and exact serialized content.
        int writers = 8;
        int entriesPerWriter = 256;
        var executor = java.util.concurrent.Executors.newFixedThreadPool(writers);
        try {
            for (int round = 0; round < 4; round++) {
                RecordingCache cache = new RecordingCache();
                var ready = new java.util.concurrent.CountDownLatch(writers);
                var start = new java.util.concurrent.CountDownLatch(1);
                List<java.util.concurrent.Future<?>> writes = new ArrayList<>();
                for (int writer = 0; writer < writers; writer++) {
                    int worker = writer;
                    writes.add(executor.submit(() -> {
                        ready.countDown();
                        assertTrue(start.await(5, java.util.concurrent.TimeUnit.SECONDS));
                        for (int entry = 0; entry < entriesPerWriter; entry++) {
                            String key = "assets/gt6modern/models/concurrent/" + worker + "_" + entry + ".json";
                            cache.writeIfNeeded(Path.of(key), key.getBytes(StandardCharsets.UTF_8),
                                com.google.common.hash.HashCode.fromInt(entry));
                        }
                        return null;
                    }));
                }
                assertTrue(ready.await(5, java.util.concurrent.TimeUnit.SECONDS));
                start.countDown();
                for (var write : writes) write.get(5, java.util.concurrent.TimeUnit.SECONDS);
                assertEquals(writers * entriesPerWriter, cache.entries().size());
                for (int writer = 0; writer < writers; writer++) {
                    for (int entry = 0; entry < entriesPerWriter; entry++) {
                        String key = "assets/gt6modern/models/concurrent/" + writer + "_" + entry + ".json";
                        assertEquals(key, cache.entries().get(key));
                    }
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The committed text for a provider-relative path, or {@code null} if absent. */
    private static String committed(String path) {
        Path generated = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources");
        Path file = generated.resolve(path);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new AssertionError("cannot read committed resource " + file, exception);
        }
    }

    private static JsonObject parse(String json) {
        return JsonParser.parseReader(new StringReader(json)).getAsJsonObject();
    }

    /** Key-order-insensitive view of a model, matching the saveStable output rules. */
    private static String normalize(JsonObject model) {
        StringBuilder builder = new StringBuilder();
        appendSorted(builder, model, "");
        return builder.toString();
    }

    private static void appendSorted(StringBuilder builder, JsonElement element, String path) {
        if (element.isJsonObject()) {
            builder.append(path).append('{');
            List<String> keys = new ArrayList<>();
            element.getAsJsonObject().keySet().forEach(keys::add);
            keys.sort(String::compareTo);
            for (String key : keys) {
                appendSorted(builder, element.getAsJsonObject().get(key), path + "/" + key);
            }
            builder.append('}');
        } else if (element.isJsonArray()) {
            int index = 0;
            for (JsonElement child : element.getAsJsonArray()) {
                appendSorted(builder, child, path + "[" + index++ + "]");
            }
        } else {
            builder.append(path).append('=').append(element.toString()).append(';');
        }
    }

    /**
     * Captures what the provider passes to {@code saveStable} instead of writing it,
     * so the comparison sees exactly the provider's own output.
     */
    private static final class RecordingCache implements net.minecraft.data.CachedOutput {
        // DataProvider.saveStable calls writeIfNeeded concurrently; join only orders later reads.
        private final java.util.Map<String, String> entries =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());

        @Override
        public void writeIfNeeded(
                Path path, byte[] data, com.google.common.hash.HashCode hashCode) {
            // Nothing is written to disk: the comparison only needs the provider's
            // chosen path and serialised bytes.
            String normalizedKey = path.toString().replace('\\', '/');
            int index = normalizedKey.indexOf("assets/");
            if (index >= 0) {
                normalizedKey = normalizedKey.substring(index);
            }
            entries.put(normalizedKey, new String(data, StandardCharsets.UTF_8));
        }

        private java.util.Map<String, String> entries() {
            return entries;
        }
    }
}
