// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Run with /test on a normal-terrain QA server, never the flat GameTestServer. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class G02NaturalOreLifecycleGameTests {
    private record Marker(BlockPos pos, MaterialId material, StoneLayerIndicatorRockBlockEntity original) {}

    public void naturalMaterialMarkersSurviveRealChunkUnloadAndYieldExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        if (level.getChunkSource().getGenerator() instanceof FlatLevelSource) {
            throw new GameTestAssertException("Natural ore lifecycle requires normal terrain, not flat fixtures");
        }
        // Fixed audit window, untouched terrain. No setBlock, injected catalog,
        // manual feature.place or synthetic BlockEntity may create these rocks.
        var veinMaterials = StarterOverworldOreVeins.catalog().definitions().stream()
            .flatMap(vein -> vein.materials().distinctMaterials().stream())
            .collect(java.util.stream.Collectors.toSet());
        List<Marker> markers = new ArrayList<>();
        for (int x = 64; x <= 76 && markers.size() < 2; x++) {
            for (int z = 64; z <= 76 && markers.size() < 2; z++) {
                var chunk = level.getChunk(x, z);
                var expected = expectedLargeVeinMarkers(level, new ChunkPos(x, z));
                for (var entry : chunk.getBlockEntities().entrySet().stream()
                    .sorted(java.util.Map.Entry.comparingByKey()).toList()) {
                    if (entry.getValue() instanceof StoneLayerIndicatorRockBlockEntity rock
                        && rock.material().filter(veinMaterials::contains).isPresent()
                        && rock.material().equals(java.util.Optional.ofNullable(expected.get(entry.getKey())))) {
                        markers.add(new Marker(entry.getKey().immutable(), rock.material().orElseThrow(), rock));
                        if (markers.size() == 2) break;
                    }
                }
            }
        }
        if (markers.size() != 2) {
            throw new GameTestAssertException("Natural audit window supplied fewer than two material ore markers");
        }
        var chunks = markers.stream().map(marker -> new ChunkPos(marker.pos())).distinct().toList();
        chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        level.getChunkSource().save(true);
        helper.startSequence()
            .thenExecute(() -> chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false)))
            .thenIdle(200)
            .thenExecute(() -> {
                for (var marker : markers) {
                    if (level.hasChunkAt(marker.pos()))
                        throw new GameTestAssertException("Natural marker chunk did not really unload: " + marker.pos());
                }
                chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
            })
            .thenIdle(20)
            .thenExecute(() -> {
                try {
                    for (var marker : markers) {
                        if (!level.getBlockState(marker.pos()).is(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get())
                            || !(level.getBlockEntity(marker.pos()) instanceof StoneLayerIndicatorRockBlockEntity reloaded)
                            || reloaded == marker.original()
                            || !GameTestAssertions.present(reloaded.material(), "G02NaturalOreLifecycleGameTests.java:81: reloaded.material()").equals(marker.material())) {
                            throw new GameTestAssertException("Saved natural marker lost material at " + marker.pos());
                        }
                    }
                    var player = helper.makeMockPlayer(GameType.SURVIVAL);
                    var first = markers.getFirst();
                    var relative = first.pos().subtract(helper.absolutePos(BlockPos.ZERO));
                    var firstArea = new AABB(first.pos()).inflate(1.5);
                    level.getEntitiesOfClass(ItemEntity.class, firstArea).forEach(ItemEntity::discard);
                    helper.useBlock(relative, player);
                    helper.useBlock(relative, player);
                    level.destroyBlock(first.pos(), true, player);
                    ItemStack expected = MaterialFormStacks.create(first.material(), "rock_gt", 1);
                    int collected = 0;
                    for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                        var stack = player.getInventory().getItem(slot);
                        if (stack.isEmpty()) continue;
                        if (!ItemStack.isSameItemSameComponents(stack, expected))
                            throw new GameTestAssertException("Natural marker pickup returned wrong material");
                        collected += stack.getCount();
                    }
                    if (collected != 1 || !level.getBlockState(first.pos()).isAir()
                        || !level.getEntitiesOfClass(ItemEntity.class, firstArea).isEmpty())
                        throw new GameTestAssertException("Natural marker pickup duplicated or lost its rock");

                    var second = markers.get(1);
                    var area = new AABB(second.pos()).inflate(1.5);
                    level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                    var miner = FakePlayerFactory.getMinecraft(level);
                    miner.setGameMode(GameType.SURVIVAL);
                    miner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    if (!miner.gameMode.destroyBlock(second.pos()))
                        throw new GameTestAssertException("Player could not break reloaded natural marker");
                    miner.gameMode.destroyBlock(second.pos());
                    var drops = level.getEntitiesOfClass(ItemEntity.class, area);
                    var expectedDrop = MaterialFormStacks.create(second.material(), "rock_gt", 1);
                    if (drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum() != 1
                        || drops.stream().anyMatch(drop -> !ItemStack.isSameItemSameComponents(drop.getItem(), expectedDrop)))
                        throw new GameTestAssertException("Natural marker break duplicated or lost its material rock");
                } finally {
                    chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                }
                com.mojang.logging.LogUtils.getLogger().info(
                    "G02_NATURAL_LIFECYCLE_PASS seed={} window=64..76 first={} material={} second={} material={} "
                        + "unloaded=true reloadedDifferentInstances=true pickup=1 break=1",
                    level.getSeed(), markers.getFirst().pos(), markers.getFirst().material(),
                    markers.get(1).pos(), markers.get(1).material());
            })
            .thenSucceed();
    }

    private static java.util.Map<BlockPos, MaterialId> expectedLargeVeinMarkers(
        net.minecraft.server.level.ServerLevel level, ChunkPos chunk
    ) {
        // Correlate the naturally observed payload with the independently
        // unit-tested large-vein schedule, excluding unrelated layer markers.
        // This is only an observation filter: it never places either marker.
        var catalog = Gt6OreVeinCatalogs.find(Gt6OreVeinCatalogs.starterOverworldId()).orElseThrow();
        var location = WorldgenLocationAdapter.from(level,
            new BlockPos(chunk.getMinBlockX() + 8, level.getSeaLevel(), chunk.getMinBlockZ() + 8));
        int maximumSize = catalog.definitions().stream()
            .mapToInt(vein -> vein.horizontalSizeBlocks()).max().orElseThrow();
        java.util.Map<BlockPos, MaterialId> result = new java.util.HashMap<>();
        for (var region : org.gt6modern.core.worldgen.OreVeinRegion.candidatesIntersectingChunk(
            chunk.x, chunk.z, maximumSize, 3)) {
            var vein = org.gt6modern.core.worldgen.OreVeinPlacementPlanner.plan(level.getSeed(),
                WorldgenLocationAdapter.adapt(level.dimension().location()),
                WorldgenLocationAdapter.adapt(Gt6OreVeinCatalogs.starterOverworldId()), region,
                catalog, location, 3, level.getSharedSpawnPos().getX(), level.getSharedSpawnPos().getZ());
            if (vein.isEmpty()) continue;
            var plans = org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.plan(vein.get(), chunk.x, chunk.z,
                level.getMinBuildHeight(), level.getMaxBuildHeight(),
                new org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Surface() {
                    public org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Contact contact(int x, int y, int z) {
                        var pos = new BlockPos(x, y, z);
                        var state = level.getBlockState(pos);
                        if (!state.getFluidState().isEmpty())
                            return org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Contact.LIQUID;
                        if (!state.isSolidRender(level, pos))
                            return org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Contact.TRANSPARENT;
                        return LargeOreVeinIndicators.eligibleGround(state)
                            ? org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Contact.GROUND
                            : org.gt6modern.core.worldgen.OreVeinIndicatorPlanner.Contact.BLOCKED;
                    }
                    public boolean replaceable(int x, int y, int z) {
                        var state = level.getBlockState(new BlockPos(x, y, z));
                        return state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced()
                            || state.is(Gt6Blocks.SURFACE_ROCK.get())
                            || state.is(Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get()));
                    }
                });
            for (var plan : plans) plan.material().ifPresent(material ->
                result.putIfAbsent(new BlockPos(plan.x(), plan.y(), plan.z()), material));
        }
        return result;
    }

    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("ordinary")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("defaultBatch",
                "naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce", "gt6modern:" + "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
                net.minecraft.world.level.block.Rotation.NONE, 2400, 0L, true, true, 1, 1, false,
                new G02NaturalOreLifecycleGameTests()::naturalMaterialMarkersSurviveRealChunkUnloadAndYieldExactlyOnce));
    }
}
