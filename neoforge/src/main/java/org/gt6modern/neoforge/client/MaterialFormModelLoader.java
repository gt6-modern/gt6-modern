// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.ElementsModel;
import net.neoforged.neoforge.client.model.ItemLayerModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.geometry.StandaloneGeometryBakingContext;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.block.CatalogMaterialFormBlockEntity;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.data.MaterialFormVisuals;
import org.gt6modern.neoforge.data.StaticMaterialTextureSet;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Reload-owned family models selected by the actual item/placed material identity. */
public final class MaterialFormModelLoader implements IGeometryLoader<MaterialFormModelLoader.Geometry> {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("gt6modern", "material_form");
    public static final MaterialFormModelLoader INSTANCE = new MaterialFormModelLoader();
    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();
    private static final ModelProperty<String> MATERIAL = new ModelProperty<>();

    private MaterialFormModelLoader() {
    }

    @Override
    public Geometry read(JsonObject json, JsonDeserializationContext context) {
        String path = json.get("form").getAsString();
        FormCatalogEntry form = CATALOG.form(path).filter(FormCatalogEntry::active)
            .orElseThrow(() -> new IllegalArgumentException("Unknown material model form: " + path));
        boolean block = MaterialFormVisuals.volume(form, json.has("block") && json.get("block").getAsBoolean());
        ElementsModel geometry = block
            ? ElementsModel.Loader.INSTANCE.read(cube(form), context) : null;
        return new Geometry(form, block, geometry);
    }

    public record Geometry(FormCatalogEntry form, boolean block, @Nullable ElementsModel cube)
            implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                Function<Material, TextureAtlasSprite> sprites, ModelState state, ItemOverrides overrides) {
            Map<String, BakedModel> families = new LinkedHashMap<>();
            for (StaticMaterialTextureSet family : StaticMaterialTextureSet.values()) {
                Map<String, ResourceLocation> textures = MaterialFormVisuals.textures(form, family.name(), block);
                var familyContext = StandaloneGeometryBakingContext.builder(context)
                    .withTextures(textures, textures.get("particle"))
                    .withGui3d(block).withUseBlockLight(block).withUseAmbientOcclusion(block)
                    .withRenderTypeHint(ResourceLocation.withDefaultNamespace("translucent"))
                    .build(ResourceLocation.fromNamespaceAndPath("gt6modern", "material/" + form.path() + "/" + family.path()));
                BakedModel baked = block
                    ? cube.bake(familyContext, baker, sprites, state, ItemOverrides.EMPTY)
                    : ItemLayerModel.Loader.INSTANCE.read(new JsonObject(), null)
                        .bake(familyContext, baker, sprites, state, ItemOverrides.EMPTY);
                families.put(family.name(), baked);
            }
            return new MaterialModel(form.path(), Map.copyOf(families));
        }
    }

    /** The cache contains 41 family shapes, never one baked model per material. */
    public static final class MaterialModel extends BakedModelWrapper<BakedModel> {
        private final String form;
        private final FormCatalogEntry definition;
        private final Map<String, BakedModel> families;
        private final Map<BakedModel, BakedModel> glowingModels = new ConcurrentHashMap<>();
        private final ItemOverrides overrides;
        private record AlphaKey(BakedQuad quad, int alpha) { }
        private final Map<AlphaKey, BakedQuad> alphaQuads = new ConcurrentHashMap<>();

        MaterialModel(String form, Map<String, BakedModel> families) {
            super(families.get("NONE"));
            this.form = form;
            this.definition = CATALOG.form(form).orElseThrow();
            this.families = families;
            this.overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel original, ItemStack stack, @Nullable ClientLevel level,
                        @Nullable LivingEntity entity, int seed) {
                    return select(stack.get(Gt6DataComponents.MATERIAL_ID.get()));
                }
            };
        }

        private BakedModel select(@Nullable String encoded) {
            if (encoded == null) return originalModel;
            MaterialId id;
            try {
                id = MaterialId.parse(encoded);
            } catch (IllegalArgumentException invalid) {
                return originalModel;
            }
            if (!CATALOG.supports(id, form)) return originalModel;
            String family = CompleteMaterialAppearance.require(id).textureSet();
            BakedModel selected = families.get(family);
            if (selected == null) throw new IllegalArgumentException("Unbaked material family: " + family);
            if (allowsMaterialGlow(definition) && RuleMaterialProfiles.require(id).hasProperty("GLOWING"))
                return glowingModels.computeIfAbsent(selected,
                    model -> new GlowingModel(model, MaterialFormVisuals.host(definition)));
            return selected;
        }

        @Override
        public ItemOverrides getOverrides() { return overrides; }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            if (level.getBlockEntity(pos) instanceof CatalogMaterialFormBlockEntity entity
                    && entity.materialId() != null) {
                return data.derive().with(MATERIAL, entity.materialId()).build();
            }
            return data;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType renderType) {
            String encoded = data.get(MATERIAL);
            List<BakedQuad> quads = select(encoded).getQuads(state, side, random, data, renderType);
            if (definition.legacyId().startsWith("crateGt")) {
                // Loader_PrefixBlocks UseOverlayIcon defaults false in-world;
                // item overrides still return the full housing/content model.
                ResourceLocation housing = MaterialFormVisuals.host(definition);
                quads = quads.stream().filter(quad -> quad.getSprite().contents().name().equals(housing)).toList();
            }
            if (encoded == null) return quads;
            MaterialId id;
            try {
                id = MaterialId.parse(encoded);
            } catch (IllegalArgumentException invalid) {
                return quads;
            }
            if (!CATALOG.supports(id, form)) return quads;
            int alpha = CompleteMaterialAppearance.require(id).argb() >>> 24;
            if (alpha == 255) return quads;
            return quads.stream().map(quad -> alphaQuads.computeIfAbsent(new AlphaKey(quad, alpha),
                key -> MaterialQuadAlpha.apply(key.quad(), key.alpha()))).toList();
        }

        @Override
        public TextureAtlasSprite getParticleIcon(ModelData data) {
            return select(data.get(MATERIAL)).getParticleIcon(data);
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return select(data.get(MATERIAL)).getRenderTypes(state, random, data);
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            originalModel.applyTransform(context, pose, leftHand);
            return this;
        }
    }

    private static boolean allowsMaterialGlow(FormCatalogEntry form) {
        String legacy = form.legacyId();
        // Loader_PrefixBlocks: storage and casing aCanGlow=true, crates=false.
        // PrefixBlock's ore constructors also explicitly enable aCanGlow.
        return switch (legacy) {
            case "blockRaw", "blockGem", "blockDust", "blockIngot", "blockPlate", "blockPlateGem", "blockSolid",
                 "casingMachine", "casingMachineDouble", "casingMachineQuadruple", "casingMachineDense" -> true;
            default -> !legacy.startsWith("crateGt") && MaterialFormVisuals.host(form) != null;
        };
    }

    private static final class GlowingModel extends BakedModelWrapper<BakedModel> {
        private final ResourceLocation host;
        private final Map<BakedQuad, BakedQuad> litQuads = new ConcurrentHashMap<>();
        GlowingModel(BakedModel original, @Nullable ResourceLocation host) {
            super(original);
            this.host = host;
        }
        private List<BakedQuad> illuminate(List<BakedQuad> quads) {
            return quads.stream().map(quad -> {
                if (host != null && quad.getSprite().contents().name().equals(host)) return quad;
                return litQuads.computeIfAbsent(quad, source -> {
                    var lit = net.neoforged.neoforge.client.model.QuadTransformers.settingMaxEmissivity().process(source);
                    // BlockTextureDefault aGlow enables constant brightness and disables AO.
                    return new BakedQuad(lit.getVertices(), lit.getTintIndex(), lit.getDirection(), lit.getSprite(), false, false);
                });
            }).toList();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return illuminate(originalModel.getQuads(state, side, random));
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            return illuminate(originalModel.getQuads(state, side, random, data, type));
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left);
            return this;
        }
    }

    private static JsonObject cube(FormCatalogEntry form) {
        JsonObject model = new JsonObject();
        JsonArray elements = new JsonArray();
        String legacy = form.legacyId();
        if (legacy.equals("fence")) {
            elements.add(boundedElement("base", 0, 6, 0, 6, 10, 16, 10));
            elements.add(boundedElement("base", 0, 0, 6, 7, 16, 9, 9));
            elements.add(boundedElement("base", 0, 0, 12, 7, 16, 15, 9));
            model.add("elements", elements);
            return model;
        }
        if (legacy.equals("treeSapling")) {
            for (int angle : new int[]{-45, 45}) {
                JsonObject plane = boundedElement("base", 0, 0, 0, 8, 16, 16, 8);
                JsonObject faces = plane.getAsJsonObject("faces");
                for (String hidden : List.of("up", "down", "east", "west")) faces.remove(hidden);
                JsonObject rotation = new JsonObject();
                JsonArray origin = new JsonArray();
                origin.add(8); origin.add(8); origin.add(8);
                rotation.add("origin", origin);
                rotation.addProperty("axis", "y");
                rotation.addProperty("angle", angle);
                rotation.addProperty("rescale", true);
                plane.add("rotation", rotation);
                elements.add(plane);
            }
            model.add("elements", elements);
            return model;
        }
        if (legacy.equals("log") || legacy.equals("beam")) {
            JsonObject pillar = element("base", 0);
            pillar.getAsJsonObject("faces").getAsJsonObject("up").addProperty("texture", "end");
            pillar.getAsJsonObject("faces").getAsJsonObject("down").addProperty("texture", "end");
            elements.add(pillar);
            model.add("elements", elements);
            return model;
        }
        if (legacy.equals("slab") || legacy.equals("stair") || legacy.equals("paneGlass")) {
            if (legacy.equals("paneGlass")) elements.add(boundedElement("base", 0, 7, 0, 0, 9, 16, 16));
            else {
                elements.add(boundedElement("base", 0, 0, 0, 0, 16, 8, 16));
                if (legacy.equals("stair")) elements.add(boundedElement("base", 0, 0, 8, 8, 16, 16, 16));
            }
            model.add("elements", elements);
            return model;
        }
        if (legacy.startsWith("wireGt") || legacy.startsWith("cableGt") || legacy.startsWith("pipe")) {
            boolean pipe = legacy.startsWith("pipe"), cable = legacy.startsWith("cableGt");
            int diameter = connectorDiameter(legacy);
            int coreDiameter = cable ? connectorDiameter(legacy.replace("cableGt", "wireGt")) : diameter;
            float minimum = (16 - coreDiameter) / 2.0F;
            float maximum = (16 + coreDiameter) / 2.0F;
            elements.add(connectorElement("base", pipe ? "side" : "base", 0, minimum, maximum, -1));
            elements.add(connectorElement("overlay", pipe ? "side_overlay" : "overlay", -1, minimum, maximum, -1));
            if (cable) elements.add(connectorElement("insulation_end", "insulation", -1,
                (16 - diameter) / 2.0F, (16 + diameter) / 2.0F, 0xff404040));
            if (legacy.startsWith("pipeRestrictive")) elements.add(connectorElement("restrictor", "restrictor", -1,
                minimum, maximum, -1));
            model.add("elements", elements);
            return model;
        }
        if (MaterialFormVisuals.host(form) != null) elements.add(element("host", -1));
        elements.add(element("base", 0));
        if (!MaterialFormVisuals.shape(form).startsWith("minecraft:")) elements.add(element("overlay", -1));
        model.add("elements", elements);
        return model;
    }

    private static int connectorDiameter(String legacy) {
        if (legacy.startsWith("wireGt")) {
            int count = Integer.parseInt(legacy.substring(6));
            return new int[]{2, 3, 4, 6, 7, 7, 8, 8, 9, 10, 11, 12, 13, 14, 15, 16}[count - 1];
        }
        if (legacy.startsWith("cableGt")) return switch (legacy) {
            case "cableGt01" -> 4; case "cableGt02" -> 6; case "cableGt04" -> 8;
            case "cableGt08" -> 12; default -> 16;
        };
        if (legacy.endsWith("Tiny")) return 4;
        if (legacy.endsWith("Small")) return 6;
        if (legacy.endsWith("Medium") || legacy.equals("pipe")) return 8;
        if (legacy.endsWith("Large")) return 12;
        return 16;
    }

    private static JsonObject connectorElement(String end, String side, int tint, float minimum, float maximum, int color) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray(), to = new JsonArray();
        from.add(minimum); from.add(minimum); from.add(0);
        to.add(maximum); to.add(maximum); to.add(16);
        element.add("from", from); element.add("to", to);
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", direction.getAxis() == Direction.Axis.Z ? end : side);
            if (tint >= 0) face.addProperty("tintindex", tint);
            faces.add(direction.getName(), face);
        }
        element.add("faces", faces);
        if (color != -1) {
            JsonObject data = new JsonObject();
            data.addProperty("color", Integer.toHexString(color));
            element.add("neoforge_data", data);
        }
        return element;
    }

    private static JsonObject element(String texture, int tint) {
        JsonObject element = boundedElement(texture, tint, 0, 0, 0, 16, 16, 16);
        JsonObject faces = element.getAsJsonObject("faces");
        for (Direction direction : Direction.values()) faces.getAsJsonObject(direction.getName())
            .addProperty("cullface", direction.getName());
        return element;
    }

    private static JsonObject boundedElement(String texture, int tint, float x1, float y1, float z1,
            float x2, float y2, float z2) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray(), to = new JsonArray();
        from.add(x1); from.add(y1); from.add(z1);
        to.add(x2); to.add(y2); to.add(z2);
        element.add("from", from);
        element.add("to", to);
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", texture);
            if (tint >= 0) face.addProperty("tintindex", tint);
            faces.add(direction.getName(), face);
        }
        element.add("faces", faces);
        return element;
    }

}
