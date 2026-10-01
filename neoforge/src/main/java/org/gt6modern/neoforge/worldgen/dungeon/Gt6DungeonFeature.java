// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan;
import org.gt6modern.core.worldgen.dungeon.DungeonLayout;
import org.gt6modern.neoforge.block.DungeonSafeBlockEntity;

/**
 * The DungeonGT skeleton feature (P12-G08 S7, D-3 skeleton first).
 *
 * <p>Generates the legacy layout (barracks + entrance + generic rooms +
 * corridor spines + two pruning passes) and places the skeleton rooms with
 * the three representative rooms Storage/FarmCrop/Workshop. The key plan
 * mints five consecutive key ids; every placed safe binds one and the keys
 * are stocked into the safes (S8 wires the full loot-table integration).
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

        int centerX = origin.getX(), centerZ = origin.getZ();
        int halfX = layout.length / 2, halfZ = layout[0].length / 2;
        int baseX = centerX - halfX * 16;
        int baseZ = centerZ - halfZ * 16;

        // rooms first (positive ids), then corridors and the important rooms,
        // matching the legacy generation order (L250-295).
        for (int i = 1; i < layout.length - 1; i++) {
            for (int j = 1; j < layout[i].length - 1; j++) {
                if (layout[i][j] > 0) {
                    DungeonPalette palette = palette(level, random, baseX + i * 16, baseY, baseZ + j * 16, color);
                    int connections = DungeonLayout.connectionCount(layout, i, j);
                    switch (connections == 1 ? pickDeadEnd(random) : pickRoom(random)) {
                        case STORAGE -> DungeonRoomPlacers.storage(palette);
                        case FARM_CROP -> DungeonRoomPlacers.farmCrop(palette);
                        case WORKSHOP -> DungeonRoomPlacers.workshop(palette);
                    }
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
                        case DungeonLayout.CORRIDOR -> DungeonRoomPlacers.corridor(palette, px, nx, pz, nz);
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

    private RoomKind pickRoom(RandomSource random) {
        return RoomKind.values()[random.nextInt(3)];
    }

    private RoomKind pickDeadEnd(RandomSource random) {
        // dead ends only roll the storage room in the S7 scope
        return RoomKind.STORAGE;
    }

    private enum RoomKind { STORAGE, FARM_CROP, WORKSHOP }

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
}
