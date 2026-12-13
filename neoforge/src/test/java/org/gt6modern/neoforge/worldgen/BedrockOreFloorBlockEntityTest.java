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
    void aWriteThatSilentlyDropsLeavesNoOrphanBlockEntity() {
        // Issue #372: outside the vertical bounds Level.setBlock returns true while
        // writing nothing, yet newBlockEntity has already run. Initializing that orphan
        // is what makes LevelChunk report a block state mismatch on every load.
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
        // The fixture deliberately leaves the orphan block entity behind, mirroring the
        // real level. The fix must refuse to initialize it and must not report placement;
        // without the state re-read this assertion fails because placeFloorBlock would
        // have returned true and initialized the orphan.
        assertNotNull(dropped.blockEntity(),
            "the fixture models the real orphan block entity");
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
                // Real WorldGenRegion behaviour outside the vertical bounds: the block
                // is NOT written, setBlock still reports true, and newBlockEntity has
                // already produced a block entity for the position. That orphan pair is
                // exactly what LevelChunk later reports as a block state mismatch.
                this.entity = new BedrockOreFloorBlockEntity(BlockPos.ZERO, state);
                return true;
            }
            this.state = state;
            refreshBlockEntity();
            return true;
        }

        @Override
        public BedrockOreFloorBlockEntity blockEntity() {
            return entity;
        }

        private void refreshBlockEntity() {
            entity = provideBlockEntity && Gt6Blocks.isBedrockOreFloor(state.getBlock())
                ? new BedrockOreFloorBlockEntity(BlockPos.ZERO, state)
                : null;
        }
    }
}