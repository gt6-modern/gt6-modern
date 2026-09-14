// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Versioned pure serialization of {@link BumbleGenes} to and from a portable string.
 *
 * <p>The legacy representation was an unversioned 1.7.10 NBT compound under
 * {@code "gt.bumble"}; per the persistence policy the modern schema models the semantic
 * gene state and carries an explicit version tag so future revisions stay loadable.
 * Encoded strings are deterministic and round-trip exactly; decoding clamps through the
 * {@link BumbleGenes} constructor invariants and rejects unknown versions or payloads.</p>
 */
public final class BumbleGeneCodec {
    /** Current schema version tag, first and only field of the encoded form. */
    public static final int SCHEMA_VERSION = 1;

    private static final String HEADER = "bumble.genes/" + SCHEMA_VERSION;
    private static final char SEPARATOR = ';';
    private static final char KEY_VALUE = '=';

    private BumbleGeneCodec() {
    }

    /** Deterministic versioned text encoding; never returns an empty payload. */
    public static String encode(BumbleGenes genes) {
        StringBuilder out = new StringBuilder(160);
        out.append(HEADER);
        field(out, "hmMin", Float.toString(genes.humidityMin()));
        field(out, "hmMax", Float.toString(genes.humidityMax()));
        field(out, "tMin", Long.toString(genes.temperatureMin()));
        field(out, "tMax", Long.toString(genes.temperatureMax()));
        field(out, "offspring", Integer.toString(genes.offspring()));
        field(out, "workforce", Integer.toString(genes.workforce()));
        field(out, "aggro", Integer.toString(genes.aggressiveness()));
        field(out, "lifespan", Integer.toString(genes.lifespan()));
        field(out, "rainproof", flag(genes.rainproof()));
        field(out, "stormproof", flag(genes.stormproof()));
        field(out, "day", flag(genes.dayActive()));
        field(out, "night", flag(genes.nightActive()));
        field(out, "inside", flag(genes.insideActive()));
        field(out, "outside", flag(genes.outsideActive()));
        return out.toString();
    }

    /**
     * Strict decoding: unknown schema versions, unknown keys, missing keys, duplicates
     * and malformed values yield {@link Optional#empty()} instead of partial genes.
     */
    public static Optional<BumbleGenes> decode(String encoded) {
        if (encoded == null || !encoded.startsWith(HEADER)) {
            return Optional.empty();
        }
        String body = encoded.substring(HEADER.length());
        Map<String, String> fields = new HashMap<>();
        int start = 0;
        while (start < body.length()) {
            if (body.charAt(start) != SEPARATOR) {
                return Optional.empty();
            }
            start++;
            int end = body.indexOf(SEPARATOR, start);
            if (end < 0) {
                end = body.length();
            }
            String pair = body.substring(start, end);
            int split = pair.indexOf(KEY_VALUE);
            if (split <= 0 || pair.indexOf(KEY_VALUE, split + 1) >= 0) {
                return Optional.empty();
            }
            if (fields.putIfAbsent(pair.substring(0, split), pair.substring(split + 1)) != null) {
                return Optional.empty();
            }
            start = end;
        }
        if (fields.size() != 14) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BumbleGenes(
                requireFloat(fields, "hmMin"),
                requireFloat(fields, "hmMax"),
                requireLong(fields, "tMin"),
                requireLong(fields, "tMax"),
                requireInt(fields, "offspring"),
                requireInt(fields, "workforce"),
                requireInt(fields, "aggro"),
                requireInt(fields, "lifespan"),
                requireFlag(fields, "rainproof"),
                requireFlag(fields, "stormproof"),
                requireFlag(fields, "day"),
                requireFlag(fields, "night"),
                requireFlag(fields, "inside"),
                requireFlag(fields, "outside")));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    private static void field(StringBuilder out, String key, String value) {
        out.append(SEPARATOR).append(key).append(KEY_VALUE).append(value);
    }

    private static String flag(boolean value) {
        return value ? "1" : "0";
    }

    private static boolean requireFlag(Map<String, String> fields, String key) {
        return switch (require(fields, key)) {
            case "0" -> false;
            case "1" -> true;
            default -> throw new IllegalArgumentException(key);
        };
    }

    private static float requireFloat(Map<String, String> fields, String key) {
        return Float.parseFloat(require(fields, key));
    }

    private static long requireLong(Map<String, String> fields, String key) {
        return Long.parseLong(require(fields, key));
    }

    private static int requireInt(Map<String, String> fields, String key) {
        return Integer.parseInt(require(fields, key));
    }

    private static String require(Map<String, String> fields, String key) {
        String value = fields.get(key);
        if (value == null) {
            throw new IllegalArgumentException(key);
        }
        return value;
    }
}
