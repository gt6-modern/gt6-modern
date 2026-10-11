// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.common.hash.Hashing;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;

/**
 * B01-owned tint helper. Reads a source PNG (licensed CC0 or project-original
 * shared sprite) from the classpath, multiplies each RGB channel by
 * {@code rgb / 255} (alpha preserved) and writes the result through
 * {@link CachedOutput} so repeat runs are SHA1-deduplicated.
 */
final class B01VisualTextures {
    private B01VisualTextures() {
    }

    static void tint(
        PackOutput output,
        CachedOutput cache,
        String sourceResourcePath,
        String targetLogicalPath,
        int rgb
    ) throws IOException {
        Objects.requireNonNull(output, "output");
        Objects.requireNonNull(cache, "cache");
        BufferedImage source;
        try (InputStream in = B01VisualTextures.class.getResourceAsStream(sourceResourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Missing B01 source texture: " + sourceResourcePath);
            }
            source = ImageIO.read(in);
        }
        if (source == null) {
            throw new IllegalStateException("Unreadable B01 source texture: " + sourceResourcePath);
        }
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        BufferedImage tinted = new BufferedImage(
            source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB
        );
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int sr = (argb >> 16) & 0xFF;
                int sg = (argb >> 8) & 0xFF;
                int sb = argb & 0xFF;
                tinted.setRGB(x, y,
                    (a << 24) | (((sr * r) / 255) << 16) | (((sg * g) / 255) << 8) | ((sb * b) / 255));
            }
        }
        byte[] png = encodePng(tinted);
        Path target = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve("gt6modern")
            .resolve("textures")
            .resolve(targetLogicalPath + ".png");
        Files.createDirectories(target.getParent());
        cache.writeIfNeeded(target, png, Hashing.sha1().hashBytes(png));
    }

    private static byte[] encodePng(BufferedImage image) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ImageIO.write(image, "png", buffer);
        return buffer.toByteArray();
    }
}
