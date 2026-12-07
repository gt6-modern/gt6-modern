// SPDX-License-Identifier: AGPL-3.0-or-later

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cross-PR file-overlap audit for a batch of open pull requests.
 *
 * <p>Two PRs that touch the same path cannot both merge cleanly, and the earlier #669/#674 pair
 * proved it: each was green alone, and together they were an add/add conflict. This tool answers
 * that question before a batch is handed to review.</p>
 *
 * <p>Input is the JSON produced by the GitHub MCP file listing, either
 * {@code [{"number":615,"files":["a/B.java"]}]} or the raw
 * {@code [{"number":615,"filename":"a/B.java"}]} rows. Output lists every path touched by more
 * than one PR and a summary line; exit code 1 means a conflict was found.</p>
 *
 * <p>Run: {@code java tools/review/PrFileOverlap.java <file.json>}, or
 * {@code java tools/review/PrFileOverlap.java --self-test}.</p>
 */
public final class PrFileOverlap {
    private static final Pattern NUMBER = Pattern.compile("\"number\"\\s*:\\s*(\\d+)");
    private static final Pattern FILENAME = Pattern.compile("\"(?:filename|path)\"\\s*:\\s*\"([^\"]+)\"");

    private PrFileOverlap() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--self-test")) {
            selfTest();
            return;
        }
        if (args.length != 1) {
            System.err.println("usage: PrFileOverlap <file.json> | --self-test");
            System.exit(2);
        }
        String json = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
        var conflicts = conflicts(parse(json));
        conflicts.forEach((path, prs) -> System.out.println(path + " <= " + prs));
        System.out.println("conflictingPaths=" + conflicts.size());
        System.exit(conflicts.isEmpty() ? 0 : 1);
    }

    /** Map of path to the PR numbers touching it, for paths touched by more than one PR. */
    public static Map<String, List<Integer>> conflicts(Map<Integer, List<String>> filesByPr) {
        Map<String, List<Integer>> byPath = new TreeMap<>();
        filesByPr.forEach((pr, files) -> files.forEach(path ->
            byPath.computeIfAbsent(path, ignored -> new ArrayList<>()).add(pr)));
        Map<String, List<Integer>> conflicts = new LinkedHashMap<>();
        byPath.forEach((path, prs) -> {
            if (prs.size() > 1) conflicts.put(path, List.copyOf(new TreeSet<>(prs)));
        });
        return conflicts;
    }

    /** Groups a flat {@code number}/{@code filename} row list into PR -> paths. */
    public static Map<Integer, List<String>> parse(String json) {
        Map<Integer, List<String>> byPr = new TreeMap<>();
        Matcher numbers = NUMBER.matcher(json);
        List<int[]> offsets = new ArrayList<>();
        while (numbers.find()) offsets.add(new int[] {Integer.parseInt(numbers.group(1)), numbers.start()});
        for (int i = 0; i < offsets.size(); i++) {
            int end = i + 1 < offsets.size() ? offsets.get(i + 1)[1] : json.length();
            String chunk = json.substring(offsets.get(i)[1], end);
            Matcher names = FILENAME.matcher(chunk);
            List<String> files = new ArrayList<>();
            while (names.find()) files.add(names.group(1));
            byPr.computeIfAbsent(offsets.get(i)[0], ignored -> new ArrayList<>()).addAll(files);
        }
        return byPr;
    }

    private static void selfTest() {
        String json = "[{\"number\":669,\"filename\":\"a/B.java\"},"
            + "{\"number\":674,\"filename\":\"a/B.java\"},"
            + "{\"number\":675,\"filename\":\"c/D.java\"}]";
        Map<Integer, List<String>> parsed = parse(json);
        check(parsed.size() == 3, "three PRs parsed");
        check(parsed.get(674).equals(List.of("a/B.java")), "path attached to its PR");
        Map<String, List<Integer>> conflicts = conflicts(parsed);
        check(conflicts.size() == 1, "exactly one conflicting path");
        check(conflicts.get("a/B.java").equals(List.of(669, 674)), "both PRs reported in order");
        check(conflicts(new TreeMap<>(Map.of(1, List.of("x"), 2, List.of("y")))).isEmpty(),
            "disjoint PRs are not a conflict");
        System.out.println("self-test OK");
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
