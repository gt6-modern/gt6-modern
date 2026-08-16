// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.tools.localization;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Reviewed legacy-to-modern mapping plus pinned source metadata. */
public record LegacyKeyMapping(
    JsonObject source,
    JsonObject distribution,
    Map<String, List<String>> mappings,
    Set<String> obsolete
) {
    public LegacyKeyMapping {
        source = source.deepCopy();
        distribution = distribution.deepCopy();
        Map<String, List<String>> copiedMappings = new TreeMap<>();
        mappings.forEach((key, value) -> copiedMappings.put(key, List.copyOf(value)));
        mappings = Collections.unmodifiableMap(copiedMappings);
        obsolete = Collections.unmodifiableSet(new TreeSet<>(obsolete));
    }

    public static LegacyKeyMapping load(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.get("schema").getAsInt() != 1) {
                throw new IllegalArgumentException("Unsupported mapping schema");
            }
            Map<String, List<String>> mappings = new TreeMap<>();
            for (Map.Entry<String, JsonElement> entry
                    : root.getAsJsonObject("mappings").entrySet()) {
                List<String> targets = new ArrayList<>();
                entry.getValue().getAsJsonArray().forEach(
                    target -> targets.add(target.getAsString())
                );
                mappings.put(entry.getKey(), targets);
            }
            Set<String> obsolete = new TreeSet<>();
            root.getAsJsonArray("obsolete").forEach(
                key -> obsolete.add(key.getAsString())
            );
            return new LegacyKeyMapping(
                root.getAsJsonObject("source"),
                root.getAsJsonObject("distribution"),
                mappings,
                obsolete
            );
        }
    }

    public JsonObject sourceCopy() {
        return source.deepCopy();
    }

    public JsonObject distributionCopy() {
        return distribution.deepCopy();
    }
}
