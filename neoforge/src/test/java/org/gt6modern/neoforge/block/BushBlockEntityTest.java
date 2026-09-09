// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.BushGrowthState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** NeoForge state/persistence/authority lock for legacy bush 32759. */
class BushBlockEntityTest {
    @Test
    void existingBushIdentityOwnsFourStagesAndItsBlockEntity() {
        BushBlock bush = Gt6Blocks.bushBlock();

        assertSame(bush, Gt6Blocks.decorBlock(
            org.gt6modern.core.worldgen.OverworldSurfacePlants.Kind.BUSH.blockId()
        ));
        assertEquals(0, bush.defaultBlockState().getValue(BushBlock.AGE));
        assertEquals(3, bush.matureState().getValue(BushBlock.AGE));
        assertEquals(Set.of(bush), Gt6BlockEntities.BUSH.get().getValidBlocks());
    }

    @Test
    void generatedBlockstateMapsAllAgesIdentitiesAndParentFaces() throws Exception {
        try (var input = getClass().getClassLoader().getResourceAsStream(
                "assets/gt6modern/blockstates/bush.json")) {
            var variants = JsonParser.parseString(
                new String(java.util.Objects.requireNonNull(input).readAllBytes())
            ).getAsJsonObject().getAsJsonObject("variants");
            var expected = new java.util.TreeSet<String>();
            for (int age = 0; age < 4; age++) for (boolean attached : new boolean[] {false, true}) {
                for (String berry : new String[] {"empty", "string", "blueberry", "candleberry", "cranberry",
                        "currants_black", "currants_white", "currants_red", "blackberry", "raspberry"}) {
                    for (String facing : new String[] {"down", "up", "north", "south", "west", "east"}) {
                        String key = "age=" + age + ",attached=" + attached + ",berry=" + berry + ",facing=" + facing;
                        expected.add(key);
                        assertEquals("gt6modern:block/tree/bush_" + berry + "_" + age + "_" + (attached ? facing : "core"),
                            variants.getAsJsonObject(key).get("model").getAsString(), key);
                    }
                }
            }
            assertEquals(480, expected.size());
            assertEquals(expected, variants.keySet());
        }
    }

    @Test
    void harvestResetsEntityBeforeVisibleStateAndCannotDuplicateOrConsumeExtraRng() {
        BushBlock bush = Gt6Blocks.bushBlock();
        BushBlockEntity entity = new BushBlockEntity(BlockPos.ZERO, bush.defaultBlockState());
        AtomicInteger rolls = new AtomicInteger();
        AtomicInteger visibleCommits = new AtomicInteger();

        var first = entity.harvest(
            bush.matureState(),
            () -> rolls.getAndIncrement(),
            resetState -> {
                assertEquals(BushGrowthState.immature(), entity.growthState());
                assertEquals(0, resetState.getValue(BushBlock.AGE));
                visibleCommits.incrementAndGet();
                return true;
            }
        );
        var duplicate = entity.harvest(
            bush.defaultBlockState(),
            () -> rolls.getAndIncrement(),
            resetState -> {
                visibleCommits.incrementAndGet();
                return true;
            }
        );

        assertTrue(first.harvested());
        assertEquals(1, first.berryCount());
        assertEquals(BushGrowthState.immature(), entity.growthState());
        assertFalse(duplicate.harvested());
        assertEquals(0, duplicate.berryCount());
        assertEquals(1, rolls.get());
        assertEquals(1, visibleCommits.get());
    }

    @Test
    void rejectedVisibleResetRollsBackMaturityAndProducesNoReward() {
        BushBlock bush = Gt6Blocks.bushBlock();
        BushBlockEntity entity = new BushBlockEntity(BlockPos.ZERO, bush.matureState());
        AtomicInteger rolls = new AtomicInteger();

        var rejected = entity.harvest(
            bush.matureState(), () -> rolls.getAndIncrement(), resetState -> false
        );

        assertFalse(rejected.harvested());
        assertEquals(0, rejected.berryCount());
        assertEquals(BushGrowthState.mature(), entity.growthState());

        var retry = entity.harvest(
            bush.matureState(), () -> rolls.getAndIncrement(), resetState -> true
        );
        assertTrue(retry.harvested());
        assertEquals(2, retry.berryCount());
        assertEquals(BushGrowthState.immature(), entity.growthState());
        assertEquals(2, rolls.get());
    }

    @Test
    void persistentStageAndSubStageRoundTripAndMalformedLoadIsAtomic() {
        BushBlock bush = Gt6Blocks.bushBlock();
        BushBlockEntity source = new BushBlockEntity(BlockPos.ZERO, bush.defaultBlockState());
        source.loadPersistentData(bushTag(1, 2, 173), null);
        assertEquals(new BushGrowthState(2, 173), source.growthState());

        CompoundTag saved = source.savePersistentData(null);
        BushBlockEntity restored = new BushBlockEntity(BlockPos.ZERO, bush.defaultBlockState());
        restored.loadPersistentData(saved, null);
        assertEquals(new BushGrowthState(2, 173), restored.growthState());

        for (CompoundTag malformed : java.util.List.of(
            bushTag(2, 3, 0), bushTag(1, 4, 0), bushTag(1, 2, 256), new CompoundTag()
        )) {
            restored.loadPersistentData(malformed, null);
            assertEquals(new BushGrowthState(2, 173), restored.growthState());
        }
    }

    @Test
    void tickerCadenceAndAuthorityAreServerOnly() {
        assertTrue(BushBlock.serverAuthority(false));
        assertFalse(BushBlock.serverAuthority(true));
        assertTrue(BushBlockEntity.tickDue(0));
        assertFalse(BushBlockEntity.tickDue(127));
        assertTrue(BushBlockEntity.tickDue(128));
    }

    @Test
    void productionGrowthAdapterAdvancesThePersistedSubStageAtTheLegacyBoundary() {
        assertEquals(1, BushBlockEntity.growthSpeed(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertEquals(1, BushBlockEntity.growthSpeed(Blocks.DIRT.defaultBlockState()));
        assertEquals(1, BushBlockEntity.growthSpeed(Blocks.FARMLAND.defaultBlockState()));
        assertEquals(0, BushBlockEntity.growthSpeed(Blocks.STONE.defaultBlockState()));
        BushGrowthState next = BushBlockEntity.nextGrowthState(
            new BushGrowthState(0, 255), 1, true, false, 0
        );
        assertEquals(new BushGrowthState(1, 0), next);
        assertEquals(
            new BushGrowthState(0, 255),
            BushBlockEntity.nextGrowthState(
                new BushGrowthState(0, 255), 1, false, false, 9
            )
        );
    }

    @Test
    void platformAdapterSamplesLightAtPlusTwoAndUsesGlobalRainHeightGate() {
        BlockPos bush = new BlockPos(7, 40, -3);
        assertEquals(new BlockPos(7, 42, -3), BushBlockEntity.rainAndLightSample(bush));
        assertTrue(BushBlockEntity.rainReachesSample(true, 42, 42));
        assertTrue(BushBlockEntity.rainReachesSample(true, 41, 42));
        assertFalse(BushBlockEntity.rainReachesSample(true, 43, 42));
        assertFalse(BushBlockEntity.rainReachesSample(false, 41, 42));
    }

    private static CompoundTag bushTag(int schema, int stage, int progress) {
        CompoundTag data = new CompoundTag();
        data.putInt("schema", schema);
        data.putInt("stage", stage);
        data.putInt("progress", progress);
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_bush", data);
        return root;
    }
}
