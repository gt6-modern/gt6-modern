// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves a {@code material_family} texture through the content-addressed
 * artifact table (D191/D192, S3a).
 *
 * <p>The 41 texture-set directories under {@code textures/{item,block}/material_family}
 * were 11,644 files that contained only 745 distinct images. Each distinct image is
 * now one committed artifact named {@code <shape>[_v<n>]}, and every
 * {@code (side, texture set, shape)} triple maps onto one of them through
 * {@code gt6modern/material_family_map.tsv}. Model references emitted by datagen are
 * generated JSON, while {@link org.gt6modern.neoforge.client.ToolMoldMesh} builds its
 * sprite names at runtime, so both go through this one resolver.</p>
 *
 * <p>An unmapped triple is a defect, not a fallback: the old per-set file no longer
 * exists, so the lookup fails loudly during datagen and tests instead of producing a
 * model that silently renders the missing-texture checkerboard.</p>
 */
public final class MaterialFamilyTextures {
    private static final String MAP_RESOURCE = "/gt6modern/material_family_map.tsv";
    private static final String BLOCK_PREFIX = "block/material_family/";
    private static final String ITEM_PREFIX = "item/material_family/";

    private static volatile Map<String, String> artifacts;

    private MaterialFamilyTextures() {
    }

    /** Artifact name (no extension) for one triple, e.g. {@code blocksolid_v2}. */
    public static String artifact(String side, String textureSet, String shape) {
        String key = side + '\t' + textureSet.toLowerCase(Locale.ROOT) + '\t' + shape;
        String mapped = artifacts().get(key);
        if (mapped == null) {
            throw new IllegalStateException(
                "No material_family artifact for " + side + "/" + textureSet + "/" + shape
                    + "; the content-addressed map is stale"
            );
        }
        return mapped;
    }

    /** Full {@code gt6modern:block/material_family/<artifact>} location. */
    public static String blockLocation(String textureSet, String shape) {
        return "gt6modern:" + blockPath(textureSet, shape);
    }

    /** Full {@code gt6modern:item/material_family/<artifact>} location. */
    public static String itemLocation(String textureSet, String shape) {
        return "gt6modern:" + itemPath(textureSet, shape);
    }

    /** {@code block/material_family/<artifact>} path, without the namespace. */
    public static String blockPath(String textureSet, String shape) {
        return BLOCK_PREFIX + artifact("block", textureSet, shape);
    }

    /** {@code item/material_family/<artifact>} path, without the namespace. */
    public static String itemPath(String textureSet, String shape) {
        return ITEM_PREFIX + artifact("item", textureSet, shape);
    }

    private static Map<String, String> artifacts() {
        Map<String, String> local = artifacts;
        if (local != null) {
            return local;
        }
        local = load();
        artifacts = local;
        return local;
    }

    private static Map<String, String> load() {
        InputStream stream = MaterialFamilyTextures.class.getResourceAsStream(MAP_RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("Missing classpath resource " + MAP_RESOURCE);
        }
        Map<String, String> table = new HashMap<>(2048);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] columns = line.split("\t", -1);
                if (columns.length < 4) {
                    throw new IllegalStateException("Malformed map row: " + line);
                }
                table.put(columns[0] + '\t' + columns[1] + '\t' + columns[2], columns[3]);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + MAP_RESOURCE, exception);
        }
        if (table.isEmpty()) {
            throw new IllegalStateException("Empty map " + MAP_RESOURCE);
        }
        return Map.copyOf(table);
    }
}
