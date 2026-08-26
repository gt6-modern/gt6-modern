// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** Registry-aware, fail-closed target validation shared by decoding and placement. */
final class ClayPitTargetResolver {
    static final Codec<ResourceLocation> CODEC = ResourceLocation.CODEC.validate(
        ClayPitTargetResolver::validate
    );

    private ClayPitTargetResolver() {
    }

    static Optional<BlockState> resolve(ResourceLocation targetBlock) {
        return BuiltInRegistries.BLOCK.getOptional(targetBlock)
            .map(block -> block.defaultBlockState())
            .filter(state -> !state.isAir());
    }

    static void requireValid(ResourceLocation targetBlock) {
        if (resolve(targetBlock).isEmpty()) {
            throw new IllegalArgumentException(
                "Clay-pit target must resolve to a registered non-air block: " + targetBlock
            );
        }
    }

    static boolean placeIfValid(
        ResourceLocation targetBlock,
        Predicate<BlockState> placement
    ) {
        Optional<BlockState> state = resolve(targetBlock);
        return state.isPresent() && placement.test(state.get());
    }

    private static DataResult<ResourceLocation> validate(ResourceLocation targetBlock) {
        return resolve(targetBlock).isPresent()
            ? DataResult.success(targetBlock)
            : DataResult.error(() ->
                "Clay-pit target must resolve to a registered non-air block: " + targetBlock
            );
    }
}
