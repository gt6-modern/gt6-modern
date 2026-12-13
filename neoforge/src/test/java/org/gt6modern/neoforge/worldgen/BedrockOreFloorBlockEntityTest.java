// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BedrockOreFloorBlockEntityTest {
    @Test
    void generatedFloorPairIsUnminableExplosionProofAndItemless() {
        assertEquals(2, Gt6Blocks.bedrockOreFloorBlocks().size());
        Gt6Blocks.bedrockOreFloorBlocks().forEach((id, blockSupplier) -> {
            var block = blockSupplier.get();
            assertEquals(-1.0F, block.defaultDestroyTime(), id.toString());
            assertTrue(block.getExplosionResistance() >= 3_600_000.0F, id.toString());
            assertSame(net.minecraft.world.item.Items.AIR, block.asItem(), id.toString());
        });
        assertEquals(
            Set.of(Gt6Blocks.BEDROCK_ORE_FLOOR.get(), Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get()),
            Gt6BlockEntities.BEDROCK_ORE_FLOOR.get().getValidBlocks()
        );
    }

    @Test
    void hostPredicateAcceptsBedrockAndSiblingFloorKindsOnly() {
        assertTrue(Gt6BedrockOreFeature.isFloorHost(Blocks.BEDROCK.defaultBlockState()));
        assertTrue(Gt6BedrockOreFeature.isFloorHost(
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState()
        ));
        assertTrue(Gt6BedrockOreFeature.isFloorHost(
            Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get().defaultBlockState()
        ));
        assertFalse(Gt6BedrockOreFeature.isFloorHost(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void atomicPlacementInitializesWinnerAndAllowsSiblingOverwrite() {
        BedrockOreDefinition first = OverworldBedrockOres.catalog().definitions().getFirst();
        BedrockOreDefinition second = NetherBedrockOres.catalog().definitions().getLast();
        FloorAccess access = new FloorAccess(Blocks.BEDROCK.defaultBlockState(), true);

        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            first
        ));
        assertEquals(first.primaryMaterial(), access.blockEntity().state().material());

        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get().defaultBlockState(),
            second
        ));
        assertTrue(access.blockState().is(Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get()));
        assertEquals(second.primaryMaterial(), access.blockEntity().state().material());
    }

    @Test
    void rejectedHostAndMissingBlockEntityAreMutationSensitive() {
        BedrockOreDefinition selected = OverworldBedrockOres.catalog()
            .definitions().getFirst();
        FloorAccess stone = new FloorAccess(Blocks.STONE.defaultBlockState(), true);
        assertFalse(Gt6BedrockOreFeature.placeFloorBlock(
            stone,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            selected
        ));
        assertTrue(stone.blockState().is(Blocks.STONE));

        FloorAccess missing = new FloorAccess(Blocks.BEDROCK.defaultBlockState(), false);
        assertFalse(Gt6BedrockOreFeature.placeFloorBlock(
            missing,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            selected
        ));
        assertTrue(missing.blockState().is(Blocks.BEDROCK));
    }

    @Test
    void cachedBlockEntityIsResynchronizedAcrossSiblingKindReplacement() {
        BedrockOreDefinition first = OverworldBedrockOres.catalog().definitions().getFirst();
        BedrockOreDefinition second = NetherBedrockOres.catalog().definitions().getLast();
        CachingFloorAccess access = new CachingFloorAccess(Blocks.BEDROCK.defaultBlockState());

        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            first
        ));
        BedrockOreFloorBlockEntity cached = access.blockEntity();
        assertNotNull(cached);
        assertEquals(first.primaryMaterial(), cached.state().material());
        assertSame(access.blockState(), cached.getBlockState());

        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get().defaultBlockState(),
            second
        ));
        assertSame(cached, access.blockEntity());
        assertTrue(access.blockState().is(Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get()));
        assertSame(access.blockState(), cached.getBlockState());
        assertEquals(second.primaryMaterial(), cached.state().material());

        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            first
        ));
        assertSame(cached, access.blockEntity());
        assertSame(access.blockState(), cached.getBlockState());
        assertEquals(first.primaryMaterial(), cached.state().material());
    }

    @Test
    void cachedBlockEntitySameKindOverwriteAndMissingEntityRollbackRemainAtomic() {
        BedrockOreDefinition first = OverworldBedrockOres.catalog().definitions().getFirst();
        BedrockOreDefinition second = NetherBedrockOres.catalog().definitions().getLast();

        CachingFloorAccess overwrite = new CachingFloorAccess(Blocks.BEDROCK.defaultBlockState());
        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            overwrite,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            first
        ));
        BedrockOreFloorBlockEntity cached = overwrite.blockEntity();
        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            overwrite,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            second
        ));
        assertSame(cached, overwrite.blockEntity());
        assertSame(overwrite.blockState(), cached.getBlockState());
        assertEquals(second.primaryMaterial(), cached.state().material());
        assertTrue(overwrite.blockState().is(Gt6Blocks.BEDROCK_ORE_FLOOR.get()));

        FloorAccess missing = new FloorAccess(Blocks.BEDROCK.defaultBlockState(), false);
        assertFalse(Gt6BedrockOreFeature.placeFloorBlock(
            missing,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            first
        ));
        assertTrue(missing.blockState().is(Blocks.BEDROCK));
    }

    @Test
    void persistedMaterialRoundTripsAndCannotBeRetargetedByUntrustedData() {
        BedrockOreDefinition own = OverworldBedrockOres.catalog().definitions().getFirst();
        BedrockOreDefinition other = NetherBedrockOres.catalog().definitions().getLast();
        BedrockOreFloorBlockEntity entity = new BedrockOreFloorBlockEntity(
            BlockPos.ZERO,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState()
        );
        entity.initialize(own);
        CompoundTag saved = entity.savePersistentData(null);
        BedrockOreFloorBlockEntity loaded = new BedrockOreFloorBlockEntity(
            BlockPos.ZERO,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState()
        );
        loaded.loadPersistentData(saved, null);
        assertEquals(own.primaryMaterial(), loaded.state().material());

        for (CompoundTag mutation : Set.of(
                floorTag(2, own.primaryMaterial().toString()),
                floorTag(1, "gt6modern:not_in_bedrock_catalog"),
                floorTag(1, other.primaryMaterial().toString()),
                new CompoundTag())) {
            entity.loadPersistentData(mutation, null);
            assertEquals(own.primaryMaterial(), entity.state().material());
        }
    }

    @Test
    void generatedResourcesExistWithoutItemOrLootSurface() throws Exception {
        for (String path : Set.of("bedrock_ore", "bedrock_small_ore")) {
            try (var blockstate = getClass().getClassLoader().getResourceAsStream(
                    "assets/gt6modern/blockstates/" + path + ".json")) {
                assertNotNull(blockstate, path);
                assertEquals(
                    "gt6modern:block/" + path,
                    JsonParser.parseString(new String(
                        blockstate.readAllBytes(), StandardCharsets.UTF_8
                    )).getAsJsonObject().getAsJsonObject("variants")
                        .getAsJsonObject("").get("model").getAsString()
                );
            }
            try (var model = getClass().getClassLoader().getResourceAsStream(
                    "assets/gt6modern/models/block/" + path + ".json")) {
                assertNotNull(model, path);
                assertEquals(
                    "minecraft:block/bedrock",
                    JsonParser.parseString(new String(
                        model.readAllBytes(), StandardCharsets.UTF_8
                    )).getAsJsonObject().getAsJsonObject("textures")
                        .get("all").getAsString()
                );
            }
            assertNull(getClass().getClassLoader().getResource(
                "assets/gt6modern/models/item/" + path + ".json"
            ));
            assertNull(getClass().getClassLoader().getResource(
                "data/gt6modern/loot_table/blocks/" + path + ".json"
            ));
        }
    }

    private static CompoundTag floorTag(int schema, String material) {
        CompoundTag data = new CompoundTag();
        data.putInt("schema", schema);
        data.putString("material", material);
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_bedrock_ore_floor", data);
        return root;
    }

    /**
     * Models WorldGenRegion / ProtoChunk behaviour: the BlockEntity instance
     * survives a sibling floor-kind replacement, so its recorded block state
     * goes stale until the feature resynchronizes it against the actual state.
     */
    private static final class CachingFloorAccess
        implements Gt6BedrockOreFeature.FloorWorldAccess {
        private BlockState state;
        private BedrockOreFloorBlockEntity entity;

        private CachingFloorAccess(BlockState state) {
            this.state = state;
            refresh();
        }

        @Override
        public BlockState blockState() {
            return state;
        }

        @Override
        public boolean setBlock(BlockState state) {
            this.state = state;
            refresh();
            return true;
        }

        @Override
        public BedrockOreFloorBlockEntity blockEntity() {
            return entity;
        }

        @Override
        public void removeBlockEntity() {
            this.entity = null;
        }

        private void refresh() {
            if (!Gt6Blocks.isBedrockOreFloor(state.getBlock())) {
                entity = null;
                return;
            }
            if (entity == null) {
                entity = new BedrockOreFloorBlockEntity(BlockPos.ZERO, state);
            }
        }
    }


    @Test
    void aSilentlyDroppedWriteIsRejectedAndNeverInitializesTheGhostBlockEntity() {
        // Issue #372: outside the chunk's stored height Level.setBlock returns true while
        // writing nothing, but newBlockEntity has already produced a block entity. That
        // ghost must never be initialized, or LevelChunk reports a state mismatch on
        // every load and the bedrock drill keeps seeing an ore that is not there.
        BedrockOreDefinition selected = OverworldBedrockOres.catalog()
            .definitions().getFirst();
        FloorAccess dropped = FloorAccess.silentlyDroppingWrites(
            Blocks.BEDROCK.defaultBlockState());

        assertFalse(Gt6BedrockOreFeature.placeFloorBlock(
            dropped,
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(),
            selected
        ), "a dropped write must not be reported as placed");
        assertTrue(dropped.blockState().is(Blocks.BEDROCK),
            "the host block is untouched when the write is dropped");
        // The fixture keeps a ghost BE alive on purpose: the invariant is that its
        // payload is never written, not that the object disappears.
        assertNull(dropped.blockEntity(),
            "the ghost block entity must be removed, not just left uninitialized");
    }

    @Test
    void aSilentlyDroppedSiblingOverwriteKeepsTheOriginalMaterial() {
        BedrockOreDefinition first = OverworldBedrockOres.catalog().definitions().getFirst();
        BedrockOreDefinition second = NetherBedrockOres.catalog().definitions().getLast();
        // Host already carries a floor payload, then a write of the other floor kind is
        // dropped: the sibling's material must survive instead of being replaced.
        FloorAccess access = FloorAccess.silentlyDroppingWrites(
            Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState());
        assertTrue(Gt6BedrockOreFeature.placeFloorBlock(
            access, Gt6Blocks.BEDROCK_ORE_FLOOR.get().defaultBlockState(), first));

        assertFalse(Gt6BedrockOreFeature.placeFloorBlock(
            access,
            Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get().defaultBlockState(),
            second
        ), "a dropped overwrite must be rejected");
        assertEquals(first.primaryMaterial(), access.blockEntity().state().material(),
            "the original sibling material survives a dropped overwrite");
    }

    // NOTE (issue #372): the placement path's ACCESSOR CHOICE is not covered end to end.
    // The tests above drive isWithinChunkHeight with accessors this test builds itself, so
    // they stay green if production regresses to `height = level` (verified by mutation).
    // Driving place() needs a FeaturePlaceContext and a WorldGenLevel double; this module has
    // no mocking framework and Mockito is not in the offline dependency cache, so the single
    // call site is covered by code review only. Do not add an accessor-identity assertion: it
    // would compare fixtures the test itself built and prove nothing.

    @Test
    void placementRejectsAYOutsideTheTargetChunkEvenWhenTheLevelAllowsIt() {
        // The reported failure: the level reports a floor anchor that the backing chunk
        // cannot store. A guard derived from the level alone is tautological there, so the
        // check must consult the target chunk's generation bounds. 10/0 and 5/0 are the
        // narrow chunk bounds used here; the level claims a much wider range.
        LevelHeightAccessor levelBounds = bounds(-64, 384);
        LevelHeightAccessor chunkBounds = bounds(0, 10);

        assertTrue(Gt6BedrockOreFeature.isWithinChunkHeight(levelBounds, -64),
            "the level itself accepts y=-64");
        assertFalse(Gt6BedrockOreFeature.isWithinChunkHeight(chunkBounds, -64),
            "the target chunk must reject y=-64 even though the level accepts it");
        assertTrue(Gt6BedrockOreFeature.isWithinChunkHeight(chunkBounds, 0),
            "the chunk's own floor anchor is inside its bounds");

        LevelHeightAccessor narrower = bounds(5, 5);
        assertFalse(Gt6BedrockOreFeature.isWithinChunkHeight(narrower, 4),
            "one below the chunk minimum is rejected");
        assertTrue(Gt6BedrockOreFeature.isWithinChunkHeight(narrower, 5),
            "the chunk minimum is accepted");
        assertFalse(Gt6BedrockOreFeature.isWithinChunkHeight(narrower, 10),
            "one above the chunk maximum is rejected");
        assertTrue(Gt6BedrockOreFeature.isWithinChunkHeight(narrower, 9),
            "the chunk maximum is accepted");
    }

    /** Minimal height accessor, so two different bounds can be compared in one test. */
    private static LevelHeightAccessor bounds(int minBuildHeight, int height) {
        return new LevelHeightAccessor() {
            @Override
            public int getHeight() {
                return height;
            }

            @Override
            public int getMinBuildHeight() {
                return minBuildHeight;
            }
        };
    }
    private static final class FloorAccess implements Gt6BedrockOreFeature.FloorWorldAccess {
        private BlockState state;
        private final boolean provideBlockEntity;
        /** When true, setBlock() reports success but leaves the block unchanged. */
        private final boolean silentlyDropsWrites;
        private BedrockOreFloorBlockEntity entity;

        private FloorAccess(BlockState state, boolean provideBlockEntity) {
            this(state, provideBlockEntity, false);
        }

        private FloorAccess(
                BlockState state, boolean provideBlockEntity, boolean silentlyDropsWrites) {
            this.state = state;
            this.provideBlockEntity = provideBlockEntity;
            this.silentlyDropsWrites = silentlyDropsWrites;
            refreshBlockEntity();
        }

        /** Models a write outside the world's vertical bounds: true, but nothing changes. */
        private static FloorAccess silentlyDroppingWrites(BlockState state) {
            return new FloorAccess(state, true, true);
        }

        @Override
        public BlockState blockState() {
            return state;
        }

        @Override
        public boolean setBlock(BlockState state) {
            if (silentlyDropsWrites) {
                // Real WorldGenRegion behaviour outside the vertical bounds: the block is
                // NOT written (this.state stays the host) yet setBlock reports true, and
                // newBlockEntity has already produced a payload-less block entity for the
                // requested floor kind. That orphan pair is what LevelChunk later reports
                // as a block state mismatch.
                // A rollback write targets the original host (vanilla bedrock), which cannot
                // carry a floor block entity at all; only a floor-kind target can produce the
                // payload-less ghost that the real newBlockEntity would have created.
                if (Gt6Blocks.isBedrockOreFloor(state.getBlock())) {
                    this.entity = uninitializedFloorEntity(state);
                }
                return true;
            }
            this.state = state;
            refreshBlockEntity();
            return true;
        }

        /** A fresh floor BE whose payload was never written (state() == null). */
        private static BedrockOreFloorBlockEntity uninitializedFloorEntity(BlockState floorKind) {
            return new BedrockOreFloorBlockEntity(BlockPos.ZERO, floorKind);
        }

        @Override
        public BedrockOreFloorBlockEntity blockEntity() {
            return entity;
        }

        private void refreshBlockEntity() {
            // BlockEntity's constructor validates that the state's block carries this
            // block-entity type, so a non-floor host must not produce one at all.
            entity = provideBlockEntity && Gt6Blocks.isBedrockOreFloor(state.getBlock())
                ? uninitializedFloorEntity(state)
                : null;
        }

        @Override
        public void removeBlockEntity() {
            this.entity = null;
        }
    }
}