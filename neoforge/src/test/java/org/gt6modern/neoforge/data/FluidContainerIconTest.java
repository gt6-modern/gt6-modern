// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FixedFluidContainerDefinition;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 B2-B (T-H02-11) locks: every fixed fluid container and catalog fluid
 * bucket has a generated "shape x tint" model whose tint equals the reviewed
 * core fluid color, with the MultiItemBottles numbering preserved and no
 * vanilla placeholder or legacy mcmeta animation anywhere.
 */
class FluidContainerIconTest {
    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root");
    }

    private static final Path GENERATED_ITEM_MODELS =
        repositoryRoot().resolve("neoforge/src/generated/resources/assets/gt6modern/models/item");
    private static final Path GENERATED_SHAPE_TEXTURES = repositoryRoot()
        .resolve("neoforge/src/main/resources/assets/gt6modern/textures/item/form_shape");
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();

    private static String tintHex(org.gt6modern.core.material.RgbaColor color) {
        return String.format(
            java.util.Locale.ROOT, "%08X",
            color.alpha() << 24 | color.red() << 16 | color.green() << 8 | color.blue()
        );
    }

    @Test
    void containerCountMatchesCatalogAndModelsAreComplete() throws Exception {
        var containers = FLUIDS.fixedContainers();
        assertEquals(152, containers.size(), "fixed container count drifted");
        for (FixedFluidContainerDefinition container : containers) {
            Path model = GENERATED_ITEM_MODELS.resolve(container.fullItemId().path() + ".json");
            assertTrue(Files.exists(model),
                "missing container model " + container.fullItemId());
            String json = Files.readString(model);
            assertTrue(json.contains("item/form_shape/bottle\""),
                "vessel shape lost for " + container.fullItemId());
            assertTrue(json.contains("item/form_shape/bottle_fill"),
                "content tint layer lost for " + container.fullItemId());
            assertFalse(json.contains("minecraft:item/glass_bottle"),
                "vanilla placeholder survived for " + container.fullItemId());
            assertFalse(json.contains(".mcmeta"), "animation metadata leaked");
        }
    }

    @Test
    void multiItemBottlesNumberingMatchesLegacyIdentity() {
        for (FixedFluidContainerDefinition container : FLUIDS.fixedContainers()) {
            String path = container.fullItemId().path();
            if (!path.startsWith("standalone_multi_item_bottles_")) {
                continue;
            }
            String suffix = path.substring("standalone_multi_item_bottles_".length());
            assertEquals("MultiItemBottles:" + suffix, container.legacyIdentity(),
                "numbering drifted for " + path);
        }
    }

    @Test
    void containerTintMatchesCatalogFluidColor() throws Exception {
        for (FixedFluidContainerDefinition container : FLUIDS.fixedContainers()) {
            String json = Files.readString(
                GENERATED_ITEM_MODELS.resolve(container.fullItemId().path() + ".json")
            );
            String hex = tintHex(FLUIDS.registry()
                .require(container.contents().fluidId())
                .color());
            assertTrue(json.contains("\"color\": \"" + hex + "\""),
                "tint mismatch for " + container.fullItemId() + ": expected " + hex);
        }
    }

    @Test
    void bucketModelsAreLayeredAndTinted() throws Exception {
        assertFalse(FLUIDS.entries().isEmpty(), "fluid catalog empty");
        for (var entry : FLUIDS.entries()) {
            String fluidPath = entry.definition().id().value().path();
            Path model = GENERATED_ITEM_MODELS.resolve(fluidPath + "_bucket.json");
            assertTrue(Files.exists(model), "missing bucket model " + fluidPath);
            String json = Files.readString(model);
            assertTrue(json.contains("item/form_shape/bucket\""),
                "bucket shape lost for " + fluidPath);
            assertTrue(json.contains("item/form_shape/bucket_fill"),
                "bucket tint layer lost for " + fluidPath);
            assertFalse(json.contains("minecraft:item/bucket"),
                "vanilla placeholder survived for " + fluidPath);
            String hex = tintHex(entry.definition().color());
            assertTrue(json.contains("\"color\": \"" + hex + "\""),
                "bucket tint mismatch for " + fluidPath);
        }
    }

    @Test
    void vesselTexturesExistAndAreByteDeterministic() throws Exception {
        for (String shape : new String[] {
            "bottle", "bottle_fill", "bucket", "bucket_fill"
        }) {
            Path png = GENERATED_SHAPE_TEXTURES.resolve(shape + ".png");
            assertTrue(Files.exists(png), "missing vessel texture " + shape);
            assertTrue(java.util.Arrays.equals(
                Files.readAllBytes(png),
                FormIconAssetsProvider.FormIconShapeArt.draw(shape)
            ), "byte drift for vessel texture " + shape);
        }
    }
}
