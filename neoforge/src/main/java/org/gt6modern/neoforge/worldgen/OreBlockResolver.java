// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
    private final OwnedOreLookup smallOreLookup;

    public OreBlockResolver(OwnedOreLookup ownedOreLookup) {
        this(ownedOreLookup, OreBlockResolver::lookupSmallOreBlock);
    }

    public OreBlockResolver(OwnedOreLookup ownedOreLookup, OwnedOreLookup smallOreLookup) {
        this.ownedOreLookup = Objects.requireNonNull(ownedOreLookup, "ownedOreLookup");
        this.smallOreLookup = Objects.requireNonNull(smallOreLookup, "smallOreLookup");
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

    /**
     * T127G task 6 (D092): host-aware lookup for the legacy small-ore block
     * family ({@code WD.setSmallOre} / {@code BlocksGT.oreSmall},
     * Loader_Ores.java L69) — {@code small_<m>_ore} /
     * {@code deepslate_small_<m>_ore}.
     */
    public Optional<BlockState> resolveSmall(MaterialId material, OreHostRock hostRock) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(hostRock, "hostRock");
        return smallOreLookup.find(material, hostRock).map(Block::defaultBlockState);
    }

    public Optional<BlockState> resolveSmall(MaterialId material, BlockState host) {
        Objects.requireNonNull(host, "host");
        return classifyHost(host).flatMap(hostRock -> resolveSmall(material, hostRock));
    }

    public static Optional<OreHostRock> classifyHost(BlockState host) {
        Objects.requireNonNull(host, "host");
        // D099: legacy Loader_Ores/WD.setSmallOre binds this lane to exact
        // vanilla netherrack. Do not widen to basalt, blackstone or a tag.
        if (host.is(Blocks.NETHERRACK)) {
            return Optional.of(OreHostRock.NETHERRACK);
        }
        // WD.setSmallOre L774-L775 and Loader_Ores L102/L106 use the exact
        // vanilla gravel and sand metadata-zero hosts. Do not widen either
        // lane to tags, red sand or sandstone.
        if (host.is(Blocks.GRAVEL)) {
            return Optional.of(OreHostRock.GRAVEL);
        }
        if (host.is(Blocks.SAND)) {
            return Optional.of(OreHostRock.SAND);
        }
        if (host.is(BlockTags.STONE_ORE_REPLACEABLES)) {
            return Optional.of(OreHostRock.STONE);
        }
        if (host.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return Optional.of(OreHostRock.DEEPSLATE);
        }
        // T127G-W-END (D122; renumbers the void predeclared D103): the
        // legacy WD.setOre/setSmallOre endstone lane binds to exact vanilla
        // end stone (never a broad tag), mirroring the D099 netherrack
        // stance.
        if (host.is(Blocks.END_STONE)) {
            return Optional.of(OreHostRock.END_STONE);
        }
        return Optional.empty();
    }

    private static Optional<Block> lookupOwnedOreBlock(
        MaterialId material,
        OreHostRock hostRock
    ) {
        // T127G-W-I2 (D100): the Nether bedrock-ore catalog primaries now
        // carry normal netherrack-hosted ores (the legacy
        // BlocksGT.oreNetherrack lane), so this host resolves like the
        // others; absent materials still fall through to Optional.empty.
        return lookupOreBlock(material, hostRock, "");
    }

    private static Optional<Block> lookupSmallOreBlock(
        MaterialId material,
        OreHostRock hostRock
    ) {
        return lookupOreBlock(material, hostRock, "small_");
    }

    private static Optional<Block> lookupOreBlock(
        MaterialId material,
        OreHostRock hostRock,
        String prefix
    ) {
        if (!Gt6ModernCore.MOD_ID.equals(material.value().namespace())) {
            return Optional.empty();
        }
        String orePath = switch (hostRock) {
            case STONE -> prefix + material.value().path() + "_ore";
            case DEEPSLATE -> "deepslate_" + prefix + material.value().path() + "_ore";
            case GRAVEL -> "gravel_" + prefix + material.value().path() + "_ore";
            case SAND -> "sand_" + prefix + material.value().path() + "_ore";
            case NETHERRACK -> "netherrack_" + prefix + material.value().path() + "_ore";
            case END_STONE -> "end_stone_" + prefix + material.value().path() + "_ore";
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
