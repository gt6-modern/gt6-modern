// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.gt6modern.neoforge.machine.CrusherBlock;
import org.gt6modern.neoforge.machine.SteamEngineVisualState;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlock;

/** Generates starter ore blockstates plus block and matching inventory models. */
public final class StarterBlockStateProvider extends BlockStateProvider {
    public StarterBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        // Generated-only spring source: D106's temporary full-cube visual
        // deliberately has no item model because the block has no BlockItem.
        simpleBlock(Gt6Blocks.FLUID_SPRING.get(),
            models().cubeAll("fluid_spring", mcLoc("block/bedrock")));
        // D091 floor carriers are generated-only, so they deliberately have
        // blockstates/models but no inventory model.
        Gt6Blocks.bedrockOreFloorBlocks().forEach((id, block) -> simpleBlock(
            block.get(), models().cubeAll(id.getPath(), mcLoc("block/bedrock"))
        ));
        // Issue #39: every GT-owned liquid block (the 6 spring bodies + the
        // 3 surface waters) needs a resolvable blockstate, otherwise the
        // model manager logs a missing-blockstate exception per block. The
        // shared cube model is the palette/item fallback only: in-world
        // rendering goes through LiquidBlockRenderer and the FluidType
        // client sprites (issue #38), never through this model.
        var liquidFallback = models().cubeAll("gt_liquid_body", mcLoc("block/water_still"));
        Gt6Blocks.fluidBodyBlocks().forEach((id, block) ->
            simpleBlock(block.get(), liquidFallback));
        Gt6Blocks.surfaceWaterBlocks().forEach((id, block) ->
            simpleBlock(block.get(), liquidFallback));
        var indicator = Gt6Blocks.FLUID_SPRING_INDICATOR_GRASS.get();
        var green = models().cubeBottomTop("fluid_spring_indicator_grass_green", mcLoc("block/grass_block_side"), mcLoc("block/dirt"), mcLoc("block/grass_block_top"));
        var yellow = models().cubeBottomTop("fluid_spring_indicator_grass_yellow", mcLoc("block/sandstone"), mcLoc("block/dirt"), mcLoc("block/sand"));
        var brown = models().cubeBottomTop("fluid_spring_indicator_grass_brown", mcLoc("block/dirt"), mcLoc("block/dirt"), mcLoc("block/coarse_dirt"));
        getVariantBuilder(indicator).forAllStates(state -> net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder().modelFile(switch (state.getValue(org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock.KIND)) { case GREEN -> green; case YELLOW -> yellow; case BROWN -> brown; }).build());
        // T127G-MC-BEDROCK-FLOWERS: one generated-only modern identity per
        // active FlowersA/B metadata value. This slice intentionally has no
        // item models; it owns the world indicator surface only.
        org.gt6modern.neoforge.registration.BedrockIndicatorFlowerBlocks.blocks()
            .forEach((id, block) -> {
                String texture = id.getPath().substring(
                    "bedrock_indicator_".length()
                );
                simpleBlock(
                    block.get(),
                    models().cross(
                        id.getPath(),
                        modLoc("block/bedrock_indicator/" + texture)
                    )
                );
            });
        Gt6Blocks.catalogFormBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().withExistingParent(id.getPath(), mcLoc("block/block"))
                .customLoader(MaterialFormModelBuilder::new).form(id.getPath().substring(5), true).end()
        ));
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (StandaloneBlockColors.contains(id.getPath())) {
                String icon = switch (id.getPath()) {
                    case "cfoam" -> "cfoam_hardened";
                    case "cfoam_fresh" -> "cfoam_fresh";
                    case "glass", "glass_glow" -> "glass_clear";
                    default -> id.getPath();
                };
                var model = models().cubeAll(id.getPath(), modLoc("block/legacy/standalone/iconsets/" + icon));
                model.element().from(0, 0, 0).to(16, 16, 16)
                    .allFaces((direction, face) -> face.texture("#all").tintindex(0).cullface(direction)).end();
                if (id.getPath().startsWith("glass")) model.renderType("minecraft:translucent");
                simpleBlockWithItem(block.get(), model);
            } else {
                standaloneBlock(id.getPath(), block.get());
            }
        });
        // T127G-W-F2b (D105): exact imported legacy clay textures.
        Gt6Blocks.coloredClayPitBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(), modLoc("block/" + id.getPath()))
        ));
        // D107 temporary project-owned presentation: T127H owns final crystal art.
        Gt6Blocks.netherCrystalBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(), mcLoc("block/amethyst_block"))
        ));
        Gt6Blocks.catalogTransportBlocks().forEach((id, block) -> simpleBlock(
            block.get(), models().cubeAll("block/" + id.getPath(), mcLoc("block/iron_block"))
        ));
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            staticMaterialOre(family.stoneId(), Gt6Blocks.oreBlocks().get(family.stoneId()).get());
            staticMaterialOre(
                family.deepslateId(),
                Gt6Blocks.oreBlocks().get(family.deepslateId()).get()
            );
            // T127G task 6 (D092): host-aware small-ore blocks.
            if (family.hasSmallOre()) {
                staticMaterialOre(
                    family.smallStoneId(),
                    Gt6Blocks.oreBlocks().get(family.smallStoneId()).get()
                );
                staticMaterialOre(
                    family.smallDeepslateId(),
                    Gt6Blocks.oreBlocks().get(family.smallDeepslateId()).get()
                );
            }
            if (family.hasGravelSmallOre()) {
                staticMaterialOre(
                    family.gravelSmallId(),
                    Gt6Blocks.oreBlocks().get(family.gravelSmallId()).get()
                );
            }
            if (family.hasSandSmallOre()) {
                staticMaterialOre(
                    family.sandSmallId(),
                    Gt6Blocks.oreBlocks().get(family.sandSmallId()).get()
                );
            }
            if (family.hasNetherrackSmallOre()) {
                staticMaterialOre(
                    family.netherrackSmallId(),
                    Gt6Blocks.oreBlocks().get(family.netherrackSmallId()).get()
                );
            }
            // T127G-W-I2 (D100): netherrack normal-ore carriers.
            if (family.hasNetherrackOre()) {
                staticMaterialOre(
                    family.netherrackOreId(),
                    Gt6Blocks.oreBlocks().get(family.netherrackOreId()).get()
                );
            }
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // endstone carrier lanes.
            if (family.hasEndStoneSmallOre()) {
                staticMaterialOre(
                    family.endStoneSmallId(),
                    Gt6Blocks.oreBlocks().get(family.endStoneSmallId()).get()
                );
            }
            if (family.hasEndStoneOre()) {
                staticMaterialOre(
                    family.endStoneOreId(),
                    Gt6Blocks.oreBlocks().get(family.endStoneOreId()).get()
                );
            }
        }
        // T127G task 7 (D093): stone-layer blockstates + items (models come
        // from StaticMaterialModelProvider's tinted host cubes).
        Gt6Blocks.stoneLayerBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(),
            new ModelFile.UncheckedModelFile(modLoc("block/" + id.getPath()))
        ));
        // T127G task 10 (D097): decoration blocks. Plain placeholder cubes
        // for everything except the pillar logs (axis variants) and Glowtus.
        Gt6Blocks.decorBlocks().forEach((id, block) -> {
            String path = id.getPath();
            if (block.get() instanceof net.minecraft.world.level.block.RotatedPillarBlock pillar
                    && !path.startsWith("log_")) {
                boolean beam = path.endsWith("_beam");
                String species = path.substring(0, path.lastIndexOf('_'));
                String kind = beam ? "beam" : "log";
                axisBlock(pillar, modLoc("block/tree/" + kind + "_side_" + species),
                    modLoc("block/tree/" + kind + "_top_" + species));
                simpleBlockItem(pillar, models().getExistingFile(modLoc("block/" + path)));
            } else if (block.get() instanceof net.minecraft.world.level.block.RotatedPillarBlock pillar) {
                String variant = path.substring("log_".length());
                axisBlock(pillar, modLoc("block/tree/log_side_" + variant), modLoc("block/tree/log_top_" + variant));
                simpleBlockItem(pillar, models().getExistingFile(modLoc("block/" + path)));
            } else if (block.get() instanceof org.gt6modern.neoforge.block.Gt6SaplingBlock sapling) {
                ModelFile saplingModel = models().cross(
                    path, modLoc("block/tree/sapling_small_" + path.substring(0, path.lastIndexOf('_')))
                ).renderType("cutout");
                getVariantBuilder(sapling).forAllStates(state ->
                    net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
                        .modelFile(saplingModel).build()
                );
                simpleBlockItem(block.get(), saplingModel);
            } else if (block.get() instanceof org.gt6modern.neoforge.block.Gt6LeavesBlock leaves) {
                if (path.equals("rainbowood_leaves")) return; // Tint-index geometry is generated by TreePlantAssetsProvider.
                ModelFile leafModel = models().cubeAll(path,
                    modLoc("block/tree/leaves_" + path.substring(0, path.lastIndexOf('_')))).renderType("cutout");
                getVariantBuilder(leaves).forAllStates(state ->
                    net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder().modelFile(leafModel).build());
                simpleBlockItem(leaves, leafModel);
            } else if (block.get() instanceof org.gt6modern.neoforge.block.GlowtusBlock
                    || block.get() instanceof org.gt6modern.neoforge.block.SurfaceStickBlock) {
                // TreePlantAssetsProvider owns source lily / thin-stick geometry and item variants.
            } else if (block.get() instanceof org.gt6modern.neoforge.block.BushBlock bush) {
                // TreePlantAssetsProvider owns every berry/age/attachment variant and item.
            } else {
                simpleBlockWithItem(
                    block.get(), models().cubeAll(path, mcLoc("block/stone"))
                );
            }
        });
        horizontalBlock(
            Gt6Blocks.KINETIC_CRUSHER.get(),
            state -> machineStateModel(
                Gt6Blocks.KINETIC_CRUSHER_ID.getPath(),
                state.getValue(CrusherBlock.VISUAL_STATE).getSerializedName()
            )
        );
        simpleBlockItem(
            Gt6Blocks.KINETIC_CRUSHER.get(),
            machineStateModel(Gt6Blocks.KINETIC_CRUSHER_ID.getPath(), "idle")
        );
        horizontalBlock(
            Gt6Blocks.BRONZE_STEAM_ENGINE.get(),
            state -> machineStateModel(
                Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath(),
                state.getValue(BronzeSteamEngineBlock.VISUAL_STATE).getSerializedName()
            )
        );
        simpleBlockItem(
            Gt6Blocks.BRONZE_STEAM_ENGINE.get(),
            machineStateModel(
                Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath(),
                SteamEngineVisualState.READY.getSerializedName()
            )
        );
    }

    private void staticMaterialOre(
        net.minecraft.resources.ResourceLocation id,
        net.minecraft.world.level.block.Block block
    ) {
        ModelFile model = new ModelFile.UncheckedModelFile(modLoc("block/" + id.getPath()));
        simpleBlockWithItem(block, model);
    }

    private ModelFile machineStateModel(String blockName, String stateName) {
        return new ModelFile.UncheckedModelFile(
            modLoc("block/" + blockName + "_" + stateName)
        );
    }

    private void standaloneBlock(String path, net.minecraft.world.level.block.Block block) {
        var definition = StandaloneBlockVisuals.require(path);
        java.util.List<ModelFile> variants = new java.util.ArrayList<>();
        for (int index = 0; index < definition.variants().size(); index++) {
            var variant = definition.variants().get(index);
            int sourceIndex = definition.shape() == StandaloneBlockVisuals.Shape.RAIL ? variant.sourceMeta() : index;
            variants.add(standaloneModel(path + "_source_" + sourceIndex, definition.shape(), variant));
            if (definition.shape() == StandaloneBlockVisuals.Shape.PATH)
                pathModel(path + "_source_half_" + sourceIndex, variant, 7);
        }
        if (block instanceof net.minecraft.world.level.block.IronBarsBlock bars) {
            connectedBars(path, bars, definition.variants().getFirst());
        } else {
            var variantProperty = block.getStateDefinition().getProperty("variant");
            var axisProperty = block.getStateDefinition().getProperty("axis");
            var facingProperty = block.getStateDefinition().getProperty("facing");
            getVariantBuilder(block).forAllStates(state -> {
                int variant = variantProperty == null ? 0 : Integer.parseInt(serialized(state, variantProperty));
                String axis = axisProperty == null ? "y" : serialized(state, axisProperty);
                int rotationX = axis.equals("y") ? 0 : 90;
                int rotationY = axis.equals("x") ? 90 : 0;
                if (definition.shape() == StandaloneBlockVisuals.Shape.SLAB && facingProperty != null) {
                    int[] rotation = slabRotation(serialized(state, facingProperty));
                    rotationX = rotation[0];
                    rotationY = rotation[1];
                }
                return net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
                    .modelFile(variants.get(variant)).rotationX(rotationX).rotationY(rotationY).build();
            });
            if (variantProperty != null) {
                var item = itemModels().withExistingParent(path, variants.getFirst().getLocation());
                for (int index = 1; index < variants.size(); index++) {
                    item.override().predicate(modLoc("variant"), index / 16.0F).model(variants.get(index)).end();
                }
            } else simpleBlockItem(block, variants.getFirst());
        }
        // Stable base resource remains available to existing references.
        models().withExistingParent(path, variants.getFirst().getLocation());
    }

    private static <T extends Comparable<T>> String serialized(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.state.properties.Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static int[] slabRotation(String facing) {
        return new int[]{
            switch (facing) { case "up" -> 180; case "north", "east", "west" -> 270; case "south" -> 90; default -> 0; },
            switch (facing) { case "east" -> 90; case "west" -> 270; default -> 0; }
        };
    }

    private ModelFile standaloneModel(String name, StandaloneBlockVisuals.Shape shape, StandaloneBlockVisuals.Variant v) {
        if (shape == StandaloneBlockVisuals.Shape.PATH) return pathModel(name, v, 15);
        if (shape == StandaloneBlockVisuals.Shape.RAIL) return railModel(name, v);
        if (shape == StandaloneBlockVisuals.Shape.CROSS)
            return models().cross(name, v.side()).renderType("minecraft:cutout");
        var model = models().withExistingParent(name, mcLoc("block/block"))
            .texture("side", v.side()).texture("top", v.top()).texture("bottom", v.bottom()).texture("particle", v.side());
        switch (shape) {
            case CUBE, AXIS, LEAVES, FLUID -> box(model, v, 0, 0, 0, 16, 16, 16);
            case SLAB -> box(model, v, 0, 0, 0, 16, 8, 16);
            case PATH -> box(model, v, 0, 0, 0, 16, 15, 16);
            case LILYPAD, RAIL -> box(model, v, 0, 1, 0, 16, 1, 16);
            case BARS -> {
                // Source BlockBaseBars item lattice: six one-pixel members.
                box(model, v, 0, 0, 7, 1, 16, 8);
                box(model, v, 15, 0, 7, 16, 16, 8);
                box(model, v, 1, 0, 7, 15, 1, 8);
                box(model, v, 1, 15, 7, 15, 16, 8);
                box(model, v, 5, 1, 7, 6, 15, 8);
                box(model, v, 10, 1, 7, 11, 15, 8);
            }
            case SPIKES -> {
                if (v.sourceMeta() % 8 >= 6) {
                    // BlockBaseSpike.SpikeRendererOmni: center and twelve rods.
                    box(model, v, 4, 4, 4, 12, 12, 12);
                    for (int a : new int[]{5, 10}) for (int b : new int[]{5, 10}) {
                        box(model, v, 0, a, b, 16, a + 1, b + 1);
                        box(model, v, a, 0, b, a + 1, 16, b + 1);
                        box(model, v, a, b, 0, a + 1, b + 1, 16);
                    }
                } else {
                    // Ordinary (not April Fool) thirteen-pass shape in all six source orientations.
                    spikeBox(model, v, 0, 0, 0, 16, 2, 16);
                    for (int x : new int[]{4, 11}) for (int z : new int[]{4, 11}) {
                        spikeBox(model, v, x, 1, z, x + 1, 15, z + 1);
                        spikeBox(model, v, x - 1, 1, z - 1, x + 2, 11, z + 2);
                        spikeBox(model, v, x - 2, 1, z - 2, x + 3, 7, z + 3);
                    }
                }
            }
            default -> throw new IllegalArgumentException("Unhandled standalone shape: " + shape);
        }
        if (shape == StandaloneBlockVisuals.Shape.FLUID) model.renderType("minecraft:translucent");
        else if (shape == StandaloneBlockVisuals.Shape.LEAVES || shape == StandaloneBlockVisuals.Shape.LILYPAD
                || shape == StandaloneBlockVisuals.Shape.RAIL) model.renderType("minecraft:cutout");
        return model;
    }

    private ModelFile pathModel(String name, StandaloneBlockVisuals.Variant v, int height) {
        var model = models().withExistingParent(name, mcLoc("block/block"))
            .texture("side", v.side()).texture("top", v.top()).texture("bottom", v.bottom())
            .texture("particle", v.side()).texture("path_overlay", modLoc(
                "block/legacy/standalone/iconsets/" + (height == 7 ? "path_slab" : "path_side")))
            .renderType("minecraft:cutout");
        box(model, v, 0, 0, 0, 16, height, 16);
        model.element().from(0, 0, 0).to(16, height, 16)
            .face(net.minecraft.core.Direction.NORTH).texture("#path_overlay").end()
            .face(net.minecraft.core.Direction.SOUTH).texture("#path_overlay").end()
            .face(net.minecraft.core.Direction.WEST).texture("#path_overlay").end()
            .face(net.minecraft.core.Direction.EAST).texture("#path_overlay").end().end();
        return model;
    }

    private ModelFile railModel(String name, StandaloneBlockVisuals.Variant v) {
        boolean curved = v.side().getPath().contains("rail_turned_");
        int direction = curved ? v.sourceMeta() : v.sourceMeta() & 7;
        String parent = switch (direction) {
            case 2, 4 -> "template_rail_raised_ne";
            case 3, 5 -> "template_rail_raised_sw";
            default -> "rail_flat";
        };
        var model = models().withExistingParent(name, mcLoc("block/" + parent))
            .texture("rail", v.side()).texture("particle", v.side()).renderType("minecraft:cutout");
        int rotation = curved ? (direction - 6) * 90 : direction == 1 || direction == 2 || direction == 3 ? 90 : 0;
        if (rotation != 0) model.rootTransforms().rotation(0, -rotation, 0, true)
            .origin(new org.joml.Vector3f(0.5F, 0.5F, 0.5F)).end();
        return model;
    }

    private static void box(net.neoforged.neoforge.client.model.generators.BlockModelBuilder model,
            StandaloneBlockVisuals.Variant v, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).color(v.argb())
            .allFaces((direction, face) -> face.texture(switch (direction) {
                case UP -> "#top"; case DOWN -> "#bottom"; default -> "#side";
            })).end();
        if (v.side().getPath().startsWith("block/material_family/")) {
            model.texture("overlay", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                v.side().getNamespace(), v.side().getPath() + "_overlay"));
            model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((direction, face) -> face.texture("#overlay")).end();
        }
    }

    private static void spikeBox(net.neoforged.neoforge.client.model.generators.BlockModelBuilder model,
            StandaloneBlockVisuals.Variant v, float x1, float y1, float z1, float x2, float y2, float z2) {
        switch (v.sourceMeta() % 8) {
            case 0 -> box(model, v, x1, y1, z1, x2, y2, z2);
            case 1 -> box(model, v, x1, 16 - y2, z1, x2, 16 - y1, z2);
            case 2 -> box(model, v, x1, z1, y1, x2, z2, y2);
            case 3 -> box(model, v, x1, z1, 16 - y2, x2, z2, 16 - y1);
            case 4 -> box(model, v, y1, x1, z1, y2, x2, z2);
            case 5 -> box(model, v, 16 - y2, x1, z1, 16 - y1, x2, z2);
            default -> throw new IllegalArgumentException("Omnidirectional spikes use their own source geometry");
        }
    }

    private void connectedBars(String path, net.minecraft.world.level.block.IronBarsBlock block,
            StandaloneBlockVisuals.Variant v) {
        var post = models().withExistingParent(path + "_post", mcLoc("block/block"))
            .texture("side", v.side()).texture("top", v.top()).texture("bottom", v.bottom()).texture("particle", v.side());
        box(post, v, 7, 0, 7, 9, 16, 9);
        var arm = models().withExistingParent(path + "_arm", mcLoc("block/block"))
            .texture("side", v.side()).texture("top", v.top()).texture("bottom", v.bottom()).texture("particle", v.side());
        box(arm, v, 7, 0, 0, 9, 1, 8);
        box(arm, v, 7, 15, 0, 9, 16, 8);
        box(arm, v, 7, 1, 2, 9, 15, 3);
        var multipart = getMultipartBuilder(block);
        multipart.part().modelFile(post).addModel().end();
        var directions = java.util.List.of(net.minecraft.world.level.block.PipeBlock.NORTH,
            net.minecraft.world.level.block.PipeBlock.EAST, net.minecraft.world.level.block.PipeBlock.SOUTH,
            net.minecraft.world.level.block.PipeBlock.WEST);
        for (int i = 0; i < directions.size(); i++) {
            multipart.part().modelFile(arm).rotationY(i * 90).addModel().condition(directions.get(i), true).end();
        }
        simpleBlockItem(block, new ModelFile.UncheckedModelFile(modLoc("block/" + path + "_source_0")));
    }
}
