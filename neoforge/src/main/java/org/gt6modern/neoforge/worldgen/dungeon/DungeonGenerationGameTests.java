// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.dungeon.DungeonGenerationPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonLayout;
import org.gt6modern.core.worldgen.dungeon.DungeonLootTables;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog.RoomKind;
import org.gt6modern.neoforge.block.DungeonSafeBlockEntity;
import org.gt6modern.neoforge.item.DungeonKeyItem;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B00 native regression suite. Run this batch separately from small-template
 * suites: every case writes the single full current chunk 0..15 at Y17..28.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class DungeonGenerationGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final long SEED = 602214076000L;
    private static final int BASE_Y = 20;
    private static final int MIN_Y = 17;
    private static final int MAX_Y = 28;
    private static final int SEARCH = 1100;

    @GameTest(template = EMPTY_TEMPLATE, batch = "b00_dungeon_full_chunk", timeoutTicks = 200)
    public void b00DungeonFullChunkAssertions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int cx = origin.getX() >> 4;
        int cz = origin.getZ() >> 4;

        int[] anchor = findAnchor(helper, cx, cz);
        List<DungeonGenerationPlan.Room> occupied = occupiedRooms(anchor[0], anchor[1]);
        checkCoverage(helper, level, cx, cz, anchor, occupied);
        checkReplay(helper, level, cx, cz, anchor, occupied);
        checkBarracksSlot27(helper, level, cx, cz, anchor[0], anchor[1]);
        checkMissingEntityDraws(helper, level, cx, cz, anchor[0], anchor[1]);
        checkDeferredLoot(helper, level, cx, cz);
        checkBedrockPredicate(helper, level);
        checkPublicPlaceIntegration(helper, level, anchor[0], anchor[1]);
        helper.succeed();
    }

    private int[] findAnchor(GameTestHelper helper, int cx, int cz) {
        for (int dx = -SEARCH; dx <= SEARCH; dx++) {
            for (int dz = -SEARCH; dz <= SEARCH; dz++) {
                int ax = dx;
                int az = dz;
                if (DungeonGenerationPlan.hasDungeonAt(SEED, ax, az)) {
                    return new int[]{ax, az};
                }
            }
        }
        helper.fail("finite search must find an eligible anchor for seed " + SEED);
        return new int[]{0, 0};
    }

    private static List<DungeonGenerationPlan.Room> occupiedRooms(int anchorX, int anchorZ) {
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchorX, anchorZ);
        List<DungeonGenerationPlan.Room> rooms = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                DungeonGenerationPlan.Room room = plan.roomAt(anchorX + dx, anchorZ + dz);
                if (room != null) rooms.add(room);
            }
        }
        return rooms;
    }

    private void checkCoverage(GameTestHelper helper, ServerLevel level, int cx, int cz,
        int[] anchor, List<DungeonGenerationPlan.Room> occupied) {
        helper.assertTrue(!occupied.isEmpty(), "the plan must occupy at least one cell");
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchor[0], anchor[1]);
        for (DungeonGenerationPlan.Room room : occupied) {
            Fixture fx = new Fixture(level, cx, cz);
            fx.clear();
            fx.resetCount();
            Gt6DungeonFeature.placeRoom(fx.proxy, cx, cz, plan, room);
            helper.assertTrue(fx.count() > 0, "placeRoom wrote 0 blocks for " + room.kind());
        }
    }

    private void checkReplay(GameTestHelper helper, ServerLevel level, int cx, int cz,
        int[] anchor, List<DungeonGenerationPlan.Room> occupied) {
        List<DungeonGenerationPlan.Room> descriptors = new ArrayList<>(occupied);
        long base = 0x5eedL;
        for (RoomKind kind : RoomKind.values()) {
            int connections = kind == RoomKind.ROOM_EMPTY ? 1 : 2;
            descriptors.add(new DungeonGenerationPlan.Room(1, 1, (byte) 1, true, kind,
                connections >= 2, connections >= 2, connections >= 2, connections >= 2,
                false, base + kind.ordinal()));
        }
        descriptors.add(new DungeonGenerationPlan.Room(1, 1, DungeonLayout.BARRACKS,
            false, null, true, false, true, false, false, base + 100));
        descriptors.add(new DungeonGenerationPlan.Room(1, 1, DungeonLayout.ENTRANCE,
            false, null, true, false, false, false, false, base + 101));
        descriptors.add(new DungeonGenerationPlan.Room(1, 1, DungeonLayout.CORRIDOR,
            false, null, true, true, true, false, true, base + 102));

        for (DungeonGenerationPlan.Room room : descriptors) {
            DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchor[0], anchor[1]);
            Fixture first = new Fixture(level, cx, cz);
            first.clear();
            Gt6DungeonFeature.placeRoom(first.proxy, cx, cz, plan, room);
            helper.assertTrue(first.count() > 0,
                "first placeRoom wrote 0 blocks for " + room.kind() + " cell " + room.cell());
            List<RequestedWrite> traceA = first.requestedWrites();
            Map<BlockPos, BlockState> statesA = first.snapshotStates();
            Map<BlockPos, Integer> firstBrightness = first.snapshotBrightness();
            Map<BlockPos, CompoundTag> beA = first.snapshotEntities();

            Fixture second = new Fixture(level, cx, cz);
            second.clear();
            DungeonGenerationPlan secondPlan =
                DungeonGenerationPlan.build(SEED, anchor[0], anchor[1]);
            Gt6DungeonFeature.placeRoom(second.proxy, cx, cz, secondPlan, room);
            helper.assertTrue(second.count() > 0,
                "second placeRoom wrote 0 blocks for " + room.kind() + " cell " + room.cell());
            List<RequestedWrite> traceB = second.requestedWrites();
            Map<BlockPos, BlockState> statesB = second.snapshotStates();
            Map<BlockPos, Integer> secondBrightness = second.snapshotBrightness();
            Map<BlockPos, CompoundTag> beB = second.snapshotEntities();

            if (!traceA.equals(traceB)) {
                int limit = Math.max(traceA.size(), traceB.size());
                int diffIndex = -1;
                RequestedWrite expectedRecord = null;
                RequestedWrite actualRecord = null;
                for (int i = 0; i < limit; i++) {
                    RequestedWrite a = i < traceA.size() ? traceA.get(i) : null;
                    RequestedWrite b = i < traceB.size() ? traceB.get(i) : null;
                    if (!Objects.equals(a, b)) {
                        diffIndex = i;
                        expectedRecord = a;
                        actualRecord = b;
                        break;
                    }
                }
                helper.fail("requested write trace differs for " + room.kind()
                    + " cell " + room.cell() + " roomSeed " + room.seed()
                    + " counts first=" + traceA.size() + " second=" + traceB.size()
                    + " firstDiffIndex=" + diffIndex
                    + " expected=" + expectedRecord + " actual=" + actualRecord);
            }

            if (!statesA.equals(statesB)) {
                helper.fail(describeStateDifference("checkReplay", room.kind() + "", room.cell(),
                    room.seed(), "requestedWritesIdentical=true count=" + traceA.size(),
                    statesA, statesB, firstBrightness, secondBrightness));
            }
            if (!beA.equals(beB)) {
                helper.fail(describeBlockEntityDifference("checkReplay", room.kind() + "",
                    room.cell(), room.seed(), traceA.size(), beA, beB));
            }
        }
    }

    private static String describeStateDifference(String context, String kind, int cell,
        long roomSeed, String traceNote, Map<BlockPos, BlockState> expected,
        Map<BlockPos, BlockState> actual,
        Map<BlockPos, Integer> firstBrightness, Map<BlockPos, Integer> secondBrightness) {
        List<BlockPos> diffs = new ArrayList<>();
        for (BlockPos pos : expected.keySet()) {
            BlockState a = expected.get(pos);
            BlockState b = actual.get(pos);
            if (!Objects.equals(a, b)) diffs.add(pos);
        }
        for (BlockPos pos : actual.keySet()) {
            if (!expected.containsKey(pos)) diffs.add(pos);
        }
        diffs.sort(Comparator
            .comparingInt((BlockPos p) -> p.getX())
            .thenComparingInt(p -> p.getZ())
            .thenComparingInt(p -> p.getY()));
        StringBuilder sb = new StringBuilder();
        sb.append(context).append(" state mismatch kind=").append(kind)
            .append(" cell=").append(cell).append(" roomSeed=").append(roomSeed)
            .append(" totalDifferentPositions=").append(diffs.size())
            .append(" ").append(traceNote);
        int shown = Math.min(8, diffs.size());
        for (int i = 0; i < shown; i++) {
            BlockPos p = diffs.get(i);
            sb.append(" | pos=").append(p.toShortString())
                .append(" expectedState=").append(expected.get(p))
                .append(" actualState=").append(actual.get(p))
                .append(" firstRawBrightness=").append(firstBrightness.get(p))
                .append(" secondRawBrightness=").append(secondBrightness.get(p));
        }
        return sb.toString();
    }

    private static String describeBlockEntityDifference(String context, String kind, int cell,
        long roomSeed, int traceCount, Map<BlockPos, CompoundTag> expected,
        Map<BlockPos, CompoundTag> actual) {
        List<BlockPos> diffs = new ArrayList<>();
        for (BlockPos pos : expected.keySet()) {
            if (!Objects.equals(expected.get(pos), actual.get(pos))) diffs.add(pos);
        }
        for (BlockPos pos : actual.keySet()) {
            if (!expected.containsKey(pos)) diffs.add(pos);
        }
        diffs.sort(Comparator
            .comparingInt((BlockPos p) -> p.getX())
            .thenComparingInt(p -> p.getZ())
            .thenComparingInt(p -> p.getY()));
        StringBuilder sb = new StringBuilder();
        sb.append(context).append(" BE NBT mismatch kind=").append(kind)
            .append(" cell=").append(cell).append(" roomSeed=").append(roomSeed)
            .append(" requestedWriteCount=").append(traceCount)
            .append(" totalDifferentPositions=").append(diffs.size());
        int shown = Math.min(4, diffs.size());
        for (int i = 0; i < shown; i++) {
            BlockPos p = diffs.get(i);
            sb.append(" | pos=").append(p.toShortString())
                .append(" expectedTag=").append(expected.get(p))
                .append(" actualTag=").append(actual.get(p));
        }
        return sb.toString();
    }

    private void checkBarracksSlot27(GameTestHelper helper, ServerLevel level, int cx, int cz,
        int anchorX, int anchorZ) {
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchorX, anchorZ);
        int minX = cx << 4;
        int minZ = cz << 4;
        long fixed = 0xba115L;

        Fixture fx = new Fixture(level, cx, cz);
        fx.clear();
        DungeonPalette palette = new DungeonPalette(
            fx.proxy, RandomSource.create(fixed), minX, BASE_Y, minZ, plan.color());
        DungeonRoomPlacers.barracks(palette);

        FixedSequenceRandom sequence = new FixedSequenceRandom(new int[]{27, 27, 27, 27});
        Gt6DungeonFeature.bindSafes(fx.proxy, minX, BASE_Y, minZ, plan.keyIds(), sequence);
        helper.assertTrue(sequence.calls() == 4,
            "bindSafes must draw one slot per safe, saw " + sequence.calls());

        int[][] safeAt = {{4, 1}, {4, 14}, {11, 1}, {11, 14}};
        int[][] chestAt = {{3, 1}, {3, 14}, {12, 1}, {12, 14}};
        int[] keyIndices = {0, 1, 3, 4};
        int[] expectedPhysical = {26, 26, 26, 26};
        long[] keyIds = plan.keyIds();

        for (int i = 0; i < safeAt.length; i++) {
            BlockPos safePos = new BlockPos(minX + safeAt[i][0], BASE_Y + 1, minZ + safeAt[i][1]);
            BlockEntity safeEntity = level.getBlockEntity(safePos);
            helper.assertTrue(safeEntity instanceof DungeonSafeBlockEntity,
                "safe " + i + " must be a DungeonSafeBlockEntity");
            DungeonSafeBlockEntity safe = (DungeonSafeBlockEntity) safeEntity;
            helper.assertTrue(safe.getKeyId() == keyIds[keyIndices[i]],
                "safe " + i + " must bind key index " + keyIndices[i]);

            BlockPos chestPos = new BlockPos(minX + chestAt[i][0], BASE_Y + 1, minZ + chestAt[i][1]);
            BlockEntity chestEntity = level.getBlockEntity(chestPos);
            helper.assertTrue(chestEntity instanceof ChestBlockEntity,
                "carrier " + i + " must be a ChestBlockEntity");
            ChestBlockEntity chest = (ChestBlockEntity) chestEntity;
            helper.assertTrue(chest.getContainerSize() == 27,
                "carrier " + i + " must be the 27-slot stand-in");
            helper.assertTrue(chest.getLootTable() == null,
                "the plain barracks carrier must not carry a loot table");

            int nonEmpty = 0;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (!chest.getItem(slot).isEmpty()) nonEmpty++;
            }
            helper.assertTrue(nonEmpty == 1,
                "carrier " + i + " must hold exactly one stack, saw " + nonEmpty);
            ItemStack stack = chest.getItem(expectedPhysical[i]);
            helper.assertTrue(!stack.isEmpty() && stack.getCount() == 1,
                "carrier " + i + " must hold one key at physical slot " + expectedPhysical[i]);
            helper.assertTrue(DungeonKeyItem.getKeyId(stack) == keyIds[keyIndices[i]],
                "carrier " + i + " key must match its safe");

            CompoundTag safeTag = safe.saveWithFullMetadata(level.registryAccess());
            DungeonSafeBlockEntity safeLoaded = new DungeonSafeBlockEntity(
                safePos, Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState());
            safeLoaded.loadWithComponents(safeTag, level.registryAccess());
            helper.assertTrue(safeLoaded.getKeyId() == keyIds[keyIndices[i]],
                "safe " + i + " key id must survive NBT");

            CompoundTag chestTag = chest.saveWithFullMetadata(level.registryAccess());
            ChestBlockEntity chestLoaded = new ChestBlockEntity(
                chestPos, Blocks.CHEST.defaultBlockState());
            chestLoaded.loadWithComponents(chestTag, level.registryAccess());
            int reloadedNonEmpty = 0;
            for (int slot = 0; slot < chestLoaded.getContainerSize(); slot++) {
                if (!chestLoaded.getItem(slot).isEmpty()) reloadedNonEmpty++;
            }
            helper.assertTrue(reloadedNonEmpty == 1,
                "carrier " + i + " must reload exactly one stack, saw " + reloadedNonEmpty);
            ItemStack loadedKey = chestLoaded.getItem(expectedPhysical[i]);
            helper.assertTrue(loadedKey.getCount() == 1, "the reloaded key must be a single item");
            helper.assertTrue(DungeonKeyItem.getKeyId(loadedKey) == keyIds[keyIndices[i]],
                "carrier " + i + " key id must survive NBT");
        }

        for (int i = 0; i < safeAt.length; i++) {
            int hintZ = (i % 2 == 0) ? 0 : 15;
            for (int ly = 1; ly <= 3; ly++) {
                BlockPos hintPos = new BlockPos(minX + chestAt[i][0], BASE_Y + ly, minZ + hintZ);
                helper.assertTrue(level.getBlockState(hintPos).is(Blocks.COBBLESTONE),
                    "hint at carrier " + i + " y+" + ly + " must be cobblestone");
            }
        }
    }

    private void checkMissingEntityDraws(GameTestHelper helper, ServerLevel level, int cx, int cz,
        int anchorX, int anchorZ) {
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchorX, anchorZ);
        int minX = cx << 4;
        int minZ = cz << 4;
        BlockPos hiddenPos = new BlockPos(minX + 3, BASE_Y + 1, minZ + 1);

        Fixture fx = new Fixture(level, cx, cz);
        fx.clear();
        fx.hideOnce(hiddenPos);
        DungeonPalette palette = new DungeonPalette(
            fx.proxy, RandomSource.create(0xfeedL), minX, BASE_Y, minZ, plan.color());
        DungeonRoomPlacers.barracks(palette);

        FixedSequenceRandom sequence = new FixedSequenceRandom(new int[]{0, 13, 14, 27});
        Gt6DungeonFeature.bindSafes(fx.proxy, minX, BASE_Y, minZ, plan.keyIds(), sequence);

        helper.assertTrue(sequence.calls() == 4,
            "bindSafes must draw one slot per safe, saw " + sequence.calls());
        helper.assertTrue(fx.suppressedOnce,
            "the first carrier lookup must have been suppressed");

        BlockPos firstChest = new BlockPos(minX + 3, BASE_Y + 1, minZ + 1);
        BlockEntity firstEntity = level.getBlockEntity(firstChest);
        helper.assertTrue(firstEntity instanceof ChestBlockEntity,
            "the first carrier chest must still exist");
        ChestBlockEntity firstChestEntity = (ChestBlockEntity) firstEntity;
        int firstNonEmpty = 0;
        for (int slot = 0; slot < firstChestEntity.getContainerSize(); slot++) {
            if (!firstChestEntity.getItem(slot).isEmpty()) firstNonEmpty++;
        }
        helper.assertTrue(firstNonEmpty == 0,
            "the suppressed carrier must remain empty, saw " + firstNonEmpty);

        int[][] laterChestAt = {{3, 14}, {12, 1}, {12, 14}};
        int[] laterPhysical = {13, 14, 26};
        int[] laterKeyIndex = {1, 3, 4};
        long[] keyIds = plan.keyIds();
        for (int i = 0; i < laterChestAt.length; i++) {
            BlockPos pos = new BlockPos(minX + laterChestAt[i][0], BASE_Y + 1, minZ + laterChestAt[i][1]);
            BlockEntity entity = level.getBlockEntity(pos);
            helper.assertTrue(entity instanceof ChestBlockEntity,
                "later carrier " + i + " must still exist");
            ChestBlockEntity chest = (ChestBlockEntity) entity;
            ItemStack stack = chest.getItem(laterPhysical[i]);
            helper.assertTrue(!stack.isEmpty(),
                "later carrier " + i + " must hold a key at physical slot " + laterPhysical[i]);
            helper.assertTrue(DungeonKeyItem.getKeyId(stack) == keyIds[laterKeyIndex[i]],
                "later carrier " + i + " key id must match key index " + laterKeyIndex[i]);
        }

        int[][] hintAt = {{3, 14}, {12, 1}, {12, 14}};
        int[] hintZ = {15, 0, 15};
        boolean[] hintExpected = {false, true, true};
        for (int ly = 1; ly <= 3; ly++) {
            BlockPos noHint = new BlockPos(minX + 3, BASE_Y + ly, minZ + 0);
            helper.assertTrue(!level.getBlockState(noHint).is(Blocks.COBBLESTONE),
                "logical slot 0 must not place a cobble hint");
        }
        for (int i = 0; i < hintAt.length; i++) {
            for (int ly = 1; ly <= 3; ly++) {
                BlockPos hint = new BlockPos(minX + hintAt[i][0], BASE_Y + ly, minZ + hintZ[i]);
                if (hintExpected[i]) {
                    helper.assertTrue(level.getBlockState(hint).is(Blocks.COBBLESTONE),
                        "logical slot " + laterPhysical[i] + " must place a cobble hint");
                } else {
                    helper.assertTrue(!level.getBlockState(hint).is(Blocks.COBBLESTONE),
                        "logical slot " + laterPhysical[i] + " must not place a cobble hint");
                }
            }
        }
    }

    private void checkDeferredLoot(GameTestHelper helper, ServerLevel level, int cx, int cz) {
        int minX = cx << 4;
        int minZ = cz << 4;
        ResourceKey<LootTable> expected = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.parse(DungeonLootTables.STRONGHOLD_LIBRARY));
        long paletteSeed = 0x10c7L;

        Fixture okFixture = new Fixture(level, cx, cz);
        okFixture.clear();
        RandomSource okRandom = RandomSource.create(paletteSeed);
        DungeonPalette okPalette = new DungeonPalette(
            okFixture.proxy, okRandom, minX, BASE_Y, minZ, 0);
        DungeonRoomPlacers.lootChest(okPalette, 1, 1, 1, DungeonLootTables.STRONGHOLD_LIBRARY);
        BlockPos chestPos = new BlockPos(minX + 1, BASE_Y + 1, minZ + 1);
        BlockEntity be = level.getBlockEntity(chestPos);
        helper.assertTrue(be instanceof ChestBlockEntity, "lootChest must place a chest");
        ChestBlockEntity chest = (ChestBlockEntity) be;
        helper.assertTrue(expected.equals(chest.getLootTable()),
            "the chest must carry the expected loot table key");
        long seed = chest.getLootTableSeed();

        RandomSource expectedSeedSource = RandomSource.create(paletteSeed);
        long expectedSeed = expectedSeedSource.nextLong();
        helper.assertTrue(seed == expectedSeed,
            "the loot table seed must come from the palette random");
        long successNext = okRandom.nextLong();

        CompoundTag tag = chest.saveWithFullMetadata(level.registryAccess());
        ChestBlockEntity loaded = new ChestBlockEntity(chestPos, Blocks.CHEST.defaultBlockState());
        loaded.loadWithComponents(tag, level.registryAccess());
        helper.assertTrue(expected.equals(loaded.getLootTable()),
            "the loot table key must survive NBT without unpacking");
        helper.assertTrue(loaded.getLootTableSeed() == seed, "the loot seed must survive NBT");

        Fixture missFixture = new Fixture(level, cx, cz);
        missFixture.clear();
        missFixture.hideAlways(chestPos);
        RandomSource missRandom = RandomSource.create(paletteSeed);
        DungeonPalette missPalette = new DungeonPalette(
            missFixture.proxy, missRandom, minX, BASE_Y, minZ, 0);
        DungeonRoomPlacers.lootChest(missPalette, 1, 1, 1, DungeonLootTables.STRONGHOLD_LIBRARY);
        helper.assertTrue(missRandom.nextLong() == successNext,
            "a missing chest BE must not skip or shift the loot seed draw");
    }

    private void checkBedrockPredicate(GameTestHelper helper, ServerLevel level) {
        Registry<NoiseGeneratorSettings> registry =
            level.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS);
        Holder<NoiseGeneratorSettings> overworld = registry.getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
            level.getChunkSource().getGenerator().getBiomeSource(), overworld);

        LevelHeightAccessor matching = LevelHeightAccessor.create(-64, 384);
        helper.assertTrue(Gt6DungeonFeature.supportsBedrockFloor(generator, matching),
            "a matching minimum must be accepted");
        LevelHeightAccessor mismatched = LevelHeightAccessor.create(0, 384);
        helper.assertTrue(!Gt6DungeonFeature.supportsBedrockFloor(generator, mismatched),
            "a mismatched minimum must be rejected");

        Holder<NoiseGeneratorSettings> unknown = Holder.direct(NoiseGeneratorSettings.dummy());
        NoiseBasedChunkGenerator unknownGenerator = new NoiseBasedChunkGenerator(
            level.getChunkSource().getGenerator().getBiomeSource(), unknown);
        helper.assertTrue(!Gt6DungeonFeature.supportsBedrockFloor(unknownGenerator, matching),
            "an unknown/direct preset must be rejected");
    }

    private void checkPublicPlaceIntegration(GameTestHelper helper, ServerLevel level,
        int anchorX, int anchorZ) {
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(SEED, anchorX, anchorZ);
        int[] pair = findNeighborPair(plan, anchorX, anchorZ);
        helper.assertTrue(pair != null,
            "the anchored plan must contain two horizontally neighboring rooms");
        int ax = pair[0];
        int az = pair[1];
        int bx = pair[2];
        int bz = pair[3];

        Registry<NoiseGeneratorSettings> registry =
            level.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS);
        Holder<NoiseGeneratorSettings> overworld = registry.getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
            level.getChunkSource().getGenerator().getBiomeSource(), overworld);
        helper.assertTrue(Gt6DungeonFeature.supportsBedrockFloor(generator, level),
            "the real level must satisfy the standard noise floor gate");

        Fixture fxA = new Fixture(level, ax, az);
        Fixture fxB = new Fixture(level, bx, bz);
        fxA.setSeedOverride(SEED);
        fxB.setSeedOverride(SEED);

        fxA.clear();
        fxB.clear();
        publicPlaceAndAssert(helper, new Gt6DungeonFeature(), fxA, ax, az, generator, 0xaa11L);
        publicPlaceAndAssert(helper, new Gt6DungeonFeature(), fxB, bx, bz, generator, 0xbb22L);
        Map<BlockPos, BlockState> fwdAStates = fxA.snapshotStates();
        Map<BlockPos, CompoundTag> fwdABe = fxA.snapshotEntities();
        Map<BlockPos, BlockState> fwdBStates = fxB.snapshotStates();
        Map<BlockPos, CompoundTag> fwdBBe = fxB.snapshotEntities();

        fxA.clear();
        fxB.clear();
        publicPlaceAndAssert(helper, new Gt6DungeonFeature(), fxB, bx, bz, generator, 0xbb33L);
        publicPlaceAndAssert(helper, new Gt6DungeonFeature(), fxA, ax, az, generator, 0xaa44L);
        helper.assertTrue(fwdAStates.equals(fxA.snapshotStates()),
            "reverse-order public place must match forward states for chunk A");
        helper.assertTrue(fwdABe.equals(fxA.snapshotEntities()),
            "reverse-order public place must match forward BE NBT for chunk A");
        helper.assertTrue(fwdBStates.equals(fxB.snapshotStates()),
            "reverse-order public place must match forward states for chunk B");
        helper.assertTrue(fwdBBe.equals(fxB.snapshotEntities()),
            "reverse-order public place must match forward BE NBT for chunk B");

        fxA.clear();
        fxB.clear();
        DungeonGenerationPlan freshPlan = DungeonGenerationPlan.build(SEED, anchorX, anchorZ);
        DungeonGenerationPlan.Room roomA = freshPlan.roomAt(ax, az);
        DungeonGenerationPlan.Room roomB = freshPlan.roomAt(bx, bz);
        helper.assertTrue(roomA != null && roomB != null,
            "both neighboring chunks must map to rooms in the rebuilt plan");
        Gt6DungeonFeature.placeRoom(fxA.proxy, ax, az, freshPlan, roomA);
        Gt6DungeonFeature.placeRoom(fxB.proxy, bx, bz, freshPlan, roomB);
        helper.assertTrue(fwdAStates.equals(fxA.snapshotStates()),
            "public place must match planned room placement for chunk A");
        helper.assertTrue(fwdABe.equals(fxA.snapshotEntities()),
            "public place must match planned room BE NBT for chunk A");
        helper.assertTrue(fwdBStates.equals(fxB.snapshotStates()),
            "public place must match planned room placement for chunk B");
        helper.assertTrue(fwdBBe.equals(fxB.snapshotEntities()),
            "public place must match planned room BE NBT for chunk B");

        fxA.clear();
        fxB.clear();
    }

    private static int[] findNeighborPair(DungeonGenerationPlan plan, int anchorX, int anchorZ) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int cx = anchorX + dx;
                int cz = anchorZ + dz;
                if (plan.roomAt(cx, cz) == null) continue;
                if (plan.roomAt(cx + 1, cz) != null) {
                    return new int[]{cx, cz, cx + 1, cz};
                }
                if (plan.roomAt(cx, cz + 1) != null) {
                    return new int[]{cx, cz, cx, cz + 1};
                }
            }
        }
        return null;
    }

    private static void publicPlaceAndAssert(GameTestHelper helper, Gt6DungeonFeature feature,
        Fixture fx, int cx, int cz, ChunkGenerator generator, long contextSeed) {
        RandomSource contextRandom = RandomSource.create(contextSeed);
        BlockPos origin = new BlockPos((cx << 4) + 7, 20, (cz << 4) + 9);
        boolean placed = feature.place(new FeaturePlaceContext<>(
            Optional.empty(), fx.proxy, generator, contextRandom, origin,
            NoneFeatureConfiguration.INSTANCE));
        helper.assertTrue(placed,
            "public place must return true for eligible chunk " + cx + "," + cz);
        helper.assertTrue(fx.count() > 0,
            "public place must write blocks for eligible chunk " + cx + "," + cz);
    }

    /** One forwarding proxy over the real level with bounds and suppression. */
    private static final class Fixture {
        final WorldGenLevel proxy;
        private final ServerLevel real;
        private final int minX;
        private final int minZ;
        private BlockPos hiddenPos;
        private boolean hideOnce;
        private boolean suppressedOnce;
        private Long seedOverride;
        private int writes;
        private final List<RequestedWrite> requestedWrites = new ArrayList<>();

        Fixture(ServerLevel real, int cx, int cz) {
            this.real = real;
            this.minX = cx << 4;
            this.minZ = cz << 4;
            this.proxy = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                new Handler());
        }

        void setSeedOverride(long seed) { this.seedOverride = seed; }
        void hideOnce(BlockPos pos) { this.hiddenPos = pos; this.hideOnce = true; }
        void hideAlways(BlockPos pos) { this.hiddenPos = pos; this.hideOnce = false; }
        void resetCount() { this.writes = 0; this.requestedWrites.clear(); }
        int count() { return this.writes; }
        List<RequestedWrite> requestedWrites() { return List.copyOf(this.requestedWrites); }

        /**
         * WorldGenRegion-stage write emulation: write straight into the real native
         * chunk through {@link net.minecraft.world.level.chunk.LevelChunk#setBlockState},
         * which keeps native block state, heightmaps/light queue, onPlace/onRemove and
         * native block entity construction/removal. Unlike fully generated ServerLevel
         * neighbor-shape notifications (which setBlock would trigger), this does not
         * perform eager {@code updateNeighbourShapes}; crop/support survival brightness
         * is therefore not recomputed here. The wheat/light family mismatch is plausibly
         * explained by that stage difference, but no exact causal state diff has been
         * observed yet.
         */
        boolean worldgenWrite(BlockPos pos, BlockState state) {
            var chunk = real.getChunkAt(pos);
            BlockState oldState = chunk.setBlockState(pos, state, false);
            if (oldState != null) {
                real.onBlockStateChange(pos, oldState, state);
            }
            if (state.hasPostProcess(real, pos)) {
                chunk.markPosForPostprocessing(pos);
            }
            return true;
        }

        void clear() {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = MIN_Y; y <= MAX_Y; y++) {
                        worldgenWrite(new BlockPos(minX + x, y, minZ + z),
                            Blocks.AIR.defaultBlockState());
                    }
                }
            }
            this.writes = 0;
            this.requestedWrites.clear();
        }

        Map<BlockPos, Integer> snapshotBrightness() {
            Map<BlockPos, Integer> map = new HashMap<>();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = MIN_Y; y <= MAX_Y; y++) {
                        BlockPos p = new BlockPos(minX + x, y, minZ + z);
                        map.put(p, real.getRawBrightness(p, 0));
                    }
                }
            }
            return map;
        }

        Map<BlockPos, BlockState> snapshotStates() {
            Map<BlockPos, BlockState> map = new HashMap<>();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = MIN_Y; y <= MAX_Y; y++) {
                        BlockPos p = new BlockPos(minX + x, y, minZ + z);
                        map.put(p, real.getBlockState(p));
                    }
                }
            }
            return map;
        }

        Map<BlockPos, CompoundTag> snapshotEntities() {
            Map<BlockPos, CompoundTag> map = new HashMap<>();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = MIN_Y; y <= MAX_Y; y++) {
                        BlockPos p = new BlockPos(minX + x, y, minZ + z);
                        BlockEntity entity = real.getBlockEntity(p);
                        if (entity != null) {
                            map.put(p, entity.saveWithFullMetadata(real.registryAccess()));
                        }
                    }
                }
            }
            return map;
        }

        private final class Handler implements InvocationHandler {
            @Override
            public Object invoke(Object proxyObj, Method method, Object[] args) throws Throwable {
                if (method.getName().equals("getSeed") && seedOverride != null) {
                    return seedOverride;
                }
                BlockPos pos = firstPosition(args);
                if (pos != null) {
                    if (pos.getX() < minX || pos.getX() >= minX + 16
                        || pos.getZ() < minZ || pos.getZ() >= minZ + 16) {
                        throw new GameTestAssertException(
                            method.getName() + " escaped the owned chunk at " + pos);
                    }
                    if (method.getName().equals("getBlockEntity") && pos.equals(hiddenPos)) {
                        if (hideOnce) {
                            if (!suppressedOnce) {
                                suppressedOnce = true;
                                return null;
                            }
                        } else {
                            return null;
                        }
                    }
                }
                if (method.getName().equals("setBlock")) {
                    BlockPos tracePos = (BlockPos) args[0];
                    BlockState traceState = (BlockState) args[1];
                    int traceFlags = (Integer) args[2];
                    requestedWrites.add(new RequestedWrite(
                        tracePos.immutable(), traceState, traceFlags));
                    boolean result = worldgenWrite(tracePos, traceState);
                    if (result) {
                        writes++;
                    }
                    return result;
                }
                try {
                    Object result = method.invoke(real, args);
                    return result;
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            }

            private BlockPos firstPosition(Object[] args) {
                if (args == null) return null;
                for (Object arg : args) {
                    if (arg instanceof BlockPos pos) return pos;
                }
                return null;
            }
        }
    }

    private record RequestedWrite(BlockPos pos, BlockState state, int flags) { }

    private static final class FixedSequenceRandom extends java.util.Random {
        private final int[] sequence;
        private int index;

        FixedSequenceRandom(int[] sequence) { this.sequence = sequence.clone(); }

        int calls() { return index; }

        @Override
        public int nextInt(int bound) {
            if (bound != DungeonKeyPlan.SHELF_SLOT_COUNT) {
                throw new GameTestAssertException(
                    "bindSafes must draw in the 28-slot space, saw bound " + bound);
            }
            if (index >= sequence.length) {
                throw new GameTestAssertException("bindSafes drew more slots than expected");
            }
            return sequence[index++];
        }
    }
}
