// =============================================================================
// tools/pxl/PxlPixelLock.java - single-file Java 21 dev tool, zero dependencies.
//
// WHY  D191 locks PXL-carried PNGs by pixels, not bytes. That lock had no carrier
// of its own, so a silent pixel edit to a committed PNG could not be reviewed as
// a diff and could not be caught by any committed table. This tool emits the three
// tables D194 names, each regenerated from committed inputs only.
//
// USAGE (from the repository root; the JDK is not on PATH here)
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/PxlPixelLock.java all
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/PxlPixelLock.java lock
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/PxlPixelLock.java tint-targets
//   & "$env:JAVA_HOME\bin\java.exe" tools/pxl/PxlPixelLock.java primary-colours
//   "all" runs the three in that order in one process and is the invocation
//   recorded in every output header. The root is the nearest ancestor of the
//   working directory containing neoforge/src/main/pxl/targets.tsv. Inputs are
//   resolved from that root: targets.tsv plus the PNG its out column names under
//   neoforge/src/main/resources, gt6modern/material_family_map.tsv (no header, 5
//   columns), material-catalog.tsv, and
//   neoforge/src/generated/resources/assets/gt6modern/models/item/**/*.json.
//   Add "--out <dir>" (relative to the root) when the host confines child
//   processes to a scratch directory: the three tables then land there instead of
//   docs/reports/data/ and can be reviewed before they are installed.
//
// OUT 1 docs/reports/data/PXL-PIXEL-LOCK.tsv  out <TAB> width <TAB> height <TAB>
//   pixel_sha256, one row per targets.tsv entry, sorted by out ascending, so the
//   file is byte-identical across runs. The hash is SHA-256 over the decoded RGBA
//   bytes in row-major order, 4 bytes per pixel, upper case hex. Width and height
//   are separate columns because one flat pixel run can be 16x16 or 8x32 and
//   Minecraft sees a different sprite shape. The bytes are canonical: D192 says
//   only alpha is compared where alpha is zero, so R/G/B are forced to 0 wherever
//   A is 0. Files differing only under alpha 0 hash identically; a visible or
//   alpha change does not.
//
// OUT 2 docs/reports/data/tint-targets.tsv
//   material <TAB> material_status <TAB> texture_set <TAB> form <TAB> tint_index
//   <TAB> tint_argb <TAB> artifact. The natural material x form join is 1,497 x 179 =
//   267,963 rows (179 forms = 105 item + 74 block, plan 6.2), past a 50,000 row cap this
//   remediation window set for itself (not a repository rule), so the table keeps only
//   the combinations a delivered generated model actually references with a
//   render-time tint: item models carrying both "neoforge_data.layers" and a
//   "color". artifact is the texture of the layer that colour applies to, always
//   a targets.tsv out. material = longest material-catalog.tsv name prefixing the
//   item id followed by "_", form = the remainder, texture_set = its SET_<name>
//   flag lowercased or "-". Only MIGRATED rows are delivery targets (AGENTS.md
//   #497 / D188). Tinted models that do not split against a material are not
//   material tint targets (tinted fluid buckets) and are omitted; the count goes to
//   stdout, never into this header.
// OUT 3 docs/reports/data/material-family-primary-colours.tsv  side <TAB> set <TAB>
//   shape <TAB> artifact <TAB> width <TAB> height <TAB> opaque_pixels <TAB>
//   distinct_colours <TAB> primary_rgb, one row per material_family_map.tsv row,
//   sorted by side,set,shape. primary_rgb is measured from the pixels: among pixels
//   with alpha != 0 the most frequent RGB triple, ties to the numerically smallest
//   0xRRGGBB; "-" when no pixel has alpha != 0.
//
// PIXEL RULE (same reason as rawImage in neoforge/build.gradle)  Samples come straight
// off the Raster, never through getRGB: Java decodes a colour-type-0 (greyscale) PNG
// as linear grey and converts it to sRGB inside getRGB while the game's stb_image
// reads the stored samples unchanged, so the two differ by up to 16 levels. Only
// 8-bit sample channels are accepted and every offender is refused and listed, so a
// 16-bit import cannot silently hash 0..65535 as 0..255. Palette images are the D193 exception.
// =============================================================================
import javax.imageio.*;
import javax.imageio.stream.*;
import java.awt.image.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;

public final class PxlPixelLock {
    private static final String TARGETS = "neoforge/src/main/pxl/targets.tsv";
    private static final String RESOURCES = "neoforge/src/main/resources";
    private static final String MAP = RESOURCES + "/gt6modern/material_family_map.tsv";
    private static final String CATALOG =
            "core/src/main/resources/org/gt6modern/core/material/generated/material-catalog.tsv";
    private static final String MODELS =
            "neoforge/src/generated/resources/assets/gt6modern/models/item";
    private static final String DATA = "docs/reports/data/";
    private static final Pattern COLOUR = Pattern.compile("\"color\"\\s*:\\s*\"([0-9A-Fa-f]{8})\"");
    private static Path out;  // output base directory; --out overrides it

    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "all" : args[0];
        Path root = findRoot();
        out = root;
        if (args.length == 3 && args[1].equals("--out")) out = root.resolve(args[2]);
        List<String> refused = new ArrayList<>();
        switch (command) {
            case "all" -> { lock(root, refused); tintTargets(root); primaryColours(root, refused); }
            case "lock" -> lock(root, refused);
            case "tint-targets" -> tintTargets(root);
            case "primary-colours" -> primaryColours(root, refused);
            default -> throw new IllegalArgumentException("unknown sub-command '" + command
                    + "'; expected all|lock|tint-targets|primary-colours");
        }
        if (!refused.isEmpty()) {
            throw new IllegalStateException(refused.size() + " image(s) lack 8-bit samples: " + refused);
        }
    }

    private static Path findRoot() {
        for (Path dir = Paths.get("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve(TARGETS))) return dir;
        }
        throw new IllegalStateException("no ancestor of cwd contains " + TARGETS);
    }

    /** One targets.tsv data row: name, entry, out, bindings. */
    private record Target(String name, String entry, String out, String bindings) {}

    private static List<Target> readTargets(Path root) throws Exception {
        List<Target> targets = new ArrayList<>();
        for (String line : Files.readAllLines(root.resolve(TARGETS), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 4) throw new IllegalStateException("short targets.tsv row: " + line);
            targets.add(new Target(f[0], f[1], f[2].trim(), f[3]));
        }
        return targets;
    }

    private static TreeSet<String> knownOuts(Path root) throws Exception {
        TreeSet<String> outs = new TreeSet<>();
        for (Target target : readTargets(root)) outs.add(target.out());
        return outs;
    }

    /** Decoded image: size, canonical RGBA bytes (D192) and the raw ARGB samples. */
    private record Pixels(int width, int height, byte[] rgba, int[] argb) {}

    private static Pixels decode(Path file, List<String> refused) throws Exception {
        try (ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
            if (stream == null) throw new IllegalStateException("unreadable PNG: " + file);
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalStateException("no PNG reader: " + file);
            ImageReader reader = readers.next();
            try {
                // read(0) gives the stored samples; the JDK PNG reader does not
                // implement ImageReader.readRaster(), and read(0) is the only path
                // that keeps grey PNGs out of getRGB's colour management.
                reader.setInput(stream, true, true);
                BufferedImage image = reader.read(0);
                Raster raster = image.getRaster();
                int w = raster.getWidth(), h = raster.getHeight(), n = w * h;
                int[] argb = new int[n];
                if (image.getColorModel() instanceof IndexColorModel palette) {
                    // D193 point 3: indexed art expands through its 8-bit palette.
                    for (int i = 0; i < n; i++) argb[i] = palette.getRGB(raster.getSample(i % w, i / w, 0));
                } else {
                    int bands = raster.getNumBands();
                    for (int b = 0; b < bands; b++) {
                        if (raster.getSampleModel().getSampleSize(b) != 8) {
                            refused.add(file + " band=" + b);
                            return new Pixels(w, h, null, null);
                        }
                    }
                    for (int i = 0; i < n; i++) {
                        int x = i % w, y = i / w;
                        int r = raster.getSample(x, y, 0);
                        int g = bands < 3 ? r : raster.getSample(x, y, 1);
                        int b = bands < 3 ? r : raster.getSample(x, y, 2);
                        int a = bands == 2 ? raster.getSample(x, y, 1)
                                : bands > 3 ? raster.getSample(x, y, 3) : 255;
                        argb[i] = (a << 24) | (r << 16) | (g << 8) | b;
                    }
                }
                byte[] rgba = new byte[n * 4];
                for (int i = 0; i < n; i++) {
                    int p = argb[i], alpha = p >>> 24;
                    int keep = alpha == 0 ? 0 : p;  // D192: RGB under alpha 0 is don't-care
                    rgba[i * 4] = (byte) (keep >>> 16);
                    rgba[i * 4 + 1] = (byte) (keep >>> 8);
                    rgba[i * 4 + 2] = (byte) keep;
                    rgba[i * 4 + 3] = (byte) alpha;
                }
                return new Pixels(w, h, rgba, argb);
            } finally {
                reader.dispose();
            }
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) {
            hex.append(Character.forDigit((b >>> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString().toUpperCase(Locale.ROOT);
    }

    private static void lock(Path root, List<String> refused) throws Exception {
        List<Target> targets = new ArrayList<>(readTargets(root));
        targets.sort(Comparator.comparing(Target::out));
        LinkedHashMap<String, String> rows = new LinkedHashMap<>();
        for (Target target : targets) {
            if (rows.containsKey(target.out())) {
                throw new IllegalStateException("two targets.tsv rows share out=" + target.out());
            }
            Pixels pixels = decode(root.resolve(RESOURCES).resolve(target.out()), refused);
            rows.put(target.out(), pixels.rgba() == null ? null
                    : target.out() + "\t" + pixels.width() + "\t" + pixels.height()
                            + "\t" + sha256(pixels.rgba()));
        }
        if (!refused.isEmpty()) {
            // Fail closed before writing: a table carrying "# REFUSED" rows would be written
            // and then exit non-zero, i.e. a stale lock that reads as current.
            throw new IllegalStateException(refused.size()
                    + " image(s) lack 8-bit samples; nothing written: " + refused);
        }
        List<String> lines = new ArrayList<>(List.of(
                "# PXL pixel lock - generated by tools/pxl/PxlPixelLock.java, do not hand-edit",
                "# command: & \"$env:JAVA_HOME\\bin\\java.exe\" tools/pxl/PxlPixelLock.java all",
                "# columns: out<TAB>width<TAB>height<TAB>pixel_sha256 (tab separated, no header row)",
                "# out is relative to neoforge/src/main/resources; rows are sorted by out ascending",
                "# pixel_sha256 = upper case SHA-256 over the decoded RGBA bytes, row-major, 4 bytes per",
                "# pixel, with R/G/B forced to 0 wherever A is 0 (the D192 alpha-weighted contract). Width",
                "# and height are separate columns: one pixel run can be 16x16 or 8x32."));
        for (Map.Entry<String, String> row : rows.entrySet()) {
            lines.add(row.getValue() == null ? "# REFUSED " + row.getKey() : row.getValue());
        }
        write("PXL-PIXEL-LOCK.tsv", lines);
        System.out.println("lock: " + rows.size() + " artifact(s)");
    }

    private record Material(String status, String textureSet) {}

    private static String base64(String value) {
        if (value.isEmpty()) return "";
        StringBuilder padded = new StringBuilder(value);
        while (padded.length() % 4 != 0) padded.append('=');
        try {
            return new String(Base64.getDecoder().decode(padded.toString()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return "";
        }
    }

    private static Map<String, Material> readMaterials(Path root) throws Exception {
        Map<String, Material> materials = new HashMap<>();
        List<String> lines = Files.readAllLines(root.resolve(CATALOG), StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            String[] f = lines.get(i).split("\t", -1);
            if (f.length < 8) continue;
            String id = base64(f[0]);
            String spec = base64(f[10]) + " " + (f.length > 11 ? base64(f[11]) : "");
            String textureSet = "-";
            int at = spec.indexOf("SET_"), end = at;
            if (at >= 0) {
                while (end < spec.length()
                        && (Character.isLetterOrDigit(spec.charAt(end)) || spec.charAt(end) == '_')) end++;
                textureSet = spec.substring(at + 4, end).toLowerCase(Locale.ROOT);
            }
            int colon = id.indexOf(':');
            materials.put(colon < 0 ? id : id.substring(colon + 1),
                    new Material(base64(f[7]), textureSet));
        }
        return materials;
    }

    /** The single numeric key inside the "layers" object, or null. */
    private static String layerIndex(String json, int layersAt) {
        int open = json.indexOf('{', layersAt), close = open < 0 ? -1 : json.indexOf('}', open);
        for (int i = open; i >= 0 && i < close; i++) {
            if (json.charAt(i) != '"') continue;
            int end = json.indexOf('"', i + 1);
            String token = json.substring(i + 1, end);
            if (!token.isEmpty() && token.chars().allMatch(Character::isDigit)) return token;
            i = end;
        }
        return null;
    }

    private static void tintTargets(Path root) throws Exception {
        Map<String, Material> materials = readMaterials(root);
        List<String> names = new ArrayList<>(materials.keySet());
        // Longest name first, then name order: a fixed rule, not set-iteration order.
        names.sort(Comparator.comparingInt(String::length).reversed().thenComparing(n -> n));
        TreeSet<String> outs = knownOuts(root);
        Path modelRoot = root.resolve(MODELS);
        List<Path> models = new ArrayList<>();
        try (var walk = Files.walk(modelRoot)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json")).forEach(models::add);
        }
        models.sort(Comparator.comparing(p -> modelRoot.relativize(p).toString().replace('\\', '/')));
        List<String> rows = new ArrayList<>();
        int notMaterial = 0;
        for (Path model : models) {
            String json = Files.readString(model, StandardCharsets.UTF_8);
            var colour = COLOUR.matcher(json);
            int layersAt = json.indexOf("\"layers\"");
            if (!colour.find() || layersAt < 0) continue;
            String layerIndex = layerIndex(json, layersAt);
            if (layerIndex == null) continue;
            int keyAt = json.indexOf("\"layer" + layerIndex + "\"");
            if (keyAt < 0) continue;
            int start = json.indexOf('"', json.indexOf(':', keyAt));
            String texture = json.substring(start + 1, json.indexOf('"', start + 1));
            if (!texture.startsWith("gt6modern:")) continue;
            String out = "assets/gt6modern/textures/" + texture.substring(10) + ".png";
            if (!outs.contains(out)) {
                throw new IllegalStateException("tinted layer is not a targets.tsv artifact: "
                        + texture + " (model " + modelRoot.relativize(model) + ")");
            }
            String item = model.getFileName().toString();
            item = item.substring(0, item.length() - 5);
            String materialName = null;
            for (String candidate : names) {
                if (item.length() > candidate.length() && item.startsWith(candidate + "_")) {
                    materialName = candidate;
                    break;
                }
            }
            if (materialName == null) { notMaterial++; continue; }
            Material material = materials.get(materialName);
            rows.add(materialName + "\t" + material.status() + "\t" + material.textureSet() + "\t"
                    + item.substring(materialName.length() + 1) + "\t" + layerIndex + "\t"
                    + colour.group(1).toUpperCase(Locale.ROOT) + "\t" + out);
        }
        rows.sort(Comparator.naturalOrder());
        List<String> lines = new ArrayList<>(List.of(
                "# tint targets - generated by tools/pxl/PxlPixelLock.java, do not hand-edit",
                "# command: & \"$env:JAVA_HOME\\bin\\java.exe\" tools/pxl/PxlPixelLock.java all",
                "# columns: material<TAB>material_status<TAB>texture_set<TAB>form<TAB>tint_index<TAB>tint_argb<TAB>artifact",
                "# Row scope: the natural material x form join is 1,497 x 179 = 267,963 rows (179 forms =",
                "# 105 item + 74 block, plan 6.2). Past the 50,000 row cap this remediation window set for",
                "# itself (not a repo rule), the table keeps only what a delivered generated item model",
                "# actually references with a render-time tint (models/item/**/*.json carrying both",
                "# neoforge_data.layers and a color). artifact is the texture of the layer that colour",
                "# applies to, always a targets.tsv out. material and form come from material-catalog.tsv",
                "# names by longest-prefix split of the item id; texture_set is its SET_<name> flag",
                "# lowercased, and those values are the vocabulary of material_family_map.tsv's set column.",
                "# Tinted models whose id does not split against a material are omitted (tinted fluid",
                "# buckets); the count goes to stdout. Only MIGRATED rows are delivery targets (#497/D188)."));
        lines.addAll(rows);
        write("tint-targets.tsv", lines);
        System.out.println("tint-targets: " + rows.size() + " row(s), " + notMaterial
                + " tinted model(s) omitted as non-material");
    }

    private static void primaryColours(Path root, List<String> refused) throws Exception {
        TreeSet<String> outs = knownOuts(root);
        Map<String, int[]> measured = new HashMap<>();
        Map<String, int[]> sizes = new HashMap<>();
        TreeMap<String, String> rows = new TreeMap<>();
        for (String line : Files.readAllLines(root.resolve(MAP), StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 5) throw new IllegalStateException("map row without 5 columns: " + line);
            String out = "assets/gt6modern/textures/" + f[0] + "/material_family/" + f[3] + ".png";
            if (!outs.contains(out)) {
                throw new IllegalStateException("map artifact is not a targets.tsv out: " + out);
            }
            if (!measured.containsKey(out)) {
                Pixels pixels = decode(root.resolve(RESOURCES).resolve(out), refused);
                if (pixels.argb() == null) throw new IllegalStateException("refused depth in " + out);
                Map<Integer, Integer> histogram = new HashMap<>();
                int opaque = 0;
                for (int p : pixels.argb()) {
                    if ((p >>> 24) != 0) { opaque++; histogram.merge(p & 0xFFFFFF, 1, Integer::sum); }
                }
                int bestRgb = -1, bestCount = 0;
                for (Map.Entry<Integer, Integer> entry : histogram.entrySet()) {
                    int count = entry.getValue(), rgb = entry.getKey();
                    if (count > bestCount || (count == bestCount && rgb < bestRgb)) {
                        bestCount = count;
                        bestRgb = rgb;
                    }
                }
                measured.put(out, new int[] {bestRgb, opaque, histogram.size()});
                sizes.put(out, new int[] {pixels.width(), pixels.height()});
            }
            int[] colour = measured.get(out), size = sizes.get(out);
            String primary = colour[0] < 0 ? "-" : String.format(Locale.ROOT, "%06X", colour[0]);
            rows.put(f[0] + "\t" + f[1] + "\t" + f[2], f[0] + "\t" + f[1] + "\t" + f[2] + "\t" + f[3]
                    + "\t" + size[0] + "\t" + size[1] + "\t" + colour[1] + "\t" + colour[2]
                    + "\t" + primary);
        }
        List<String> lines = new ArrayList<>(List.of(
                "# material-family primary colours - generated by tools/pxl/PxlPixelLock.java, do not hand-edit",
                "# command: & \"$env:JAVA_HOME\\bin\\java.exe\" tools/pxl/PxlPixelLock.java all",
                "# columns: side<TAB>set<TAB>shape<TAB>artifact<TAB>width<TAB>height<TAB>opaque_pixels<TAB>distinct_colours<TAB>primary_rgb",
                "# One row per material_family_map.tsv row (that file has no header), sorted by side,set,shape.",
                "# primary_rgb is measured from the artifact's pixels, not taken from the material catalog:",
                "# among pixels with alpha != 0 it is the most frequent RGB triple, ties to the numerically",
                "# smallest 0xRRGGBB (lexicographically smallest six-digit hex); \"-\" when it has no pixel",
                "# with alpha != 0. artifact is a targets.tsv out; opaque_pixels and distinct_colours",
                "# describe that same alpha != 0 set."));
        lines.addAll(rows.values());
        write("material-family-primary-colours.tsv", lines);
        System.out.println("primary-colours: " + rows.size() + " map row(s), "
                + measured.size() + " distinct artifact(s)");
    }

    private static void write(String name, List<String> lines) throws Exception {
        Path file = out.resolve(DATA).resolve(name);
        Files.createDirectories(file.getParent());
        StringBuilder text = new StringBuilder();
        for (String line : lines) text.append(line).append('\n');
        Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8));
    }

    private PxlPixelLock() {}
}
