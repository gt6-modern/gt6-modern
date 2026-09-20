// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FixedFluidContainerDefinition;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.material.RgbaColor;

/**
 * P12-H02 B2-B (T-H02-11): "shape template x content tint" item models for the
 * fixed fluid containers and the catalog fluid buckets.
 *
 * <p>Zero-import policy: the vessel and fill textures are project-original,
 * generated deterministically by {@link FormIconAssetsProvider.FormIconShapeArt};
 * no legacy PNG or mcmeta animation is copied. The content tint comes from the
 * reviewed core fluid catalog colors, the same source the shared world sprite
 * uses (issue #38 line).</p>
 */
public final class FluidContainerIconProvider implements DataProvider {
    private final PackOutput output;
    private final Path mainResourcesRoot;

    public FluidContainerIconProvider(PackOutput output) {
        this.output = output;
        Path generatedRoot = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
        this.mainResourcesRoot = Path.of(
            generatedRoot.toString().replace(
                "src" + java.io.File.separator + "generated",
                "src" + java.io.File.separator + "main"
            )
        );
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        CompleteFluidCatalog catalog = CompleteFluidCatalog.loadDefault();
        List<CompletableFuture<?>> writes = new ArrayList<>();
        try {
            for (String shape : List.of("bottle", "bottle_fill", "bucket", "bucket_fill")) {
                byte[] png = FormIconAssetsProvider.FormIconShapeArt.draw(shape);
                Path texturePath = texturePath(shape);
                Files.createDirectories(texturePath.getParent());
                Files.write(texturePath, png);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write fluid container textures", exception);
        }

        Map<String, RgbaColor> tints = new HashMap<>();
        for (FluidCatalogEntry entry : catalog.entries()) {
            tints.put(entry.definition().id().value().path(), entry.definition().color());
        }

        for (FixedFluidContainerDefinition container : catalog.fixedContainers()) {
            String fluidPath = container.contents().fluidId().value().path();            writes.add(DataProvider.saveStable(
                cache,
                vesselModel(
                    "bottle",
                    tintHex(tints.get(fluidPath))
                ),
                itemModelPath(container.fullItemId().path())
            ));
        }
        for (FluidCatalogEntry entry : catalog.entries()) {
            String fluidPath = entry.definition().id().value().path();
            writes.add(DataProvider.saveStable(
                cache,
                vesselModel(
                    "bucket",
                    tintHex(tints.get(fluidPath))
                ),
                itemModelPath(fluidPath + "_bucket")
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Fluid container icons: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject vesselModel(String shape, String tintHex) {
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", "gt6modern:item/form_shape/" + shape);
        textures.addProperty("layer1", "gt6modern:item/form_shape/" + shape + "_fill");

        JsonObject layerOne = new JsonObject();
        layerOne.addProperty("color", tintHex);
        JsonObject layers = new JsonObject();
        layers.add("1", layerOne);
        JsonObject neoForgeData = new JsonObject();
        neoForgeData.add("layers", layers);

        JsonObject model = new JsonObject();
        model.addProperty("loader", "neoforge:item_layers");
        model.addProperty("parent", "minecraft:item/generated");
        model.add("textures", textures);
        model.add("neoforge_data", neoForgeData);
        return model;
    }

    private static String tintHex(RgbaColor color) {
        int argb = color.alpha() << 24 | color.red() << 16 | color.green() << 8 | color.blue();
        return String.format(java.util.Locale.ROOT, "%08X", argb);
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
}
