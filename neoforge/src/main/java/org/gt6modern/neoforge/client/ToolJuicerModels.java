// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.machine.ToolJuicerBlockEntity;

/** Binds the Juicer shell and its placed-state liquid surface. */
public final class ToolJuicerModels {
    private ToolJuicerModels() { }

    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        install(models, sprites, id -> {
            var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(id.toString()));
            if (fluid == Fluids.EMPTY) return null;
            var stack = new FluidStack(fluid, 1);
            var extensions = IClientFluidTypeExtensions.of(fluid);
            var still = extensions.getStillTexture(stack);
            return still == null ? null :
                new ToolJuicerMesh.FluidSurface(sprite(sprites, still), extensions.getTintColor(stack));
        });
    }

    static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites, Function<FluidId, ToolJuicerMesh.FluidSurface> fluids) {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        models.computeIfPresent(new ModelResourceLocation(id, ""),
            (key, original) -> new JuicerModel(original, sprites, fluids, false));
        models.computeIfPresent(ModelResourceLocation.inventory(id),
            (key, original) -> new JuicerModel(original, sprites, fluids, true));
    }

    private static TextureAtlasSprite sprite(Function<Material, TextureAtlasSprite> sprites, ResourceLocation id) {
        return sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, id));
    }

    private static final class JuicerModel extends BakedModelWrapper<BakedModel> {
        private final Function<String, TextureAtlasSprite> textures;
        private final Function<FluidId, ToolJuicerMesh.FluidSurface> fluids;
        private final boolean inventory;
        private final List<BakedQuad> shell;
        private FluidId lastFluid;
        private List<BakedQuad> lastMesh;

        JuicerModel(BakedModel original, Function<Material, TextureAtlasSprite> sprites,
                Function<FluidId, ToolJuicerMesh.FluidSurface> fluids, boolean inventory) {
            super(original);
            this.textures = path -> sprite(sprites, ResourceLocation.parse(path));
            this.fluids = fluids;
            this.inventory = inventory;
            shell = ToolJuicerMesh.bake(Optional.empty(), 0xffdc8246, textures, fluids);
        }

        private Optional<FluidId> display(ModelData data) {
            var displayed = data.get(ToolJuicerBlockEntity.DISPLAY_FLUID);
            return inventory || displayed == null ? Optional.empty() : displayed;
        }

        private synchronized List<BakedQuad> mesh(FluidId id) {
            if (!id.equals(lastFluid)) {
                var surface = fluids.apply(id);
                lastMesh = surface == null ? shell :
                    ToolJuicerMesh.bake(Optional.of(id), 0xffdc8246, textures, ignored -> surface);
                lastFluid = id;
            }
            return lastMesh;
        }

        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return side == null ? shell : List.of();
        }

        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                ModelData data, RenderType type) {
            if (side != null) return List.of();
            if (inventory || type == RenderType.cutoutMipped()) return shell;
            if (type != null && type != RenderType.translucent()) return List.of();

            var fluid = display(data);
            if (fluid.isEmpty()) return type == null ? shell : List.of();
            var filled = mesh(fluid.get());
            if (type == null) return filled;
            return filled.size() == shell.size() ? List.of() : List.of(filled.getLast());
        }

        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return display(data).isEmpty() ? ChunkRenderTypeSet.of(RenderType.cutoutMipped()) :
                ChunkRenderTypeSet.of(RenderType.cutoutMipped(), RenderType.translucent());
        }

        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left);
            return this;
        }

        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return List.of(this);
        }

        @Override public TextureAtlasSprite getParticleIcon() { return shell.getFirst().getSprite(); }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return getParticleIcon(); }
    }
}
