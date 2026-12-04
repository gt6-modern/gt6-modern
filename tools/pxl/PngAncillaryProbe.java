// =============================================================================
// tools/pxl/PngAncillaryProbe.java - single-file Java 21 dev tool, zero dependencies.
//
// WHY  Issue #543: 12 PNGs under textures/block/fluid/source carry ancillary zTXt +
// iCCP chunks. A Pillow-based census mislabelled 10 as "corrupt"; the same bytes decode
// fine in Java ImageIO (255/255). This pins a self-check: decode the iCCP set before
// trusting a texture tool, and generate the list from an iCCP chunk scan.
//
// WHAT  Walks a texture directory, parses each PNG's chunk headers (no pixel work) to
// list iCCP / zTXt / iTXt files, then decodes every file with ImageIO. Exits non-zero
// if any file fails to decode. Chunk skipping is bounded: a truncated file, a missing
// IEND or a negative/oversized chunk length fails fast with IOException instead of
// looping on EOF.
//
// USAGE: & "$env:JAVA_HOME\bin\java.exe" tools/pxl/PngAncillaryProbe.java [<dir>]
// =============================================================================
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public final class PngAncillaryProbe {
    private static final String DEFAULT_DIR =
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid/source";
    private static final Set<String> ANCILLARY = Set.of("iCCP", "zTXt", "iTXt");

    public static void main(String[] args) throws Exception {
        Path dir = Paths.get(args.length > 0 ? args[0] : DEFAULT_DIR).toAbsolutePath();
        if (!Files.isDirectory(dir)) {
            throw new IllegalStateException("not a directory: " + dir);
        }
        List<Path> pngs = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
                .sorted()
                .forEach(pngs::add);
        }
        int decodedOk = 0, decodedFailed = 0;
        List<String> ancillaryRows = new ArrayList<>();
        for (Path png : pngs) {
            Set<String> chunks = chunkTypes(png);
            boolean flagged = chunks.stream().anyMatch(ANCILLARY::contains);
            BufferedImage img = ImageIO.read(png.toFile());
            if (img == null) {
                decodedFailed++;
                System.out.println("  DECODE-FAIL " + dir.relativize(png) + " chunks=" + chunks);
                continue;
            }
            decodedOk++;
            if (flagged) {
                ancillaryRows.add(dir.relativize(png) + " " + img.getWidth() + "x"
                        + img.getHeight() + " " + chunks);
            }
        }
        System.out.println("png-scan: dir=" + dir);
        System.out.println("files=" + pngs.size() + " decoded_ok=" + decodedOk
                + " decoded_failed=" + decodedFailed);
        System.out.println("ancillary(iCCP/zTXt/iTXt) files=" + ancillaryRows.size());
        for (String row : ancillaryRows) System.out.println("  " + row);
        if (decodedFailed != 0) {
            throw new IllegalStateException(decodedFailed + " PNG(s) failed to decode under ImageIO");
        }
    }

    /** Chunk type names in file order; fails fast on a truncated or malformed file. */
    private static Set<String> chunkTypes(Path png) throws IOException {
        Set<String> types = new TreeSet<>();
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(png)))) {
            byte[] sig = new byte[8];
            in.readFully(sig);
            if (sig[0] != (byte) 0x89 || sig[1] != 'P' || sig[2] != 'N' || sig[3] != 'G') {
                throw new IOException("not a PNG: " + png);
            }
            boolean sawIend = false;
            while (!sawIend) {
                int length = in.readInt();
                if (length < 0 || length > Integer.MAX_VALUE - 12) {
                    throw new IOException("invalid PNG chunk length " + length + ": " + png);
                }
                byte[] typeBytes = new byte[4];
                in.readFully(typeBytes);
                String type = new String(typeBytes, StandardCharsets.US_ASCII);
                types.add(type);
                long remaining = (long) length + 4; // chunk data + CRC
                while (remaining > 0) {
                    int step = (int) Math.min(remaining, 8192);
                    int read = in.readNBytes(step).length;
                    if (read == 0) {
                        throw new IOException("truncated PNG chunk " + type + ": " + png);
                    }
                    remaining -= read;
                }
                if ("IEND".equals(type)) sawIend = true;
            }
        }
        return types;
    }
}
