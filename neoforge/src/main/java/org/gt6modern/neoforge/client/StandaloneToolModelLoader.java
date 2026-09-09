// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.ItemLayerModel;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.geometry.StandaloneGeometryBakingContext;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.data.StandaloneToolPresentation;
import org.gt6modern.neoforge.data.StandaloneToolVisuals;
import org.gt6modern.neoforge.data.StaticMaterialTextureSet;

/** Reload-owned layers; render passes consume the current E04 state on every draw. */
public final class StandaloneToolModelLoader implements IGeometryLoader<StandaloneToolModelLoader.Geometry> {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_tool");
    public static final StandaloneToolModelLoader INSTANCE = new StandaloneToolModelLoader();
    private static final ResourceLocation VOID = ResourceLocation.fromNamespaceAndPath("gt6modern", "item/legacy/tool/iconsets/void");

    @Override
    public Geometry read(JsonObject json, JsonDeserializationContext context) {
        String tool = json.get("tool").getAsString();
        StandaloneToolVisuals.require(tool);
        return new Geometry(tool);
    }

    private record LayerKey(String tool, int index, String family) {
    }

    public record Geometry(String tool) implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                Function<Material, TextureAtlasSprite> sprites, ModelState state, ItemOverrides overrides) {
            Map<LayerKey, BakedModel> layers = new LinkedHashMap<>();
            for (String mode : StandaloneToolPresentation.modes(tool)) {
                var definition = StandaloneToolVisuals.require(mode);
                for (int index = 0; index < 2; index++) {
                    var layer = definition.layers().get(index);
                    for (var family : StaticMaterialTextureSet.values()) {
                        Map<String, ResourceLocation> textures = blankLayers(4);
                        textures.put("layer" + (index * 2), layer.texture(family.name(), false));
                        textures.put("layer" + (index * 2 + 1), layer.texture(family.name(), true));
                        textures.put("particle", layer.texture(family.name(), false));
                        layers.put(new LayerKey(mode, index, family.name()),
                            bakeLayers(context, baker, sprites, state, textures, mode + "/" + index + "/" + family.path()));
                    }
                }
            }
            List<BakedModel> durability = new ArrayList<>();
            List<BakedModel> energy = new ArrayList<>();
            for (int stage = 0; stage < 9; stage++) {
                for (int kind = 0; kind < 2; kind++) {
                    String name = (kind == 0 ? "durability_bar_" : "energy_bar_") + stage;
                    Map<String, ResourceLocation> textures = blankLayers(6);
                    var texture = ResourceLocation.fromNamespaceAndPath("gt6modern", "item/legacy/tool/iconsets/" + name);
                    textures.put("layer" + (4 + kind), texture);
                    textures.put("particle", texture);
                    (kind == 0 ? durability : energy).add(bakeLayers(context, baker, sprites, state, textures, name));
                }
            }
            return new ToolModel(tool, Map.copyOf(layers), List.copyOf(durability), List.copyOf(energy));
        }
    }

    private static Map<String, ResourceLocation> blankLayers(int size) {
        Map<String, ResourceLocation> textures = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) textures.put("layer" + i, VOID);
        return textures;
    }

    private static BakedModel bakeLayers(IGeometryBakingContext context, ModelBaker baker,
            Function<Material, TextureAtlasSprite> sprites, ModelState state,
            Map<String, ResourceLocation> textures, String name) {
        var child = StandaloneGeometryBakingContext.builder(context)
            .withTextures(textures, textures.get("particle")).withGui3d(false)
            .withUseBlockLight(false).withUseAmbientOcclusion(false)
            .build(ResourceLocation.fromNamespaceAndPath("gt6modern", "tool/" + name));
        return ItemLayerModel.Loader.INSTANCE.read(new JsonObject(), null).bake(child, baker, sprites, state, ItemOverrides.EMPTY);
    }

    private static final class ToolModel extends BakedModelWrapper<BakedModel> {
        private final String tool;
        private final Map<LayerKey, BakedModel> layers;
        private final List<BakedModel> durability;
        private final List<BakedModel> energy;

        private ToolModel(String tool, Map<LayerKey, BakedModel> layers, List<BakedModel> durability, List<BakedModel> energy) {
            super(layers.get(new LayerKey(tool, 1, "METALLIC")));
            this.tool = tool;
            this.layers = layers;
            this.durability = durability;
            this.energy = energy;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            originalModel.applyTransform(context, pose, leftHand);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            var view = StandaloneToolPresentation.read(stack, tool);
            var definition = StandaloneToolVisuals.require(view.tool());
            List<BakedModel> passes = new ArrayList<>();
            for (int index = 0; index < 2; index++) {
                var layer = definition.layers().get(index);
                if (view.emptyPower() && layer.hideWhenEmpty()) continue;
                String family = layer.channel() == StandaloneToolVisuals.Channel.NONE ? "NONE"
                    : CompleteMaterialAppearance.display(view.material(layer.channel())).textureSet();
                passes.addAll(layers.get(new LayerKey(view.tool(), index, family)).getRenderPasses(stack, fabulous));
            }
            if (view.durabilityBar() >= 0) passes.addAll(durability.get(view.durabilityBar()).getRenderPasses(stack, fabulous));
            if (view.energyBar() >= 0) passes.addAll(energy.get(view.energyBar()).getRenderPasses(stack, fabulous));
            return passes;
        }
    }
}
