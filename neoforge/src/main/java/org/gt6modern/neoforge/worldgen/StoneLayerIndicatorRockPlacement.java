// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.StoneLayerDefinition;
import org.gt6modern.core.worldgen.StoneLayerNoDeepSubstitution;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;

/** Platform classification and atomic mutation seam for layer indicator rocks. */
final class StoneLayerIndicatorRockPlacement {
    interface WorldAccess {
        BlockState blockState();

        boolean setBlock(BlockState state);

        StoneLayerIndicatorRockBlockEntity blockEntity();
    }

    private StoneLayerIndicatorRockPlacement() {
    }

    /** Air and easy-replaceable blocks are the modern {@code NB/WD.easyRep} lane. */
    static boolean isSurfaceCandidate(BlockState state) {
        return state.isAir() || state.canBeReplaced();
    }

    /** Modern successors of legacy Material clay/sand/grass/ground. */
    static boolean isEligibleOpaqueGround(BlockState state) {
        return isEligibleOpaqueGround(
            state,
            state.is(net.minecraft.tags.BlockTags.DIRT),
            state.is(net.minecraft.tags.BlockTags.SAND)
        );
    }

    static boolean isEligibleOpaqueGround(BlockState state, boolean dirt, boolean sand) {
        return dirt
            || sand
            || state.is(Blocks.GRAVEL)
            || state.is(Blocks.CLAY);
    }

    /**
     * Legacy {@code mMaterialSurface}: physical host identity, except that an
     * active mNoDeep DEEPSLATE sentinel carries Deepslate itself.
     */
    static MaterialId surfaceMaterial(
        StoneLayerDefinition layer,
        MaterialId currentWindowMaterial
    ) {
        if (StoneLayerNoDeepSubstitution.isDeepslate(currentWindowMaterial)) {
            return StoneLayerNoDeepSubstitution.DEEPSLATE;
        }
        if (layer.stoneBlock().toString().equals("minecraft:stone")) {
            return MaterialId.gt6Modern("stone");
        }
        return new MaterialId(layer.stoneBlock());
    }

    /**
     * Writes the marker and payload as one logical mutation. Unsupported
     * material and failed placement do not mutate the world. A missing or
     * rejecting BlockEntity restores the old state; if that recovery is
     * refused, placement fails fast instead of silently leaving an
     * uninitialized marker behind.
     */
    static boolean placeInitialized(WorldAccess world, BlockState indicator, MaterialId material) {
        if (!StoneLayerIndicatorRockDrops.supports(material)) {
            return false;
        }
        BlockState oldState = world.blockState();
        if (!world.setBlock(indicator)) {
            return false;
        }
        StoneLayerIndicatorRockBlockEntity blockEntity = world.blockEntity();
        if (blockEntity != null && blockEntity.initialize(material)) {
            return true;
        }
        if (!world.setBlock(oldState) || !world.blockState().equals(oldState)) {
            throw new IllegalStateException(
                "Indicator-rock payload initialization failed and the old block state could not be restored"
            );
        }
        return false;
    }
}
