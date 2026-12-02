// =============================================================================
// tools/pxl/MapVerify.java - single-file Java 21 dev tool, zero dependencies.
//
// WHY  D194's PXL-PIXEL-LOCK.tsv and material_family_map.tsv lock the *current*
// state of the S3a content-addressed collapse, but neither replays its argument.
// The S3a claim (ASSET_PROVENANCE.md, 2026-11-19) is that each of the 11,644
// pre-dedup per-family PNGs is alpha-weighted-equal (D192) to the artifact its
// (side, set, shape) triple now resolves to. That argument was only ever shown by
// a one-off scratch script; this tool makes it a re-runnable, committed check.
//
// WHAT  For every row of neoforge/src/main/resources/gt6modern/material_family_map.tsv
// the tool resolves two pixels sources and compares them per pixel under the D192
// rule (RGBA must match wherever alpha != 0; only alpha is compared where alpha == 0):
//   source   legacy-reference/src/main/resources/assets/gregtech/textures/
//            {items|blocks}/materialicons/<SET>/<legacyFile>.png
//            These are the unmodified originals S3a copied from (ASSET_PROVENANCE
//            S3a 'Sources'): set.toUpperCase() names the legacy directory, and the
//            map's shape column is exactly the legacy file base lowercased.
//   artifact neoforge/src/main/resources/assets/gt6modern/textures/
//            {item|block}/material_family/<artifact>.png
// It prints an ASSET_PROVENANCE.md-shaped summary line and exits non-zero on any
// mismatch or unresolved source/artifact.
//
// USAGE (repository root; the JDK is not on PATH here):
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/MapVerify.java
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/MapVerify.java --verbose
// The root is the nearest ancestor of the working directory containing
// neoforge/src/main/pxl/targets.tsv (same discovery as PxlPixelLock.java).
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

    public static void main(String[] args) throws Exception {
        boolean verbose = args.length > 0 && args[0].equals("--verbose");
        Path root = findRoot();
        List<String[]> rows = readMap(root);
        Map<String, Path> itemDirs = setDirs(root, "items");
        Map<String, Path> blockDirs = setDirs(root, "blocks");
        int equal = 0, mismatch = 0, missingArtifact = 0, missingSource = 0;
        List<String> problems = new ArrayList<>();
        for (String[] r : rows) {
            String side = r[0], set = r[1], shape = r[2], artifact = r[3];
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
        String summary = "alpha_equal=" + equal + " mismatch=" + mismatch
                + " missing_artifact=" + missingArtifact + " missing_source=" + missingSource;
        System.out.println(summary);
        if (verbose || !problems.isEmpty()) {
            for (String p : problems) System.out.println("  " + p);
        }
        if (mismatch != 0 || missingArtifact != 0 || missingSource != 0) {
            throw new IllegalStateException("MapVerify failed: " + summary);
        }
    }

    /** D192: RGBA equal where alpha != 0, alpha alone where alpha == 0; sizes must match. */
    private static boolean alphaEqual(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int pa = a.getRGB(x, y);
                int pb = b.getRGB(x, y);
                int aa = (pa >>> 24) & 0xFF;
                int ab = (pb >>> 24) & 0xFF;
                if (aa == 0 && ab == 0) continue;              // both hidden: alpha equal
                if (aa != ab) return false;                    // visible vs hidden / alpha differs
                if ((pa & 0xFFFFFF) != (pb & 0xFFFFFF)) return false; // visible RGB must match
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

    /** set name (lowercase) -> legacy materialicons directory, matched by dir name lowercased. */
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

    /** Resolve a shape to its legacy .png: base name lowercased equals the shape column. */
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