// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Optional;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.StoneLayerWindow;

/** Resolves ore blocks owned by the current layer, not the pre-replacement world host. */
public final class StoneLayerOreBlockResolver {
    private StoneLayerOreBlockResolver() {}

    public static Optional<BlockState> resolve(StoneLayerWindow.Slot current,
        boolean deep, MaterialId material, boolean small) {
        return org.gt6modern.core.worldgen.StoneLayerOreHosts.resolve(current, deep, material, small)
            .map(id -> net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path()))
            .map(org.gt6modern.neoforge.registration.Gt6Blocks.stoneLayerOreBlocks()::get)
            .map(supplier -> supplier.get().defaultBlockState());
    }
}
