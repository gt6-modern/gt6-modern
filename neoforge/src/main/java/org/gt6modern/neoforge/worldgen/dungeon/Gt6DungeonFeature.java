// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.dungeon.DungeonCoinPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonLayout;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog.RoomKind;
import org.gt6modern.neoforge.block.DungeonSafeBlockEntity;
import org.gt6modern.neoforge.machine.ToolCoinBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The DungeonGT skeleton feature (P12-G08 S7/S8, D-3 skeleton first; S8
 * completes the room pools, the coin piles and the loot integration).
 *
 * <p>Generates the legacy layout (barracks + entrance + generic rooms +
 * corridor spines + two pruning passes), places the legacy room pools via
 * {@link DungeonRoomCatalog} (draw with removal, once-per-dungeon tags) and
 * binds the key plan: five consecutive key ids, the barracks safes ride
 * keyIDs[0/1/3/4] with the keys hidden in the front shelf loot, and the
 * three-way corridors hide a safe behind a breakable wall (legacy
 * Corridor3; key #3 itself is never consumed — legacy dead code).</p>
 */
public class Gt6DungeonFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6DungeonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        // legacy L150: mMinY + nextInt(max(1, mMaxY - mMinY)) with 20/20 defaults
        int baseY = 20;
        int color = random.nextInt(16);

        // RandomSource does not implement the core RandomGenerator surface;
        // legacy wraps the chunk random exactly the same way (L256/286).
        java.util.Random legacyRandom = new java.util.Random(random.nextLong());
        byte[][] layout = DungeonLayout.generate(legacyRandom, 3, 7, 6);
        long[] keyIds = DungeonKeyPlan.generateKeyIds(
            DungeonKeyPlan.firstKeyId(legacyRandom, System.nanoTime()));

        DungeonCoinPlacer coins = new DungeonCoinPlacer(legacyRandom);

        int centerX = origin.getX(), centerZ = origin.getZ();
        int halfX = layout.length / 2, halfZ = layout[0].length / 2;
        int baseX = centerX - halfX * 16;
        int baseZ = centerZ - halfZ * 16;

        Set<RoomKind> used = EnumSet.noneOf(RoomKind.class);

        // rooms first (positive ids), then corridors and the important rooms,
        // matching the legacy generation order (L250-295).
        for (int i = 1; i < layout.length - 1; i++) {
            for (int j = 1; j < layout[i].length - 1; j++) {
                if (layout[i][j] > 0) {
                    DungeonPalette palette = palette(level, random, baseX + i * 16, baseY, baseZ + j * 16, color);
                    int connections = DungeonLayout.connectionCount(layout, i, j);
                    RoomKind kind = connections == 1
                        ? DungeonRoomCatalog.draw(DungeonRoomCatalog.DEAD_END_ROOMS, used, legacyRandom)
                        : DungeonRoomCatalog.draw(DungeonRoomCatalog.NORMAL_ROOMS, used, legacyRandom);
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
                    used.add(kind);
                }
            }
        }
        for (int i = 1; i < layout.length - 1; i++) {
            for (int j = 1; j < layout[i].length - 1; j++) {
                if (layout[i][j] < 0) {
                    DungeonPalette palette = palette(level, random, baseX + i * 16, baseY, baseZ + j * 16, color);
                    boolean px = layout[i + 1][j] != 0;
                    boolean nx = layout[i - 1][j] != 0;
                    boolean pz = layout[i][j + 1] != 0;
                    boolean nz = layout[i][j - 1] != 0;
                    switch (layout[i][j]) {
                        case DungeonLayout.CORRIDOR -> {
                            int connections = DungeonLayout.connectionCount(layout, i, j);
                            DungeonRoomPlacers.corridor(palette, px, nx, pz, nz);
                            if (connections == 3) {
                                corridorCrossing(palette, keyIds, legacyRandom,
                                    !px, !nx, !pz, !nz);
                            }
                        }
                        case DungeonLayout.ENTRANCE -> DungeonRoomPlacers.roomEmpty(palette, px, nx, pz, nz);
                        case DungeonLayout.BARRACKS -> {
                            DungeonRoomPlacers.barracks(palette);
                            bindSafes(level, baseX + i * 16, baseY, baseZ + j * 16, keyIds, legacyRandom);
                        }
                        default -> DungeonRoomPlacers.doorPiston(palette, px, nx, pz, nz);
                    }
                }
            }
        }
        return true;
    }

    private DungeonPalette palette(WorldGenLevel level, RandomSource random,
        int x, int y, int z, int color) {
        return new DungeonPalette(level, random, x, y, z, color);
    }

    /**
     * Legacy Corridor3: the unused arm of a three-way crossing rolls one of
     * four outcomes — a loot chest with a crafting station (0), nothing
     * (1), or the breakable cobble wall hiding a safe (2/3). The safe
     * mirrors the legacy key expression: key #3 is never consumed (legacy
     * never writes mGeneratedKeys[2]), so the safe answers the barracks
     * key of the matching side (L69/109/151/191).
     */
    private void corridorCrossing(DungeonPalette p, long[] keyIds, java.util.Random random,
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
                p.set(wallX, 1, safeZ - 1, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
            } else {
                // breakable cobble pocket with the key-locked safe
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
            return; // one arm only
        }
    }

    /**
     * Bind the four barracks safes to consecutive key ids and hide the
     * matching keys in the shelf loot in front of them (legacy
     * DungeonChunkBarracks L113-154: keyIDs[0/1/3/4], key slot next(28),
     * a cobble wall hint when the key sits in the upper half).
     */
    private void bindSafes(WorldGenLevel level, int x, int y, int z, long[] keyIds, java.util.Random random) {
        // {safe lx,lz, shelf lx,lz, hint lz}, mirroring the legacy coordinates
        int[][] layout = {
            {4, 1, 3, 1, 0}, {4, 14, 3, 14, 15}, {11, 1, 12, 1, 0}, {11, 14, 12, 14, 15}
        };
        int[] legacyKeyIndex = {0, 1, 3, 4};
        for (int safeIndex = 0; safeIndex < layout.length; safeIndex++) {
            int keyIndex = legacyKeyIndex[safeIndex];
            if (keyIndex >= keyIds.length) break;
            long keyId = keyIds[keyIndex];
            BlockEntity entity = level.getBlockEntity(new BlockPos(
                x + layout[safeIndex][0], y + 1, z + layout[safeIndex][1]));
            if (entity instanceof DungeonSafeBlockEntity safe) {
                safe.setKeyId(keyId);
            }
            BlockEntity shelf = level.getBlockEntity(new BlockPos(
                x + layout[safeIndex][2], y + 1, z + layout[safeIndex][3]));
            if (shelf instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                int slot = DungeonKeyPlan.assignKeySlot(random);
                chest.setItem(slot, org.gt6modern.neoforge.item.DungeonKeyItem.createStack(
                    org.gt6modern.neoforge.item.DungeonKeyItems.ALL
                        .get(DungeonKeyPlan.KEY_MATERIALS.get(keyIndex)).get(),
                    keyId, DungeonKeyPlan.keyDisplayName(keyIndex)));
                if (slot >= DungeonKeyPlan.SHELF_SLOT_COUNT / 2) {
                    // hint that there is something behind the shelf
                    for (int ly = 1; ly <= 3; ly++) {
                        level.setBlock(new BlockPos(
                            x + layout[safeIndex][2], y + ly, z + layout[safeIndex][4]),
                            net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** The coin-pile lane: legacy DungeonData.coins onto the ToolCoinBlock. */
    private final class DungeonCoinPlacer implements DungeonRoomPlacers.CoinPlacer {
        private final java.util.Random random;

        DungeonCoinPlacer(java.util.Random random) {
            this.random = random;
        }

        @Override
        public void coins(DungeonPalette p, int lx, int ly, int lz) {
            net.minecraft.world.level.block.Block block = Gt6Blocks.toolCoinBlock();
            p.level.setBlock(p.pos(lx, ly, lz), block.defaultBlockState(), 2);
            BlockEntity entity = p.level.getBlockEntity(p.pos(lx, ly, lz));
            if (entity instanceof ToolCoinBlockEntity pile) {
                List<Integer> blankRows = java.util.Collections.nCopies(16, 0);
                CoinItemState state = new CoinItemState(1,
                    MaterialId.gt6Modern(DungeonCoinPlan.coinMaterial(random)), false,
                    blankRows, blankRows);
                pile.stockPile(state, DungeonCoinPlan.rollPileCounts(random));
            }
        }
    }
}
