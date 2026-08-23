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
        Gt6Blocks.catalogFormBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(), mcLoc("block/iron_block"))
        ));
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(), models().cubeAll(id.getPath(), mcLoc("block/stone"))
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
        }
        // T127G task 7 (D093): stone-layer blockstates + items (models come
        // from StaticMaterialModelProvider's tinted host cubes).
        Gt6Blocks.stoneLayerBlocks().forEach((id, block) -> simpleBlockWithItem(
            block.get(),
            new ModelFile.UncheckedModelFile(modLoc("block/" + id.getPath()))
        ));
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
}
