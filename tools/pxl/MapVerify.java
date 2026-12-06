// =============================================================================
// tools/pxl/MapVerify.java - single-file Java 21 dev tool, zero dependencies.
//
// WHY  S3a (ASSET_PROVENANCE.md, 2026-11-19) collapsed 11,644 material_family PNGs into
// 745 content-addressed artifacts and claimed every old file is alpha-weighted-equal
// (D192) to the artifact its (side, set, shape) triple now resolves to. That argument
// was only a one-off scratch script; this tool replays it AND checks the resolver's own
// completeness, because comparing the current map to itself cannot prove nothing was
// dropped: a deleted row (or an emptied file) would otherwise shrink the success count
// and still exit zero.
//
// WHAT  Reads neoforge/src/main/resources/gt6modern/material_family_map.tsv and, for
// every row, compares the shipped artifact PNG with the pinned legacy original it was
// copied from under D192 (RGBA equal where alpha != 0, alpha alone where alpha == 0).
// It also fails on: a duplicate (side,set,shape) triple, an inconsistent or wrong
// column-5 multiplicity, and a total that is not the committed 11,644 triples / 745
// (side,artifact) artifacts. Success therefore also proves the map is complete.
//
// USAGE (repository root; the JDK is not on PATH here):
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/MapVerify.java [--verbose]
// Prints `alpha_equal=.. mismatch=.. missing_artifact=.. missing_source=..` and
// `triples=11644 artifacts=745`; exits non-zero on any drift, gap or duplicate.
// =============================================================================
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class MapVerify {
    private static final String TARGETS = "neoforge/src/main/pxl/targets.tsv";
    private static final String RESOURCES = "neoforge/src/main/resources";
    private static final String MAP = RESOURCES + "/gt6modern/material_family_map.tsv";
    private static final String LEGACY_ICONS =
            "legacy-reference/src/main/resources/assets/gregtech/textures";
    private static final int EXPECTED_TRIPLES = 11_644;
    private static final int EXPECTED_ARTIFACTS = 745;

    public static void main(String[] args) throws Exception {
        boolean verbose = args.length > 0 && args[0].equals("--verbose");
        Path root = findRoot();
        List<String[]> rows = readMap(root);
        Map<String, Path> itemDirs = setDirs(root, "items");
        Map<String, Path> blockDirs = setDirs(root, "blocks");
        int equal = 0, mismatch = 0, missingArtifact = 0, missingSource = 0;
        int duplicateTriples = 0, multiplicityProblems = 0;
        List<String> problems = new ArrayList<>();
        Set<String> triples = new LinkedHashSet<>();
        Map<String, Integer> artifactRows = new TreeMap<>();
        Map<String, Integer> declaredMultiplicity = new TreeMap<>();
        for (String[] r : rows) {
            String side = r[0], set = r[1], shape = r[2], artifact = r[3];
            String triple = side + "\u0001" + set + "\u0001" + shape;
            if (!triples.add(triple)) {
                duplicateTriples++;
                problems.add("duplicate triple " + side + "/" + set + "/" + shape);
            }
            String artifactKey = side + "\u0001" + artifact;
            artifactRows.merge(artifactKey, 1, Integer::sum);
            int multiplicity;
            try {
                multiplicity = Integer.parseInt(r[4].trim());
            } catch (NumberFormatException ex) {
                multiplicityProblems++;
                problems.add("bad multiplicity for " + artifactKey + ": " + r[4]);
                continue;
            }
            Integer previous = declaredMultiplicity.putIfAbsent(artifactKey, multiplicity);
            if (previous != null && previous != multiplicity) {
                multiplicityProblems++;
                problems.add("inconsistent multiplicity for " + artifactKey);
            }

            Path artifactPath = root.resolve(RESOURCES + "/assets/gt6modern/textures/"
                    + side + "/material_family/" + artifact + ".png");
            Map<String, Path> dirs = side.equals("item") ? itemDirs : blockDirs;
            Path setDir = dirs.get(set);
            Path sourcePath = setDir == null ? null : legacyFile(setDir, shape);
            if (!Files.isRegularFile(artifactPath)) {
                missingArtifact++;
                problems.add("missing artifact " + artifactPath);
                continue;
            }
            if (sourcePath == null || !Files.isRegularFile(sourcePath)) {
                missingSource++;
                problems.add("missing source for " + side + "/" + set + "/" + shape);
                continue;
            }
            BufferedImage source = ImageIO.read(sourcePath.toFile());
            BufferedImage art = ImageIO.read(artifactPath.toFile());
            if (source == null || art == null) {
                missingSource++;
                problems.add("undecodable " + (source == null ? sourcePath : artifactPath));
                continue;
            }
            if (alphaEqual(source, art)) {
                equal++;
            } else {
                mismatch++;
                problems.add("mismatch " + side + "/" + set + "/" + shape + " -> " + artifact);
            }
        }
        for (Map.Entry<String, Integer> entry : artifactRows.entrySet()) {
            Integer declared = declaredMultiplicity.get(entry.getKey());
            if (declared == null || declared.intValue() != entry.getValue()) {
                multiplicityProblems++;
                problems.add("multiplicity mismatch " + entry.getKey() + ": rows="
                        + entry.getValue() + " declared=" + declared);
            }
        }
        int tripleCount = triples.size();
        int artifactCount = artifactRows.size();
        boolean complete = tripleCount == EXPECTED_TRIPLES && artifactCount == EXPECTED_ARTIFACTS;
        if (!complete) {
            problems.add("incomplete resolver: triples=" + tripleCount + " (expected "
                    + EXPECTED_TRIPLES + "), artifacts=" + artifactCount + " (expected "
                    + EXPECTED_ARTIFACTS + ")");
        }
        String summary = "alpha_equal=" + equal + " mismatch=" + mismatch
                + " missing_artifact=" + missingArtifact + " missing_source=" + missingSource
                + " duplicate_triples=" + duplicateTriples
                + " multiplicity_problems=" + multiplicityProblems;
        System.out.println(summary);
        System.out.println("triples=" + tripleCount + " artifacts=" + artifactCount);
        if (verbose || !problems.isEmpty()) {
            for (String p : problems) System.out.println("  " + p);
        }
        if (mismatch != 0 || missingArtifact != 0 || missingSource != 0
                || duplicateTriples != 0 || multiplicityProblems != 0 || !complete) {
            throw new IllegalStateException("MapVerify failed: " + summary);
        }
    }

    /** D192: RGBA equal where alpha != 0, alpha alone where alpha == 0; sizes must match. */
    private static boolean alphaEqual(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int pa = a.getRGB(x, y), pb = b.getRGB(x, y);
                int aa = (pa >>> 24) & 0xFF, ab = (pb >>> 24) & 0xFF;
                if (aa == 0 && ab == 0) continue;
                if (aa != ab) return false;
                if ((pa & 0xFFFFFF) != (pb & 0xFFFFFF)) return false;
            }
        }
        return true;
    }

    private static List<String[]> readMap(Path root) throws Exception {
        List<String[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(root.resolve(MAP), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 5) throw new IllegalStateException("short map row: " + line);
            rows.add(f);
        }
        return rows;
    }

    private static Map<String, Path> setDirs(Path root, String kind) throws Exception {
        Path materialicons = root.resolve(LEGACY_ICONS + "/" + kind + "/materialicons");
        Map<String, Path> dirs = new HashMap<>();
        if (!Files.isDirectory(materialicons)) return dirs;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(materialicons)) {
            for (Path dir : ds) {
                if (Files.isDirectory(dir)) {
                    dirs.put(dir.getFileName().toString().toLowerCase(Locale.ROOT), dir);
                }
            }
        }
        return dirs;
    }

    private static Path legacyFile(Path setDir, String shape) throws Exception {
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(setDir, "*.png")) {
            for (Path p : ds) {
                String name = p.getFileName().toString();
                String base = name.substring(0, name.length() - 4).toLowerCase(Locale.ROOT);
                if (base.equals(shape)) return p;
            }
        }
        return null;
    }

    private static Path findRoot() {
        for (Path dir = Paths.get("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve(TARGETS))) return dir;
        }
        throw new IllegalStateException("no ancestor of cwd contains " + TARGETS);
    }
}
