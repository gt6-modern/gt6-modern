// SPDX-License-Identifier: AGPL-3.0-or-later

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Cross-PR file-overlap audit for a batch of open pull requests.
 *
 * <p>Overlap is a review risk, not proof of a merge conflict: two PRs touching the same path may
 * still merge cleanly. The #669/#674 pair is why the check exists — each was green alone and the
 * pair was an add/add conflict.</p>
 *
 * <p>Input is a JSON array whose elements each carry a {@code number} plus either a
 * {@code files} array or a single {@code filename}/{@code path}. Property order is irrelevant
 * because the input is parsed as JSON, not sliced by text position.</p>
 *
 * <p>Exit codes: {@code 0} no overlap, {@code 1} overlap found, {@code 2} usage, read or parse
 * failure. Run {@code java tools/review/PrFileOverlap.java <file.json>} or
 * {@code java tools/review/PrFileOverlap.java --self-test}.</p>
 */
public final class PrFileOverlap {
    private PrFileOverlap() {}

    public static void main(String[] args) {
        int code;
        try {
            code = run(args);
        } catch (IOException | IllegalArgumentException failure) {
            System.err.println("error: " + failure.getMessage());
            code = 2;
        }
        System.exit(code);
    }

    /** CLI entry point without {@link System#exit}, so the contract is testable in-process. */
    static int run(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("--self-test")) {
            selfTest();
            System.out.println("self-test OK");
            return 0;
        }
        if (args.length != 1) {
            System.err.println("usage: PrFileOverlap <file.json> | --self-test");
            return 2;
        }
        String json = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
        Map<Integer, List<String>> filesByPr = parse(json);
        Map<String, List<Integer>> conflicts = conflicts(filesByPr);
        conflicts.forEach((path, prs) -> System.out.println(path + " <= " + prs));
        System.out.println("conflictingPaths=" + conflicts.size());
        return conflicts.isEmpty() ? 0 : 1;
    }

    /** Paths touched by more than one PR, each PR listed once in ascending order. */
    public static Map<String, List<Integer>> conflicts(Map<Integer, List<String>> filesByPr) {
        Map<String, TreeSet<Integer>> byPath = new TreeMap<>();
        filesByPr.forEach((pr, files) -> files.forEach(path ->
            byPath.computeIfAbsent(path, ignored -> new TreeSet<>()).add(pr)));
        Map<String, List<Integer>> conflicts = new LinkedHashMap<>();
        byPath.forEach((path, prs) -> {
            if (prs.size() > 1) conflicts.put(path, List.copyOf(prs));
        });
        return conflicts;
    }

    /** PR number to its distinct file paths, from the documented JSON array. */
    public static Map<Integer, List<String>> parse(String json) {
        Object root = new Json(json).document();
        if (!(root instanceof List<?> rows)) {
            throw new IllegalArgumentException("input must be a JSON array");
        }
        Map<Integer, TreeSet<String>> byPr = new TreeMap<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> object)) {
                throw new IllegalArgumentException("every array element must be a JSON object");
            }
            Object number = object.get("number");
            if (!(number instanceof Long value)) {
                throw new IllegalArgumentException("every element needs a numeric \"number\"");
            }
            TreeSet<String> files = byPr.computeIfAbsent(Math.toIntExact(value), ignored -> new TreeSet<>());
            Object list = object.get("files");
            if (list instanceof List<?> names) {
                for (Object name : names) files.add(requirePath(name));
            } else {
                Object single = object.containsKey("filename") ? object.get("filename") : object.get("path");
                if (single != null) files.add(requirePath(single));
            }
        }
        Map<Integer, List<String>> result = new LinkedHashMap<>();
        byPr.forEach((pr, files) -> result.put(pr, List.copyOf(files)));
        return result;
    }

    private static String requirePath(Object value) {
        if (!(value instanceof String path) || path.isBlank()) {
            throw new IllegalArgumentException("file entries must be non-blank strings");
        }
        return path;
    }

    private static void selfTest() {
        // Both documented shapes, including the files array.
        Map<Integer, List<String>> filesShape = parse("[{\"number\":615,\"files\":[\"a/B.java\",\"c/D.java\"]}]");
        check(filesShape.get(615).equals(List.of("a/B.java", "c/D.java")), "files array shape");
        // Property order must not matter.
        Map<Integer, List<String>> reordered = parse("[{\"filename\":\"b\",\"number\":2},{\"number\":1,\"filename\":\"a\"}]");
        check(reordered.get(1).equals(List.of("a")) && reordered.get(2).equals(List.of("b")),
            "property order independence");
        check(parse("[{\"number\":3,\"path\":\"x/Y.java\"}]").get(3).equals(List.of("x/Y.java")),
            "path alias accepted");
        // A path listed twice by one PR is not a cross-PR overlap.
        check(conflicts(parse("[{\"number\":1,\"files\":[\"a\",\"a\"]}]")).isEmpty(),
            "duplicate inside one PR is not a conflict");
        // Disjoint PRs are not a conflict.
        check(conflicts(parse("[{\"number\":1,\"filename\":\"x\"},{\"number\":2,\"filename\":\"y\"}]"))
            .isEmpty(), "disjoint PRs are not a conflict");
        // The #669/#674 shape.
        Map<String, List<Integer>> overlap = conflicts(parse(
            "[{\"number\":674,\"filename\":\"a/B.java\"},{\"number\":669,\"filename\":\"a/B.java\"}]"));
        check(overlap.get("a/B.java").equals(List.of(669, 674)), "overlap reported once per PR, ascending");
        // Malformed input is a parse failure, never an empty clean result.
        checkThrows("[] trailing", "[{\"number\":1}] trailing");
        checkThrows("object root", "{\"number\":1}");
        checkThrows("missing number", "[{\"filename\":\"a\"}]");
        checkThrows("blank path", "[{\"number\":1,\"filename\":\"  \"}]");
        // Exit-code contract through the CLI entry point.
        try {
            Path sample = Files.createTempFile("overlap", ".json");
            Files.writeString(sample, "[{\"number\":1,\"filename\":\"x\"}]");
            check(run(new String[] {sample.toString()}) == 0, "no-overlap exit code");
            Files.writeString(sample, "[{\"number\":1,\"filename\":\"x\"},{\"number\":2,\"filename\":\"x\"}]");
            check(run(new String[] {sample.toString()}) == 1, "overlap exit code");
            Files.deleteIfExists(sample);
            check(run(new String[] {}) == 2, "usage exit code");
        } catch (IOException failure) {
            throw new AssertionError("self-test I/O failed", failure);
        }
    }

    private static void checkThrows(String what, String json) {
        try {
            parse(json);
            throw new AssertionError("expected rejection: " + what);
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    /** Minimal strict JSON reader: objects, arrays, strings, integers, true/false/null. */
    private static final class Json {
        private final String text;
        private int index;

        Json(String text) {
            this.text = text;
        }

        Object document() {
            Object value = value();
            skipWhitespace();
            if (index != text.length()) throw new IllegalArgumentException("trailing content at " + index);
            return value;
        }

        private Object value() {
            skipWhitespace();
            if (index >= text.length()) throw new IllegalArgumentException("unexpected end of input");
            char c = text.charAt(index);
            return switch (c) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> string();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> number();
            };
        }

        private Map<String, Object> object() {
            index++;
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek() == '}') { index++; return map; }
            while (true) {
                skipWhitespace();
                String key = string();
                skipWhitespace();
                expect(':');
                map.put(key, value());
                skipWhitespace();
                char c = next();
                if (c == '}') return map;
                if (c != ',') throw new IllegalArgumentException("expected ',' or '}' at " + index);
            }
        }

        private List<Object> array() {
            index++;
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek() == ']') { index++; return list; }
            while (true) {
                list.add(value());
                skipWhitespace();
                char c = next();
                if (c == ']') return list;
                if (c != ',') throw new IllegalArgumentException("expected ',' or ']' at " + index);
            }
        }

        private String string() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') return out.toString();
                if (c == '\\') {
                    char escaped = next();
                    out.append(switch (escaped) {
                        case '"' -> '"';
                        case '\\' -> '\\';
                        case '/' -> '/';
                        case 'b' -> '\b';
                        case 'f' -> '\f';
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        default -> throw new IllegalArgumentException("unsupported escape at " + index);
                    });
                } else {
                    out.append(c);
                }
            }
        }

        private Long number() {
            int start = index;
            if (peek() == '-') index++;
            while (index < text.length() && Character.isDigit(text.charAt(index))) index++;
            if (start == index) throw new IllegalArgumentException("expected a value at " + start);
            return Long.parseLong(text.substring(start, index));
        }

        private Object literal(String word, Object value) {
            if (!text.startsWith(word, index)) throw new IllegalArgumentException("bad literal at " + index);
            index += word.length();
            return value;
        }

        private char peek() {
            if (index >= text.length()) throw new IllegalArgumentException("unexpected end of input");
            return text.charAt(index);
        }

        private char next() {
            char c = peek();
            index++;
            return c;
        }

        private void expect(char expected) {
            if (next() != expected) throw new IllegalArgumentException("expected '" + expected + "' at " + (index - 1));
        }

        private void skipWhitespace() {
            while (index < text.length() && Character.isWhitespace(text.charAt(index))) index++;
        }
    }
}
