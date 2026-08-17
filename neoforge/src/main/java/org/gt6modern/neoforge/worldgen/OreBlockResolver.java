// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Strict host-tag and material-to-block boundary for modern ore placement. */
public final class OreBlockResolver {
    @FunctionalInterface
    public interface OwnedOreLookup {
        Optional<Block> find(MaterialId material, OreHostRock hostRock);
    }

    private final OwnedOreLookup ownedOreLookup;

    public OreBlockResolver(OwnedOreLookup ownedOreLookup) {
        this.ownedOreLookup = Objects.requireNonNull(ownedOreLookup, "ownedOreLookup");
    }

    public static OreBlockResolver createDefault() {
        return new OreBlockResolver(OreBlockResolver::lookupOwnedOreBlock);
    }

    public Optional<BlockState> resolve(MaterialId material, BlockState host) {
        Objects.requireNonNull(host, "host");
        return classifyHost(host).flatMap(hostRock -> resolve(material, hostRock));
    }

    public Optional<BlockState> resolve(MaterialId material, OreHostRock hostRock) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(hostRock, "hostRock");
        return ownedOreLookup.find(material, hostRock).map(Block::defaultBlockState);
    }

    public static Optional<OreHostRock> classifyHost(BlockState host) {
        Objects.requireNonNull(host, "host");
        if (host.is(BlockTags.STONE_ORE_REPLACEABLES)) {
            return Optional.of(OreHostRock.STONE);
        }
        if (host.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return Optional.of(OreHostRock.DEEPSLATE);
        }
        return Optional.empty();
    }

    private static Optional<Block> lookupOwnedOreBlock(
        MaterialId material,
        OreHostRock hostRock
    ) {
        if (!Gt6ModernCore.MOD_ID.equals(material.value().namespace())) {
            return Optional.empty();
        }
        String orePath = switch (hostRock) {
            case STONE -> material.value().path() + "_ore";
            case DEEPSLATE -> "deepslate_" + material.value().path() + "_ore";
        };
        ResourceLocation blockId = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            orePath
        );
        return Optional.ofNullable(Gt6Blocks.oreBlocks().get(blockId)).map(
            java.util.function.Supplier::get
        );
    }
}
