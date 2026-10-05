// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.OreVeinDefinition;
import org.gt6modern.core.worldgen.OreVeinHeightRange;
import org.gt6modern.core.worldgen.OreVeinId;
import org.gt6modern.core.worldgen.OreVeinMaterials;
import org.gt6modern.core.worldgen.WorldgenPlacementScope;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Isolated full-chunk fixture: run this batch separately from small-template tests. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class G02OreVeinGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "g02_ore_vein_full_chunk")
    public void largeVeinPlacesDiscoverableIndicatorOnAcceptedRockGround(GameTestHelper helper) {
        var level = helper.getLevel();
        ChunkPos chunk = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        int baseY = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
        MaterialId copper = MaterialId.gt6Modern("copper");
        OreVeinCatalog catalog = new OreVeinCatalog(List.of(new OreVeinDefinition(
            OreVeinId.gt6Modern("g02_fixture"), true,
            new OreVeinHeightRange(baseY, baseY + 6),
            1, 256, 1, 0, true,
            OreVeinMaterials.of(copper, copper, copper, copper),
            WorldgenPlacementScope.dimensions(Set.of(
                WorldgenLocationAdapter.adapt(level.dimension().location())
            ))
        )));
        // Legacy WorldgenOresLarge L97-105: 1..3 attempts, all positions in
        // this chunk find opaque rock at base+9, inside [base-10,base+25].
        // Thus at least one marker is guaranteed, independently of the seed.
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                for (int y = baseY - 1; y <= baseY + 26; y++) {
                    level.setBlock(new BlockPos(x, y, z),
                        (y <= baseY + 9 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                }
            }
        }
        Gt6LargeOreVeinFeature feature = new Gt6LargeOreVeinFeature(
            ignored -> Optional.of(catalog), OreBlockResolver.createDefault());
        boolean placed = feature.place(new FeaturePlaceContext<>(
            Optional.empty(), level, level.getChunkSource().getGenerator(),
            RandomSource.create(1977L), new BlockPos(chunk.getMinBlockX(), baseY, chunk.getMinBlockZ()),
            new Gt6OreVeinFeatureConfiguration(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "g02_fixture"), 1)
        ));
        if (!placed) {
            throw new GameTestAssertException("Fixture must generate real copper ore before indicator assertion");
        }
        int markers = 0;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                var markerState = level.getBlockState(new BlockPos(x, baseY + 10, z));
                if (markerState.is(Gt6Blocks.SURFACE_ROCK.get())
                    || markerState.is(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get())) {
                    markers++;
                }
            }
        }
        if (markers == 0) {
            throw new GameTestAssertException(
                "Enabled large vein generated ore but no discoverable indicator on accepted rock ground");
        }
        helper.succeed();
    }
}
