// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;

/** Generates static layered item and host-aware ore models for starter materials. */
public final class StaticMaterialModelProvider implements DataProvider {
    private final PackOutput output;

    public StaticMaterialModelProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (MaterialFormRegistration registration
                : StarterRegistrationPlan.materialFormItems()) {
            if (Gt6Blocks.oreBlocks().containsKey(registration.itemId())) {
                continue;
            }
            writes.add(DataProvider.saveStable(
                cache,
                itemModel(registration),
                itemModelPath(registration.itemId())
            ));
        }
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            writes.add(DataProvider.saveStable(
                cache,
                oreModel(family.material(), false),
                blockModelPath(family.stoneId())
            ));
            writes.add(DataProvider.saveStable(
                cache,
                oreModel(family.material(), true),
                blockModelPath(family.deepslateId())
            ));
            // T127G task 6 (D092): host-aware small-ore blocks reuse the same
            // layered host+ore cube model as the placeholder family.
            if (family.hasSmallOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    oreModel(family.material(), false),
                    blockModelPath(family.smallStoneId())
                ));
                writes.add(DataProvider.saveStable(
                    cache,
                    oreModel(family.material(), true),
                    blockModelPath(family.smallDeepslateId())
                ));
            }
            if (family.hasSedimentOre()) {
                writes.add(DataProvider.saveStable(cache, gravelOreModel(family.material()),
                    blockModelPath(family.gravelOreId())));
                writes.add(DataProvider.saveStable(cache, sandOreModel(family.material()),
                    blockModelPath(family.sandOreId())));
            }
            if (family.hasGravelSmallOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    gravelOreModel(family.material()),
                    blockModelPath(family.gravelSmallId())
                ));
            }
            if (family.hasSandSmallOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    sandOreModel(family.material()),
                    blockModelPath(family.sandSmallId())
                ));
            }
            // T127G-W-I1 (D099): netherrack has its own exact small-ore
            // carrier and host texture; normal stone/deepslate output above
            // remains unchanged.
            if (family.hasNetherrackSmallOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    netherrackOreModel(family.material()),
                    blockModelPath(family.netherrackSmallId())
                ));
            }
            // T127G-W-I2 (D100): normal netherrack-hosted carriers for the
            // Nether bedrock-ore catalog primaries.
            if (family.hasNetherrackOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    netherrackOreModel(family.material()),
                    blockModelPath(family.netherrackOreId())
                ));
            }
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // legacy endstone carrier lanes (BlocksGT.oreEndstone /
            // oreSmallEndstone) carry the vanilla end-stone host cube.
            if (family.hasEndStoneSmallOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    endStoneOreModel(family.material()),
                    blockModelPath(family.endStoneSmallId())
                ));
            }
            if (family.hasEndStoneOre()) {
                writes.add(DataProvider.saveStable(
                    cache,
                    endStoneOreModel(family.material()),
                    blockModelPath(family.endStoneOreId())
                ));
            }
        }
        // T127G task 7 (D093): stone-layer blocks are host cubes tinted with
        // the rock material color (stone host above, deepslate host below).
        var registry = org.gt6modern.core.material.StarterMaterials.createRegistry();
        Set<String> generatedStoneLayerHosts = new HashSet<>();
        for (var definition
                : org.gt6modern.core.worldgen.OverworldStoneLayers.layers()) {
            if (!definition.stoneBlock().namespace().equals("gt6modern")) {
                continue;
            }
            String hostPath = definition.stoneBlock().path();
            if (!generatedStoneLayerHosts.add(
                    definition.stoneBlock().namespace() + ":" + hostPath)) {
                continue;
            }
            // D118 semantic sulfur/lignite layers reuse the Granite physical
            // block and therefore its presentation; never overwrite that
            // shared model with a semantic-material tint.
            var material = registry.require(
                org.gt6modern.core.material.MaterialId.gt6Modern(hostPath)
            );
            writes.add(DataProvider.saveStable(
                cache,
                stoneModel(material, false),
                blockModelPath(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    definition.stoneBlock().namespace(), definition.stoneBlock().path()
                ))
            ));
            writes.add(DataProvider.saveStable(
                cache,
                stoneModel(material, true),
                blockModelPath(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    definition.deepslateBlock().namespace(),
                    definition.deepslateBlock().path()
                ))
            ));
            for (String prefix : java.util.List.of("cobble_", "mossy_")) {
                writes.add(DataProvider.saveStable(cache,
                    stoneModel(material, prefix.equals("cobble_")
                        ? "minecraft:block/cobblestone" : "minecraft:block/mossy_cobblestone"),
                    blockModelPath(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "gt6modern", prefix + hostPath))));
            }
        }
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            String hostTexture = entry.deepslate() ? "minecraft:block/deepslate" : "minecraft:block/stone";
            String hostPath = entry.host().path().replaceFirst("^deepslate_", "");
            String hostColor = entry.host().namespace().equals("minecraft") ? null
                : StarterMaterialTextureCatalog.profile(registry.require(
                    org.gt6modern.core.material.MaterialId.gt6Modern(hostPath)))
                    .renderColorHex();
            writes.add(DataProvider.saveStable(cache,
                oreModel(registry.require(entry.material()), hostTexture, hostColor),
                blockModelPath(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    entry.id().namespace(), entry.id().path()))));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Static material models: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject itemModel(MaterialFormRegistration registration) {
        var profile = StarterMaterialTextureCatalog.profile(
            registration.variant().material()
        );
        JsonObject textures = new JsonObject();
        textures.addProperty(
            "layer0",
            StarterMaterialTextureCatalog.itemTexture(
                registration.variant().material(),
                registration.variant().form()
            ).toString()
        );
        textures.addProperty(
            "layer1",
            StarterMaterialTextureCatalog.itemOverlayTexture(
                registration.variant().material(),
                registration.variant().form()
            ).toString()
        );

        JsonObject layerZero = new JsonObject();
        layerZero.addProperty("color", profile.renderColorHex());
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

    private static JsonObject stoneModel(
        org.gt6modern.core.material.Material material,
        boolean deepslate
    ) {
        return stoneModel(material, deepslate ? "minecraft:block/deepslate" : "minecraft:block/stone");
    }

    private static JsonObject stoneModel(org.gt6modern.core.material.Material material, String host) {
        var profile = StarterMaterialTextureCatalog.profile(material);

        JsonObject textures = new JsonObject();
        textures.addProperty("particle", host);
        textures.addProperty("host", host);

        JsonArray elements = new JsonArray();
        elements.add(cubeElement("#host", profile.renderColorHex()));

        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    private static JsonObject oreModel(
        org.gt6modern.core.material.Material material,
        boolean deepslate
    ) {
        String host = deepslate ? "minecraft:block/deepslate" : "minecraft:block/stone";
        return oreModel(material, host);
    }

    private static JsonObject netherrackOreModel(
        org.gt6modern.core.material.Material material
    ) {
        return oreModel(material, "minecraft:block/netherrack");
    }

    private static JsonObject gravelOreModel(
        org.gt6modern.core.material.Material material
    ) {
        return oreModel(material, "minecraft:block/gravel");
    }

    private static JsonObject sandOreModel(
        org.gt6modern.core.material.Material material
    ) {
        return oreModel(material, "minecraft:block/sand");
    }

    /** T127G-W-END (D122): explicit end-stone host lane. */
    private static JsonObject endStoneOreModel(
        org.gt6modern.core.material.Material material
    ) {
        return oreModel(material, "minecraft:block/end_stone");
    }

    private static JsonObject oreModel(
        org.gt6modern.core.material.Material material,
        String host
    ) {
        return oreModel(material, host, null);
    }

    private static JsonObject oreModel(org.gt6modern.core.material.Material material,
        String host, String hostColor) {
        var profile = StarterMaterialTextureCatalog.profile(material);

        JsonObject textures = new JsonObject();
        textures.addProperty("particle", host);
        textures.addProperty("host", host);
        textures.addProperty(
            "ore",
            StarterMaterialTextureCatalog.oreTexture(material).toString()
        );

        JsonArray elements = new JsonArray();
        elements.add(cubeElement("#host", hostColor));
        elements.add(cubeElement("#ore", profile.renderColorHex()));

        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    private static JsonObject cubeElement(String texture, String color) {
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", texture);
            face.addProperty("cullface", direction.getName());
            if (color != null) {
                JsonObject neoForgeData = new JsonObject();
                neoForgeData.addProperty("color", color);
                face.add("neoforge_data", neoForgeData);
            }
            faces.add(direction.getName(), face);
        }

        JsonObject element = new JsonObject();
        element.add("from", coordinates(0, 0, 0));
        element.add("to", coordinates(16, 16, 16));
        element.add("faces", faces);
        return element;
    }

    private static JsonArray coordinates(int x, int y, int z) {
        JsonArray coordinates = new JsonArray();
        coordinates.add(x);
        coordinates.add(y);
        coordinates.add(z);
        return coordinates;
    }

    private Path blockModelPath(ResourceLocation id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(id.getNamespace())
            .resolve("models")
            .resolve("block")
            .resolve(id.getPath() + ".json");
    }

    private Path itemModelPath(ResourceLocation id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(id.getNamespace())
            .resolve("models")
            .resolve("item")
            .resolve(id.getPath() + ".json");
    }
}
