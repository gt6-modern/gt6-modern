// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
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
    private final PackOutput packOutput;
    private final ExistingFileHelper files;

    public StarterBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
        this.packOutput = output;
        this.files = existingFileHelper;
    }

    @Override
    public CompletableFuture<?> run(net.minecraft.data.CachedOutput cache) {
        // B01: bake one tinted spring backing sprite per catalogued fluid.
        // UNINITIALIZED (no fluid) and LAVA (vanilla sprite) are skipped.
        try {
            for (org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual visual
                    : org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.values()) {
                if (visual == org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.UNINITIALIZED
                        || visual == org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.LAVA) {
                    continue;
                }
                String serialized = visual.getSerializedName();
                var entry = org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault()
                    .get(org.gt6modern.core.fluid.FluidId.gt6Modern(serialized))
                    .orElseThrow(() -> new IllegalStateException(
                        "Missing catalog fluid for spring visual: " + serialized
                    ));
                var color = entry.definition().color();
                int rgb = (color.red() << 16) | (color.green() << 8) | color.blue();
                B01VisualTextures.tint(
                    packOutput, cache,
                    "/assets/gt6modern/textures/block/fluid/still.png",
                    "block/b01/spring_" + serialized,
                    rgb
                );
                files.trackGenerated(
                    ResourceLocation.fromNamespaceAndPath(
                        Gt6ModernCore.MOD_ID, "block/b01/spring_" + serialized
                    ),
                    net.minecraft.server.packs.PackType.CLIENT_RESOURCES, ".png", "textures"
                );
            }
        } catch (java.io.IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
        return super.run(cache);
    }

    @Override
    protected void registerStatesAndModels() {
        // B01: one state variant + one block model per FluidSpringBlock.Visual
        // serialized name. No inventory model (the block has no BlockItem).
        var spring = Gt6Blocks.FLUID_SPRING.get();
        getVariantBuilder(spring).forAllStates(state -> {
            var visual = state.getValue(org.gt6modern.neoforge.worldgen.FluidSpringBlock.VISUAL);
            ModelFile model = springModel(visual);
            return net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
                .modelFile(model).build();
        });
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
                    ).renderType("cutout")
                );
            });
        // P12-H02 C1-second (T-H02-20): form_ore_<host> blocks keep their
        // blockstate + item model here, while FormOreHostModelProvider owns
        // the host-aware ore block model (D136 untinted mask).
        Gt6Blocks.catalogFormBlocks().forEach((id, block) -> {
            // P12-H02 C1-third (T-H02-27): material-less generic form blocks
            // keep blockstate + item model here; FormIconAssetsProvider owns
            // their block model and the project-original generic_block shape
            // texture (D136 untinted route).
            if (FormBlockShapeCatalog.isGenericBlockForm(id.getPath())) {
                simpleBlockWithItem(
                    block.get(),
                    new ModelFile.UncheckedModelFile(modLoc("block/" + id.getPath()))
                );
                return;
            }
            // P12-H02 C1-second (T-H02-20): form_ore_<host> blocks keep their
            // blockstate + item model here, while FormOreHostModelProvider owns
            // the host-aware ore block model (D136 untinted mask).
            if (FormOreHostCatalog.isFormOreBlock(id.getPath())) {
                simpleBlockWithItem(
                    block.get(),
                    new ModelFile.UncheckedModelFile(modLoc("block/" + id.getPath()))
                );
                return;
            }
            // P12-H02 C1-first (T-H02-17): form blocks with a direct legacy
            // METALLIC shape match use the exact imported CC0 texture; the
            // remaining forms keep the iron placeholder until their batch.
            String texture = FormBlockShapeCatalog.legacyShapeTexture(id.getPath());
            simpleBlockWithItem(
                block.get(),
                models().cubeAll(
                    id.getPath(),
                    texture != null
                        ? net.minecraft.resources.ResourceLocation.parse(texture)
                        : mcLoc("block/iron_block")
                )
            );
        });
        // P12-H02 C1-second (T-H02-20): standalone blocks covered by
        // WorldBlockTextureCatalog use exact imported legacy iconsets textures.
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.block.LegacyGrassVariantBlock.handles(id.getPath())
                || org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.handles(id.getPath())
                || org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock.handles(id.getPath())) {
                return;
            }
            if (org.gt6modern.neoforge.block.CatalogBaleBlock.handles(id.getPath())) {
                baleBlock(id.getPath(), block.get());
                return;
            }
            // D210: the ten plain metal rails draw the already-imported RAIL_STRAIGHT iconsets
            // (P12-H02 deferred-A-candidate rows). The rail sprites carry transparent gaps, so
            // the cube is cutout; the carrier stays a plain cube with no runtime rail state.
            String railTexture = PlainRailAssets.texture(id.getPath());
            if (railTexture != null) {
                simpleBlockWithItem(
                    block.get(),
                    models().cubeAll(id.getPath(),
                        net.minecraft.resources.ResourceLocation.parse(railTexture)).renderType("cutout")
                );
                return;
            }
            String worldTexture = id.getPath().equals("longdistpipe_01")
                ? "gt6modern:block/legacy/standalone/iconsets/long_dist_pipe_item"
                : WorldBlockTextureCatalog.worldTexture(id.getPath());
            simpleBlockWithItem(
                block.get(),
                models().cubeAll(
                    id.getPath(),
                    worldTexture != null
                        ? net.minecraft.resources.ResourceLocation.parse(worldTexture)
                        : mcLoc("block/stone")
                )
            );
        });
        // T127G-W-F2b (D105): exact imported legacy clay textures.
        Gt6Blocks.coloredClayPitBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(), modLoc("block/" + id.getPath()))
        ));
        // D204: D107's temporary amethyst presentation is replaced by the twelve
        // legacy CrystalOres iconsets imported in P12-H02 (Textures.BlockIcons.CRYSTAL_ORES).
        Gt6Blocks.netherCrystalBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(),
                modLoc("block/legacy/standalone/iconsets/crystal_ore_"
                    + id.getPath().substring("nether_crystal_".length())))
        ));

        // #566: catalog transport blockstates are transport-shell multiparts generated by
        // TransportShellAssetsProvider, so the rendered shape is the shape the block collides
        // with. A cube_all here was the mismatch: solid on screen, thin arms in the world.
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            staticMaterialOre(family.stoneId(), Gt6Blocks.oreBlocks().get(family.stoneId()).get());
            staticMaterialOre(
                family.deepslateId(),
                Gt6Blocks.oreBlocks().get(family.deepslateId()).get()
            );
            for (var id : family.sedimentOreIds()) {
                staticMaterialOre(id, Gt6Blocks.oreBlocks().get(id).get());
            }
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
        Gt6Blocks.stoneLayerOreBlocks().forEach((id, block) -> staticMaterialOre(id, block.get()));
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
                // D212: the legacy BlockDiggable decoration carriers (peat = TURF,
                // red_clay = CLAY_RED) draw the already-imported DIGGABLES iconsets.
                String diggableTexture = DecorDiggableAssets.texture(path);
                if (diggableTexture != null) {
                    simpleBlockWithItem(
                        block.get(),
                        models().cubeAll(path,
                            net.minecraft.resources.ResourceLocation.parse(diggableTexture))
                    );
                    return;
                }
                // P12-H02 C1-second (T-H02-20): covered decor blocks use
                // exact imported legacy iconsets textures.
                String worldTexture = WorldBlockTextureCatalog.worldTexture(path);
                simpleBlockWithItem(
                    block.get(), models().cubeAll(path,
                        worldTexture != null
                            ? net.minecraft.resources.ResourceLocation.parse(worldTexture)
                            : mcLoc("block/stone")
                    )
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

    private ModelFile springModel(org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual visual) {
        String serialized = visual.getSerializedName();
        String name = "fluid_spring_" + serialized;
        if (visual == org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.UNINITIALIZED) {
            return models().cubeAll(name, mcLoc("block/bedrock"));
        }
        ResourceLocation fluidSprite = visual == org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.LAVA
            ? mcLoc("block/lava_still")
            : modLoc("block/b01/spring_" + serialized);
        return models().getBuilder(name)
            .texture("fluid", fluidSprite)
            .texture("overlay", modLoc("block/machine/placeablesets/fluid_spring"))
            .texture("particle", "#fluid")
            .element()
                .from(0, 0, 0).to(16, 16, 16)
                .allFaces((direction, face) -> face.texture("#fluid").cullface(direction))
                .end()
            .element()
                .from(0, 0, 0).to(16, 16, 16)
                .allFaces((direction, face) -> face.texture("#overlay").cullface(direction))
                .end()
            .renderType(visual == org.gt6modern.neoforge.worldgen.FluidSpringBlock.Visual.LAVA
                ? "cutout"
                : "translucent");
    }

    /**
     * The two source bales (legacy {@code BlockBaseBale} + {@code Textures.BlockIcons.BALES_CROP} /
     * {@code BALES_GRASS}): four varieties, each a pillar (axis x/y/z) whose ends show the
     * variety's top icon and whose sides show its side icon. The imported iconsets under
     * {@code legacy/standalone/iconsets} were packaged but never consumed while these blocks
     * emitted a vanilla-stone {@code cube_all} placeholder with no axis/variant states.
     */
    private void baleBlock(String path, net.minecraft.world.level.block.Block block) {
        if (!(block instanceof net.minecraft.world.level.block.RotatedPillarBlock pillar)) {
            throw new IllegalStateException("Bale block is not a pillar: " + path);
        }
        boolean grass = path.equals("bale_grass");
        String[] cropTops = {"rye_top", "oat_top", "barley_top", "rice_top"};
        String[] cropSides = {"rye_side", "oat_side", "barley_side", "rice_side"};
        String[] grassTops = {"grass_top", "grass_top_dry", "grass_top_moldy", "grass_top_rotten"};
        String[] grassSides = {"grass_side", "grass_side_dry", "grass_side_moldy", "grass_side_rotten"};
        ModelFile[] vertical = new ModelFile[4];
        ModelFile[] horizontal = new ModelFile[4];
        for (int variety = 0; variety < 4; variety++) {
            ResourceLocation end = modLoc("block/legacy/standalone/iconsets/"
                + (grass ? grassTops[variety] : cropTops[variety]));
            ResourceLocation side = modLoc("block/legacy/standalone/iconsets/"
                + (grass ? grassSides[variety] : cropSides[variety]));
            String stem = variety == 0 ? path : path + "_" + variety;
            vertical[variety] = models().cubeColumn(stem, side, end);
            horizontal[variety] = models().cubeColumnHorizontal(stem + "_horizontal", side, end);
        }
        var states = getVariantBuilder(pillar);
        for (int variety = 0; variety < 4; variety++) {
            states.partialState()
                .with(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Y)
                .with(org.gt6modern.neoforge.block.CatalogBaleBlock.VARIANT, variety)
                .modelForState().modelFile(vertical[variety]).addModel();
            states.partialState()
                .with(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X)
                .with(org.gt6modern.neoforge.block.CatalogBaleBlock.VARIANT, variety)
                .modelForState().modelFile(horizontal[variety]).rotationX(90).rotationY(90).addModel();
            states.partialState()
                .with(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Z)
                .with(org.gt6modern.neoforge.block.CatalogBaleBlock.VARIANT, variety)
                .modelForState().modelFile(horizontal[variety]).rotationX(90).addModel();
        }
        simpleBlockItem(pillar, vertical[0]);
    }
}
