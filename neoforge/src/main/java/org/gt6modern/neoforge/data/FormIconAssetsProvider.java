// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;

/**
 * P12-H02 B2-A (T-H02-10): generates item models and project-original shape
 * textures for the content-catalog form icons covered by {@link FormIconRules}.
 *
 * <p>Determinism: every PNG is drawn from fixed geometry primitives per shape
 * class, so identical inputs produce byte-identical outputs on the same JVM.
 * Aesthetics stay owned by P12-H06; this batch only removes the vanilla
 * placeholder dependency and applies the reviewed tint discipline.</p>
 *
 * <p>Shapes listed in {@link #PXL_OWNED_SHAPES} are no longer produced here:
 * their pixels are owned by a committed PXL source under
 * {@code neoforge/src/main/pxl} (D191). Datagen only asserts that the committed
 * artifact exists, and {@code :neoforge:verifyPxl} holds the artifact to the
 * source pixels.</p>
 */
public final class FormIconAssetsProvider implements DataProvider {
    /**
     * Shapes whose pixels come from a committed PXL source. Datagen must never
     * overwrite these artifacts; {@link FormIconShapeArt#draw(String)} stays for
     * shapes added later and as the pixel oracle for the migrated ones.
     *
     * <p>S1 migrated {@code ring} as the pilot; S3b migrated the remaining 19 so
     * every committed {@code form_shape} PNG has a text source (D191/D193).</p>
     */
    static final Set<String> PXL_OWNED_SHAPES = Set.of(
        "battery", "bolt", "bottle", "bottle_fill", "bucket", "bucket_fill",
        "cable", "capsule", "chunk", "gear", "gem", "generic_block", "lens",
        "paper", "pipe", "plant", "plate", "ring", "rod", "wire"
    );

    private final PackOutput output;
    private final Path mainResourcesRoot;

    public FormIconAssetsProvider(PackOutput output) {
        this.output = output;
        // Shape PNGs are committed, regenerable assets and must live in
        // src/main/resources: the datagen HashCache purge deletes any file in
        // the generated root that the cache does not track, which would wipe
        // byte writes between runs.
        Path generatedRoot = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
        this.mainResourcesRoot = Path.of(
            generatedRoot.toString().replace(
                "src" + java.io.File.separator + "generated",
                "src" + java.io.File.separator + "main"
            )
        );
    }

    /** ITEM-kind content-catalog form entries owned by the B2-A rule set. */
    public static List<FormCatalogEntry> ownedForms() {
        List<FormCatalogEntry> owned = new ArrayList<>();
        for (FormCatalogEntry form : CompleteContentCatalog.loadDefault().activeForms()) {
            if (FormIconRules.ownsForm(form.kind())) {
                owned.add(form);
            }
        }
        return List.copyOf(owned);
    }

    /** Distinct project-original shape names required by the owned forms. */
    public static List<String> usedShapes() {
        TreeSet<String> shapes = new TreeSet<>();
        for (FormCatalogEntry form : ownedForms()) {
            if (!FormIconRules.hasTemplateTexture(form.path())) {
                shapes.add(FormIconRules.shapeFor(form.path()));
            }
        }
        // C1-third (T-H02-27): material-less generic form blocks.
        shapes.add("generic_block");
        return List.copyOf(shapes);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        try {
            for (String shape : usedShapes()) {
                Path texturePath = texturePath(shape);
                if (PXL_OWNED_SHAPES.contains(shape)) {
                    // PXL-owned pixels: never rewrite the committed artifact here.
                    if (!Files.isRegularFile(texturePath)) {
                        throw new IllegalStateException(
                            "PXL-owned shape texture is missing: " + texturePath
                        );
                    }
                    continue;
                }
                byte[] png = FormIconShapeArt.draw(shape);
                Files.createDirectories(texturePath.getParent());
                Files.write(texturePath, png);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write form shape textures", exception);
        }
        for (FormCatalogEntry form : ownedForms()) {
            writes.add(DataProvider.saveStable(
                cache,
                itemModel(form),
                itemModelPath(form.registryPath())
            ));
        }
        for (String generic : FormBlockShapeCatalog.GENERIC_BLOCK_FORMS.stream().sorted()
                .toList()) {
            writes.add(DataProvider.saveStable(
                cache, genericBlockModel(), blockModelPath(generic)
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private static JsonObject genericBlockModel() {
        JsonObject textures = new JsonObject();
        textures.addProperty(
            "all", "gt6modern:item/form_shape/generic_block"
        );
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/cube_all");
        model.add("textures", textures);
        return model;
    }

    @Override
    public String getName() {
        return "Form icon assets: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject itemModel(FormCatalogEntry form) {
        JsonObject textures = new JsonObject();
        String tint;
        if (FormIconRules.hasTemplateTexture(form.path())) {
            textures.addProperty(
                "layer0",
                StarterMaterialTextureCatalog.templateBaseTexture(form.path()).toString()
            );
            textures.addProperty(
                "layer1",
                StarterMaterialTextureCatalog.templateOverlayTexture(form.path()).toString()
            );
            tint = FormIconRules.tintHex(form);
        } else {
            textures.addProperty(
                "layer0",
                "gt6modern:item/form_shape/" + FormIconRules.shapeFor(form.path())
            );
            tint = FormIconRules.tintHex(form);
        }

        JsonObject layerZero = new JsonObject();
        layerZero.addProperty("color", tint);
        JsonObject layers = new JsonObject();
        layers.add("0", layerZero);
        JsonObject neoForgeData = new JsonObject();
        neoForgeData.add("layers", layers);

        JsonObject model = new JsonObject();
        model.addProperty("loader", "neoforge:item_layers");
        model.addProperty("parent", "minecraft:item/generated");
        model.add("textures", textures);
        model.add("neoforge_data", neoForgeData);
        return model;
    }

    private Path texturePath(String shape) {
        return mainResourcesRoot
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("textures")
            .resolve("item")
            .resolve("form_shape")
            .resolve(shape + ".png");
    }

    private Path itemModelPath(String registryPath) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("item")
            .resolve(registryPath + ".json");
    }

    private Path blockModelPath(String registryPath) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("block")
            .resolve(registryPath + ".json");
    }

    /**
     * Deterministic project-original 16x16 shape silhouettes.
     *
     * <p>For PXL-owned shapes (see {@link #PXL_OWNED_SHAPES}) this drawer is the
     * pixel oracle used by tests, not the artifact producer.</p>
     */
    static final class FormIconShapeArt {
        private static final int FILL = 0xFF9E9E9E;
        private static final int EDGE = 0xFF6E6E6E;
        private static final int HIGHLIGHT = 0xFFC9C9C9;

        private FormIconShapeArt() {
        }

        static byte[] draw(String shape) {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            switch (shape) {
                case "wire" -> wire(image, 2);
                case "cable" -> wire(image, 5);
                case "pipe" -> pipe(image);
                case "plate" -> plate(image);
                case "gear" -> gear(image);
                case "ring" -> ring(image);
                case "bolt" -> bolt(image);
                case "rod" -> rod(image);
                case "battery" -> battery(image);
                case "lens" -> lens(image);
                case "capsule" -> capsule(image);
                case "crate" -> crate(image);
                case "bullet" -> bullet(image);
                case "gem" -> gem(image);
                case "paper" -> paper(image);
                case "plank" -> plank(image);
                case "plant" -> plant(image);
                case "chunk" -> chunk(image);
                case "generic_block" -> genericBlock(image);
                case "bottle", "bottle_fill" -> bottle(image, shape.endsWith("_fill"));
                case "bucket", "bucket_fill" -> bucket(image, shape.endsWith("_fill"));
                default -> throw new IllegalArgumentException("Unknown form shape: " + shape);
            }
            if (!shape.endsWith("_fill")) {
                outline(image);
            }
            try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                if (!ImageIO.write(image, "png", bytes)) {
                    throw new IllegalStateException("No PNG writer for form shape " + shape);
                }
                return bytes.toByteArray();
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot encode form shape " + shape, exception);
            }
        }

        private static void fill(BufferedImage image, int x, int y, int w, int h) {
            for (int py = y; py < y + h; py++) {
                for (int px = x; px < x + w; px++) {
                    image.setRGB(px, py, FILL);
                }
            }
        }

        private static void pixel(BufferedImage image, int x, int y, int color) {
            if (x >= 0 && x < 16 && y >= 0 && y < 16) {
                image.setRGB(x, y, color);
            }
        }

        private static void wire(BufferedImage image, int thickness) {
            for (int i = 0; i < 16; i++) {
                int y = 12 - i / 2;
                for (int t = 0; t < thickness; t++) {
                    pixel(image, i, y - t, FILL);
                }
            }
        }

        private static void pipe(BufferedImage image) {
            fill(image, 5, 1, 6, 14);
            fill(image, 3, 1, 10, 3);
            fill(image, 3, 12, 10, 3);
        }

        private static void plate(BufferedImage image) {
            fill(image, 2, 4, 12, 8);
            fill(image, 3, 5, 10, 1);
        }

        private static void gear(BufferedImage image) {
            fill(image, 4, 4, 8, 8);
            fill(image, 7, 1, 2, 3);
            fill(image, 7, 12, 2, 3);
            fill(image, 1, 7, 3, 2);
            fill(image, 12, 7, 3, 2);
        }

        private static void ring(BufferedImage image) {
            fill(image, 3, 3, 10, 10);
            clear(image, 5, 5, 6, 6);
        }

        private static void bolt(BufferedImage image) {
            fill(image, 5, 2, 6, 5);
            fill(image, 7, 7, 2, 7);
        }

        private static void rod(BufferedImage image) {
            for (int i = 0; i < 12; i++) {
                pixel(image, 3 + i, 12 - i, FILL);
                pixel(image, 4 + i, 12 - i, FILL);
            }
        }

        private static void battery(BufferedImage image) {
            fill(image, 5, 3, 6, 11);
            fill(image, 7, 1, 2, 2);
            fill(image, 6, 6, 4, 1);
        }

        private static void lens(BufferedImage image) {
            for (int y = 3; y < 13; y++) {
                for (int x = 3; x < 13; x++) {
                    if (Math.abs(x - 7) + Math.abs(y - 7) <= 5) {
                        image.setRGB(x, y, FILL);
                    }
                }
            }
        }

        private static void capsule(BufferedImage image) {
            fill(image, 4, 4, 8, 8);
            clear(image, 4, 7, 8, 2);
            fill(image, 4, 8, 8, 1);
        }

        private static void crate(BufferedImage image) {
            fill(image, 2, 2, 12, 12);
            for (int i = 2; i < 14; i++) {
                pixel(image, i, i, EDGE);
                pixel(image, 15 - i, i, EDGE);
            }
        }

        private static void bullet(BufferedImage image) {
            fill(image, 6, 2, 4, 8);
            fill(image, 5, 3, 6, 6);
            fill(image, 6, 10, 4, 4);
        }

        private static void chunk(BufferedImage image) {
            for (int y = 4; y < 12; y++) {
                for (int x = 4; x < 12; x++) {
                    if ((x + y) % 7 != 0) {
                        image.setRGB(x, y, FILL);
                    }
                }
            }
        }

        /**
         * C1-third (T-H02-27): plain material-block silhouette for the
         * material-less generic form blocks (D136 untinted route).
         */
        private static void genericBlock(BufferedImage image) {
            fill(image, 3, 3, 10, 10);
            fill(image, 4, 4, 8, 1);
        }

        /**
         * B2-B vessel silhouette. {@code fillOnly} draws just the interior
         * content region, which the item model tints with the fluid color.
         */
        /** Neutral white fill used by tintable content masks. */
        private static final int MASK = 0xFFFFFFFF;

        private static void maskFill(BufferedImage image, int x, int y, int w, int h) {
            for (int py = y; py < y + h; py++) {
                for (int px = x; px < x + w; px++) {
                    image.setRGB(px, py, MASK);
                }
            }
        }

        private static void bottle(BufferedImage image, boolean fillOnly) {
            if (fillOnly) {
                maskFill(image, 5, 7, 6, 6);
                return;
            }
            fill(image, 6, 1, 4, 3);
            fill(image, 4, 4, 8, 10);
            clear(image, 5, 7, 6, 6);
        }

        private static void bucket(BufferedImage image, boolean fillOnly) {
            if (fillOnly) {
                maskFill(image, 4, 5, 8, 8);
                return;
            }
            fill(image, 3, 3, 10, 10);
            clear(image, 4, 5, 8, 8);
            for (int x = 4; x < 12; x++) {
                pixel(image, x, 4, EDGE);
            }
        }

        private static void gem(BufferedImage image) {
            for (int y = 3; y < 13; y++) {
                int half = y < 8 ? (y - 2) : (13 - y);
                for (int x = 8 - half; x <= 7 + half; x++) {
                    image.setRGB(x, y, FILL);
                }
            }
        }

        private static void paper(BufferedImage image) {
            fill(image, 3, 2, 10, 12);
            for (int y = 4; y < 12; y += 2) {
                fill(image, 5, y, 6, 1);
            }
        }

        private static void plank(BufferedImage image) {
            fill(image, 2, 5, 12, 6);
            for (int x = 5; x < 14; x += 4) {
                fill(image, x, 5, 1, 6);
            }
        }

        private static void plant(BufferedImage image) {
            fill(image, 7, 7, 2, 7);
            fill(image, 3, 4, 4, 2);
            fill(image, 9, 3, 4, 2);
            fill(image, 5, 6, 3, 2);
            fill(image, 8, 5, 3, 2);
        }

        private static void clear(BufferedImage image, int x, int y, int w, int h) {
            for (int py = y; py < y + h; py++) {
                for (int px = x; px < x + w; px++) {
                    image.setRGB(px, py, 0);
                }
            }
        }

        private static void outline(BufferedImage image) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if (image.getRGB(x, y) == FILL) {
                        boolean edge = x == 0 || y == 0 || x == 15 || y == 15
                            || image.getRGB(x - 1, y) == 0
                            || image.getRGB(x + 1, y) == 0
                            || image.getRGB(x, y - 1) == 0
                            || image.getRGB(x, y + 1) == 0;
                        if (edge) {
                            image.setRGB(x, y, EDGE);
                        } else if ((x + y) % 5 == 0) {
                            image.setRGB(x, y, HIGHLIGHT);
                        }
                    }
                }
            }
        }
    }
}
