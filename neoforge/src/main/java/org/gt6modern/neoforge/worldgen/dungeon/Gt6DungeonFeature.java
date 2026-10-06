// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.dungeon.DungeonCoinPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonGenerationPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonLayout;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog.RoomKind;
import org.gt6modern.neoforge.block.DungeonSafeBlockEntity;
import org.gt6modern.neoforge.machine.ToolCoinBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import java.util.List;

/**
 * The DungeonGT skeleton feature (P12-G08 S7/S8).
 *
 * <p>B00: the feature no longer generates an entire 3..7-chunk dungeon from
 * one invocation. Each chunk only looks at the at-most-one eligible anchor
 * whose deterministic plan covers it, rebuilds that immutable plan, and
 * places just its own 16x16 cell. All placement RNG is derived from the
 * plan's per-room seed; {@code context.random()} is never consulted, so
 * independently placed chunks and restarts agree. Key ids are derived from
 * the anchor instead of {@code nanoTime} (documented modernization).</p>
 */
public class Gt6DungeonFeature extends Feature<NoneFeatureConfiguration> {
    private static final int BASE_Y = 20;

    public Gt6DungeonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkGenerator generator = context.chunkGenerator();
        if (!supportsBedrockFloor(generator, level)) return false;
        ChunkPos chunkPos = new ChunkPos(context.origin());
        int chunkX = chunkPos.x;
        int chunkZ = chunkPos.z;

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int anchorChunkX = chunkX + dx;
                int anchorChunkZ = chunkZ + dz;
                if (!DungeonGenerationPlan.isAnchorChunk(anchorChunkX, anchorChunkZ)) continue;
                if (!DungeonGenerationPlan.hasDungeonAt(
                    level.getSeed(), anchorChunkX, anchorChunkZ)) continue;
                DungeonGenerationPlan plan = DungeonGenerationPlan.build(
                    level.getSeed(), anchorChunkX, anchorChunkZ);
                DungeonGenerationPlan.Room room = plan.roomAt(chunkX, chunkZ);
                if (room == null) continue;
                placeRoom(level, chunkX, chunkZ, plan, room);
                return true;
            }
        }
        return false;
    }

    /**
     * Bottom-of-world bedrock contract used to gate the legacy "bedrock(anchor+8,y0,...)"
     * floor probe in the modern normal world. Only recognized standard noise
     * presets (OVERWORLD/LARGE_BIOMES/AMPLIFIED) with a matching level minimum
     * are accepted, under the assumption that they use the vanilla guaranteed
     * bottom BEDROCK surface rule; flat worlds are accepted when their first
     * layer is bedrock. Standard resource keys are accepted under the vanilla
     * assumption; same-key datapack replacements and modified anchor blocks are
     * not inspected and remain B09; only an unrecognized generator/preset is
     * rejected.
     */
    static boolean supportsBedrockFloor(ChunkGenerator generator, LevelHeightAccessor level) {
        if (generator instanceof NoiseBasedChunkGenerator noise) {
            // noise.stable(key) checks the registry key this generator is bound
            // to, not the contents of possibly replaced settings. This accepts
            // only the recognized standard floor presets; arbitrary custom or
            // data-replaced surface rules and modified anchor floor parity are
            // an explicitly unresolved B09 gap (no generic parser here).
            if (noise.stable(NoiseGeneratorSettings.OVERWORLD)
                || noise.stable(NoiseGeneratorSettings.LARGE_BIOMES)
                || noise.stable(NoiseGeneratorSettings.AMPLIFIED)) {
                return noise.getMinY() == level.getMinBuildHeight();
            }
            return false;
        }
        if (generator instanceof FlatLevelSource flat) {
            List<?> layers = flat.settings().getLayers();
            if (layers.isEmpty()) return false;
            Object first = layers.get(0);
            return first != null && first instanceof net.minecraft.world.level.block.state.BlockState state
                && state.is(Blocks.BEDROCK);
        }
        return false;
    }

    /** Package-private production placement seam (also testable directly). */
    static void placeRoom(WorldGenLevel level, int chunkX, int chunkZ,
        DungeonGenerationPlan plan, DungeonGenerationPlan.Room room) {
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int baseY = BASE_Y;

        RandomSource paletteRandom = RandomSource.create(room.seed());
        java.util.Random roomRandom = new java.util.Random(room.seed());
        DungeonCoinPlacer coins = new DungeonCoinPlacer(roomRandom);
        DungeonPalette palette = new DungeonPalette(
            level, paletteRandom, baseX, baseY, baseZ, plan.color());

        if (room.positiveRoom()) {
            RoomKind kind = room.kind();
            switch (kind) {
                case WORKSHOP -> DungeonRoomPlacers.workshop(palette);
                case MINING_BEDROCK -> DungeonRoomPlacers.miningBedrock(palette);
                case LIBRARY_NORMAL -> DungeonRoomPlacers.libraryNormal(palette, coins);
                case FARM_MOBS -> DungeonRoomPlacers.farmMobs(palette, coins);
                case FARM_CROP -> DungeonRoomPlacers.farmCrop(palette);
                case FARM_FISH -> DungeonRoomPlacers.farmFish(palette, coins);
                case STORAGE -> DungeonRoomPlacers.storage(palette);
                case PORTAL_NETHER -> DungeonRoomPlacers.portalNether(palette);
                case PORTAL_END -> DungeonRoomPlacers.portalEnd(palette);
                case ROOM_EMPTY -> DungeonRoomPlacers.roomEmpty(palette, false, false, false, false);
            }
            return;
        }

        boolean px = room.connectionPX();
        boolean nx = room.connectionNX();
        boolean pz = room.connectionPZ();
        boolean nz = room.connectionNZ();
        byte cell = room.cell();
        switch (cell) {
            case DungeonLayout.CORRIDOR -> {
                DungeonRoomPlacers.corridor(palette, px, nx, pz, nz);
                if (room.corridorCrossing()) {
                    corridorCrossing(palette, plan.keyIds(), roomRandom, !px, !nx, !pz, !nz);
                }
            }
            case DungeonLayout.ENTRANCE -> DungeonRoomPlacers.roomEmpty(palette, px, nx, pz, nz);
            case DungeonLayout.BARRACKS -> {
                DungeonRoomPlacers.barracks(palette);
                bindSafes(level, baseX, baseY, baseZ, plan.keyIds(), roomRandom);
            }
            default -> DungeonRoomPlacers.doorPiston(palette, px, nx, pz, nz);
        }
    }

    /**
     * Legacy Corridor3: the unused arm of a three-way crossing rolls one of
     * four outcomes — a loot chest with a crafting station (0), nothing (1),
     * or the breakable cobble wall hiding a safe (2/3). Key #3 is never
     * consumed (legacy never writes mGeneratedKeys[2]), so the safe answers
     * the barracks key of the matching side (L69/109/151/191).
     */
    static void corridorCrossing(DungeonPalette p, long[] keyIds, java.util.Random random,
        boolean freePX, boolean freeNX, boolean freePZ, boolean freeNZ) {
        int roll = random.nextInt(4);
        if (roll == 1) return;
        int[][] arms = {
            {13, 12, 8, 0, 1}, {2, 3, 7, 1, 0}, {8, 7, 12, 3, 2}, {7, 8, 3, 4, 3}
        };
        for (int[] arm : arms) {
            boolean free = switch (arm[3]) {case 0 -> freePX; case 1 -> freeNX; case 2 -> freePZ; default -> freeNZ;};
            if (!free) continue;
            int wallX = arm[0], safeX = arm[1], safeZ = arm[2], keySide = arm[4];
            if (roll == 0) {
                DungeonRoomPlacers.lootChest(p, wallX, 1, safeZ,
                    org.gt6modern.core.worldgen.dungeon.DungeonLootTables.STRONGHOLD_CORRIDOR);
                p.set(wallX, 1, safeZ - 1, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
            } else {
                for (int lx = Math.min(wallX, safeX); lx <= Math.max(wallX, safeX); lx++) {
                    p.cobbles(lx, 1, safeZ - 1);
                    p.cobbles(lx, 2, safeZ - 1);
                    p.cobbles(lx, 1, safeZ + 1);
                    p.cobbles(lx, 2, safeZ + 1);
                }
                p.level.setBlock(p.pos(safeX, 1, safeZ),
                    Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState(), 2);
                BlockEntity entity = p.level.getBlockEntity(p.pos(safeX, 1, safeZ));
                if (entity instanceof DungeonSafeBlockEntity safe && keySide < keyIds.length) {
                    safe.setKeyId(keyIds[keySide]);
                }
            }
            return;
        }
    }

    /**
     * Bind the four barracks safes to consecutive key ids and hide the
     * matching keys in the shelf loot in front of them (legacy
     * DungeonChunkBarracks L113-154: keyIDs[0/1/3/4], key slot next(28),
     * a cobble wall hint when the key sits in the upper half). The logical
     * shelf slot is drawn unconditionally per safe index, before either block
     * entity lookup, so a missing BE cannot shift the room RNG stream, and
     * the hint depends only on the logical slot. Package-private seam.
     */
    static void bindSafes(WorldGenLevel level, int x, int y, int z, long[] keyIds, java.util.Random random) {
        int[][] layout = {
            {4, 1, 3, 1, 0}, {4, 14, 3, 14, 15}, {11, 1, 12, 1, 0}, {11, 14, 12, 14, 15}
        };
        int[] legacyKeyIndex = {0, 1, 3, 4};
        for (int safeIndex = 0; safeIndex < layout.length; safeIndex++) {
            int keyIndex = legacyKeyIndex[safeIndex];
            if (keyIndex >= keyIds.length) break;
            long keyId = keyIds[keyIndex];
            int logicalSlot = DungeonKeyPlan.assignKeySlot(random);
            boolean hint = DungeonGenerationPlan.hintFromSlot(logicalSlot);

            BlockEntity entity = level.getBlockEntity(new BlockPos(
                x + layout[safeIndex][0], y + 1, z + layout[safeIndex][1]));
            if (entity instanceof DungeonSafeBlockEntity safe) {
                safe.setKeyId(keyId);
            }
            BlockEntity shelf = level.getBlockEntity(new BlockPos(
                x + layout[safeIndex][2], y + 1, z + layout[safeIndex][3]));
            if (shelf instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                int physicalSlot = shelfSlot(logicalSlot, chest.getContainerSize());
                chest.setItem(physicalSlot, org.gt6modern.neoforge.item.DungeonKeyItem.createStack(
                    org.gt6modern.neoforge.item.DungeonKeyItems.ALL
                        .get(DungeonKeyPlan.KEY_MATERIALS.get(keyIndex)).get(),
                    keyId, DungeonKeyPlan.keyDisplayName(keyIndex)));
            }
            if (hint) {
                for (int ly = 1; ly <= 3; ly++) {
                    level.setBlock(new BlockPos(
                        x + layout[safeIndex][2], y + ly, z + layout[safeIndex][4]),
                        Blocks.COBBLESTONE.defaultBlockState(), 2);
                }
            }
        }
    }

    /**
     * Package-private adapter: map the legacy logical shelf slot onto a
     * physical slot of the known 27-slot stand-in carrier. This is a narrow
     * actual contract (containerSize must be exactly 27), not general resizing
     * support. Logical slots 0..27 are accepted; the physical index keeps the
     * non-modulo fold {@code logicalSlot == SHELF_SLOT_COUNT - 1 ? 26 :
     * logicalSlot}, so logical 27 maps onto 26 and never wraps to slot 0.
     * Inputs outside the contract throw rather than silently remapping. The
     * hint condition still uses the untouched logical 28-slot roll.
     *
     * @throws IllegalArgumentException if containerSize != 27 or logicalSlot is
     *         outside 0..27
     */
    static int shelfSlot(int logicalSlot, int containerSize) {
        if (containerSize != 27) {
            throw new IllegalArgumentException(
                "unsupported shelf carrier size: " + containerSize);
        }
        if (logicalSlot < 0 || logicalSlot >= DungeonKeyPlan.SHELF_SLOT_COUNT) {
            throw new IllegalArgumentException("logical shelf slot out of range: " + logicalSlot);
        }
        return logicalSlot == DungeonKeyPlan.SHELF_SLOT_COUNT - 1 ? 26 : logicalSlot;
    }

    /** The coin-pile lane: legacy DungeonData.coins onto the ToolCoinBlock. */
    private static final class DungeonCoinPlacer implements DungeonRoomPlacers.CoinPlacer {
        private final java.util.Random random;

        DungeonCoinPlacer(java.util.Random random) {
            this.random = random;
        }

        @Override
        public void coins(DungeonPalette p, int lx, int ly, int lz) {
            String material = DungeonCoinPlan.coinMaterial(random);
            int[] counts = DungeonCoinPlan.rollPileCounts(random);
            net.minecraft.world.level.block.Block block = Gt6Blocks.toolCoinBlock();
            p.level.setBlock(p.pos(lx, ly, lz), block.defaultBlockState(), 2);
            BlockEntity entity = p.level.getBlockEntity(p.pos(lx, ly, lz));
            if (entity instanceof ToolCoinBlockEntity pile) {
                List<Integer> blankRows = java.util.Collections.nCopies(16, 0);
                CoinItemState state = new CoinItemState(1,
                    MaterialId.gt6Modern(material), false,
                    blankRows, blankRows);
                pile.stockPile(state, counts);
            }
        }
    }
}
