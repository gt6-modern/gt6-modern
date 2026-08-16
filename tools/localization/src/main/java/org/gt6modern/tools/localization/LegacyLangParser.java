// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.tools.localization;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Parser for the string-property subset used by GT6's Forge Configuration file. */
public final class LegacyLangParser {
    public List<LegacyLangEntry> parse(Reader source) throws IOException {
        List<LegacyLangEntry> entries = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(source)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (isStructuralLine(trimmed)) {
                    continue;
                }
                if (trimmed.startsWith("B:")) {
                    continue;
                }
                if (!trimmed.startsWith("S:")) {
                    throw new IllegalArgumentException(
                        "Unsupported legacy language syntax at line " + lineNumber + ": " + line
                    );
                }

                int separator = findUnquotedSeparator(trimmed, 2);
                if (separator < 0) {
                    throw new IllegalArgumentException(
                        "Missing '=' in legacy string property at line " + lineNumber
                    );
                }
                String rawKey = unquote(trimmed.substring(2, separator).trim());
                String value = unquote(trimmed.substring(separator + 1).trim());
                entries.add(new LegacyLangEntry(
                    lineNumber,
                    rawKey,
                    normalizeKey(rawKey),
                    value
                ));
            }
        }
        return List.copyOf(entries);
    }

    public static String normalizeKey(String rawKey) {
        String normalized = rawKey.trim();
        return normalized.endsWith(".name")
            ? normalized.substring(0, normalized.length() - ".name".length())
            : normalized;
    }

    private static boolean isStructuralLine(String line) {
        return line.isEmpty()
            || line.startsWith("#")
            || line.equals("{")
            || line.equals("}")
            || line.endsWith("{");
    }

    private static int findUnquotedSeparator(String value, int start) {
        boolean quoted = false;
        boolean escaped = false;
        for (int index = start; index < value.length(); index++) {
            char character = value.charAt(index);
            if (escaped) {
                escaped = false;
            } else if (character == '\\') {
                escaped = true;
            } else if (character == '"') {
                quoted = !quoted;
            } else if (character == '=' && !quoted) {
                return index;
            }
        }
        return -1;
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            String body = value.substring(1, value.length() - 1);
            return body.replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return value;
    }
}
