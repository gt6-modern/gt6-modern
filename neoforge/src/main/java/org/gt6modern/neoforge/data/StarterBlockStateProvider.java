// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Generates starter ore blockstates plus block and matching inventory models. */
public final class StarterBlockStateProvider extends BlockStateProvider {
    public StarterBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        for (Map.Entry<ResourceLocation, Supplier<Block>> entry : Gt6Blocks.oreBlocks().entrySet()) {
            Block block = entry.getValue().get();
            ModelFile model = models().cubeAll(
                entry.getKey().getPath(),
                vanillaPlaceholderTexture(entry.getKey().getPath())
            );
            simpleBlockWithItem(block, model);
        }
        ModelFile crusherModel = models().cubeAll(
            Gt6Blocks.KINETIC_CRUSHER_ID.getPath(),
            mcLoc("block/deepslate_tiles")
        );
        simpleBlockWithItem(Gt6Blocks.KINETIC_CRUSHER.get(), crusherModel);
        ModelFile engineModel = models().cubeAll(
            Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath(),
            mcLoc("block/copper_block")
        );
        simpleBlockWithItem(Gt6Blocks.BRONZE_STEAM_ENGINE.get(), engineModel);
    }

    private ResourceLocation vanillaPlaceholderTexture(String blockPath) {
        return switch (blockPath) {
            case "copper_ore" -> mcLoc("block/copper_ore");
            case "iron_ore" -> mcLoc("block/iron_ore");
            case "tin_ore" -> mcLoc("block/raw_iron_block");
            default -> throw new IllegalArgumentException(
                "Missing starter ore placeholder texture: " + blockPath
            );
        };
    }
}
