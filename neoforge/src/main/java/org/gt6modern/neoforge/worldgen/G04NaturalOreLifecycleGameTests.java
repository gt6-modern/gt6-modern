// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** One observed natural sample; the separate carrier test covers all 5160 registered IDs. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class G04NaturalOreLifecycleGameTests {
    public void naturalLayerOreSurvivesRealUnloadAndCanBeSurvivalMinedExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        if (level.getChunkSource().getGenerator() instanceof FlatLevelSource) {
            throw new GameTestAssertException("Natural layer lifecycle requires normal terrain, not flat fixtures");
        }
        // Read only naturally populated chunks in the fixed audit window. The
        // fixture never writes a host, injects a carrier or directly invokes a feature.
        var layerOreIds = Gt6Blocks.stoneLayerOreBlocks().keySet();
        BlockPos observed = null;
        search:
        for (int chunkX = 64; chunkX <= 76; chunkX++) {
            for (int chunkZ = 64; chunkZ <= 76; chunkZ++) {
                var chunk = level.getChunk(chunkX, chunkZ);
                var cursor = new BlockPos.MutableBlockPos();
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            cursor.set(chunkX * 16 + x, y, chunkZ * 16 + z);
                            var id = BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(cursor).getBlock());
                            if (layerOreIds.contains(id)) {
                                observed = cursor.immutable();
                                break search;
                            }
                        }
                    }
                }
            }
        }
        if (observed == null) {
            throw new GameTestAssertException("Natural audit window supplied no layer-owned ore carrier");
        }
        final BlockPos pos = observed;
        var expectedState = level.getBlockState(pos);
        var expectedId = BuiltInRegistries.BLOCK.getKey(expectedState.getBlock());
        var originalChunk = level.getChunkAt(pos);
        var chunkPos = new ChunkPos(pos);
        level.setChunkForced(chunkPos.x, chunkPos.z, true);
        level.getChunkSource().save(true);
        helper.startSequence()
            .thenExecute(() -> level.setChunkForced(chunkPos.x, chunkPos.z, false))
            .thenIdle(200)
            .thenExecute(() -> {
                if (level.hasChunkAt(pos)) {
                    throw new GameTestAssertException("Natural layer ore chunk did not really unload: " + pos);
                }
                level.setChunkForced(chunkPos.x, chunkPos.z, true);
            })
            .thenIdle(20)
            .thenExecute(() -> {
                var player = FakePlayerFactory.getMinecraft(level);
                var area = new AABB(pos).inflate(1.5);
                try {
                    if (level.getChunkAt(pos) == originalChunk
                        || !level.getBlockState(pos).equals(expectedState)) {
                        throw new GameTestAssertException("Reload changed natural layer carrier " + expectedId
                            + " at " + pos + " or did not create a new chunk instance");
                    }
                    level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                    player.setGameMode(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                    if (!player.gameMode.destroyBlock(pos) || !level.getBlockState(pos).isAir()) {
                        throw new GameTestAssertException("Player could not mine reloaded natural ore " + expectedId);
                    }
                    // A second request must not yield another item from the same natural block.
                    player.gameMode.destroyBlock(pos);
                    var drops = level.getEntitiesOfClass(ItemEntity.class, area);
                    int count = drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum();
                    if (count != 1 || drops.stream().anyMatch(drop ->
                            !drop.getItem().is(expectedState.getBlock().asItem()))) {
                        throw new GameTestAssertException("Natural ore mining lost/duplicated/changed "
                            + expectedId + ": item count=" + count);
                    }
                    com.mojang.logging.LogUtils.getLogger().info(
                        "G04_NATURAL_LIFECYCLE_PASS seed={} window=64..76 pos={} carrier={} "
                            + "unloaded=true reloadedDifferentChunk=true survivalDrop=1 repeatedDrop=0",
                        level.getSeed(), pos, expectedId);
                } finally {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                    level.setChunkForced(chunkPos.x, chunkPos.z, false);
                }
            })
            .thenSucceed();
    }

    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("ordinary")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("defaultBatch",
                "naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce", "gt6modern:" + "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
                net.minecraft.world.level.block.Rotation.NONE, 2400, 0L, true, true, 1, 1, false,
                new G04NaturalOreLifecycleGameTests()::naturalLayerOreSurvivesRealUnloadAndCanBeSurvivalMinedExactlyOnce));
    }
}
