// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.block.LegacyColoredMaterialBlock;
import org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock;
import org.gt6modern.neoforge.block.CatalogColoredBlock;

/** Generates the complete 16-color full/slab state and inventory model set. */
public final class LegacyColoredMaterialAssetProvider extends BlockStateProvider {
    private final Map<ResourceLocation, ? extends Supplier<? extends Block>> blocks;

    public LegacyColoredMaterialAssetProvider(
        PackOutput output, ExistingFileHelper existingFileHelper,
        Map<ResourceLocation, ? extends Supplier<? extends Block>> blocks
    ) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
        this.blocks = Map.copyOf(blocks);
        if (this.blocks.size() != 12 || this.blocks.keySet().stream().anyMatch(id ->
            !id.getNamespace().equals(Gt6ModernCore.MOD_ID)
                || !(LegacyColoredMaterialBlock.handles(id.getPath())
                    || LegacyColoredMaterialSlabBlock.handles(id.getPath())))) {
            throw new IllegalArgumentException("Expected exactly the twelve legacy colored material carriers");
        }
    }

    @Override
    public String getName() {
        return "Legacy colored material block states";
    }

    @Override
    protected void registerStatesAndModels() {
        blocks.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            String path = entry.getKey().getPath();
            Block block = entry.getValue().get();
            if (LegacyColoredMaterialSlabBlock.handles(path)) registerSlab(path, block);
            else registerFull(path, block);
        });
    }

    private void registerFull(String path, Block block) {
        BlockModelBuilder[] models = models(path, false);
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
            .modelFile(models[state.getValue(CatalogColoredBlock.COLOR)]).build());
        itemModel(path, models);
    }

    private void registerSlab(String path, Block block) {
        BlockModelBuilder[] models = models(path, true);
        getVariantBuilder(block).forAllStates(state -> {
            Direction facing = state.getValue(BlockStateProperties.FACING);
            int[] rotation = rotation(facing);
            return ConfiguredModel.builder()
                .modelFile(models[state.getValue(CatalogColoredBlock.COLOR)])
                .rotationX(rotation[0]).rotationY(rotation[1]).build();
        });
        itemModel(path, models);
    }

    private BlockModelBuilder[] models(String path, boolean slab) {
        BlockModelBuilder[] result = new BlockModelBuilder[16];
        String family = path.endsWith("_slab") ? path.substring(0, path.length() - 5) : path;
        boolean glass = family.startsWith("glass");
        String textureName = switch (family) {
            case "glass", "glass_glow" -> "glass_clear";
            case "asphalt" -> "asphalt";
            case "cfoam" -> "cfoam_hardened";
            case "concrete" -> "concrete";
            case "concrete_reinforced" -> "concrete_reinforced";
            default -> throw new IllegalArgumentException("Unsupported legacy colored material family: " + family);
        };
        ResourceLocation texture = modLoc("block/legacy/standalone/iconsets/" + textureName);
        for (int variant = 0; variant < 16; variant++) {
            String name = path + "_variant_" + variant;
            result[variant] = models().withExistingParent(name, mcLoc("block/block")).texture("all", texture);
            result[variant].element().from(0, 0, 0).to(16, slab ? 8 : 16, 16)
                .allFaces((direction, face) -> {
                    face.texture("#all").tintindex(0);
                    if (!slab || direction != Direction.UP) face.cullface(direction);
                }).end();
            if (glass) result[variant].renderType("minecraft:translucent");
        }
        return result;
    }

    private void itemModel(String path, BlockModelBuilder[] models) {
        itemModels().getBuilder(path).parent(models[0]);
    }

    private static int[] rotation(Direction facing) {
        return switch (facing) {
            case DOWN -> new int[] {0, 0};
            case UP -> new int[] {180, 0};
            case NORTH -> new int[] {90, 0};
            case SOUTH -> new int[] {270, 0};
            case WEST -> new int[] {90, 270};
            case EAST -> new int[] {90, 90};
        };
    }
}

