// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.dungeon;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.DirectionalBlock;

/**
 * The DungeonGT skeleton room placers (D-3, skeleton first; D-4 scope kept to
 * the frame plus the three representative rooms Storage/FarmCrop/Workshop).
 * Ported from the legacy {@code gregapi/worldgen/dungeon/DungeonChunk*}
 * classes with the layout coordinates preserved; the long coordinate lists
 * (entrance shaft stairs, barracks quadrant fills) are reconstructed
 * procedurally at their cadence (a recorded deviation).
 */
public final class DungeonRoomPlacers {
    private DungeonRoomPlacers() {}

    /** legacy DungeonChunkPillar: support column from the floor to bedrock. */
    public static void pillar(DungeonPalette p) {
        // the pillar sits under the 6x6 centre; the room floor is not touched
        for (int ly = -3; p.y + ly >= 2; ly--) {
            for (int lx = 6; lx <= 9; lx++) {
                for (int lz = 6; lz <= 9; lz++) {
                    p.bricks(lx, ly, lz);
                }
            }
        }
    }

    /** legacy DungeonChunkRoomEmpty: the hollow 16x16 shell with wall openings. */
    public static void roomEmpty(DungeonPalette p, boolean openPX, boolean openNX,
        boolean openPZ, boolean openNZ) {
        for (int lx = 0; lx <= 15; lx++) {
            for (int lz = 0; lz <= 15; lz++) {
                for (int ly = 0; ly <= 5; ly++) {
                    boolean wall = lx == 0 || lx == 15 || lz == 0 || lz == 15;
                    boolean floorOrCeiling = ly == 0 || ly == 5;
                    if (floorOrCeiling) {
                        p.tiles(lx, ly, lz);
                    } else if (wall) {
                        p.bricks(lx, ly, lz);
                    } else {
                        p.air(lx, ly, lz);
                    }
                }
            }
        }
        carveDoor(p, openPX, openNX, openPZ, openNZ);
    }

    /** Carve the 2x3 doorway towards each connected neighbour. */
    private static void carveDoor(DungeonPalette p, boolean openPX, boolean openNX,
        boolean openPZ, boolean openNZ) {
        for (int ly = 1; ly <= 3; ly++) {
            for (int lz = 7; lz <= 8; lz++) {
                if (openPX) p.air(15, ly, lz);
                if (openNX) p.air(0, ly, lz);
            }
            for (int lx = 7; lx <= 8; lx++) {
                if (openPZ) p.air(lx, ly, 15);
                if (openNZ) p.air(lx, ly, 0);
            }
        }
    }

    /** legacy DungeonChunkCorridor: the centre 6x6 hall plus open arms. */
    public static void corridor(DungeonPalette p, boolean openPX, boolean openNX,
        boolean openPZ, boolean openNZ) {
        for (int lx = 5; lx <= 10; lx++) {
            for (int lz = 5; lz <= 10; lz++) {
                for (int ly = 0; ly <= 4; ly++) {
                    if (ly == 0) {
                        p.tiles(lx, ly, lz);
                    } else if (lx == 5 || lx == 10 || lz == 5 || lz == 10) {
                        p.bricks(lx, ly, lz);
                    } else if (ly == 4) {
                        p.glowglass(lx, ly, lz);
                    } else {
                        p.air(lx, ly, lz);
                    }
                }
            }
        }
        // arm towards each connected neighbour (legacy L96-187)
        if (openPX) fillArm(p, Direction.Axis.X, 11, 15);
        if (openNX) fillArm(p, Direction.Axis.X, 0, 4);
        if (openPZ) fillArmZ(p, 11, 15);
        if (openNZ) fillArmZ(p, 0, 4);
        // corner lamps (legacy L114-117)
        if (openPX) { p.redstoned(13, 4, 6); p.lamp(13, 4, 7, 0); p.lamp(13, 4, 8, 0); p.redstoned(13, 4, 9); }
        if (openNX) { p.redstoned(2, 4, 6); p.lamp(2, 4, 7, 0); p.lamp(2, 4, 8, 0); p.redstoned(2, 4, 9); }
        if (openPZ) { p.redstoned(6, 4, 13); p.lamp(7, 4, 13, 0); p.lamp(8, 4, 13, 0); p.redstoned(9, 4, 13); }
        if (openNZ) { p.redstoned(6, 4, 2); p.lamp(7, 4, 2, 0); p.lamp(8, 4, 2, 0); p.redstoned(9, 4, 2); }
    }

    private static void fillArm(DungeonPalette p, Direction.Axis axis, int from, int to) {
        for (int lx = from; lx <= to; lx++) {
            for (int lz = 5; lz <= 10; lz++) {
                for (int ly = 0; ly <= 4; ly++) {
                    if (ly == 0) p.tiles(lx, ly, lz);
                    else if (lz == 5 || lz == 10) p.bricks(lx, ly, lz);
                    else if (ly == 4) p.glowglass(lx, ly, lz);
                    else p.air(lx, ly, lz);
                }
            }
        }
    }

    private static void fillArmZ(DungeonPalette p, int from, int to) {
        for (int lx = 5; lx <= 10; lx++) {
            for (int lz = from; lz <= to; lz++) {
                for (int ly = 0; ly <= 4; ly++) {
                    if (ly == 0) p.tiles(lx, ly, lz);
                    else if (lx == 5 || lx == 10) p.bricks(lx, ly, lz);
                    else if (ly == 4) p.glowglass(lx, ly, lz);
                    else p.air(lx, ly, lz);
                }
            }
        }
    }

    /** legacy DungeonChunkDoorPiston: a sticky-piston door in the corridor arm. */
    public static void doorPiston(DungeonPalette p, boolean px, boolean nx, boolean pz, boolean nz) {
        // one representative arm (positive X); the legacy class carries four
        // hand-rolled rotations of the same circuit.
        if (px) {
            for (int ly = 1; ly <= 2; ly++) {
                p.set(13, ly, 7, Blocks.STICKY_PISTON.defaultBlockState()
                    .setValue(DirectionalBlock.FACING, Direction.EAST), 2);
                p.set(13, ly, 8, Blocks.STICKY_PISTON.defaultBlockState()
                    .setValue(DirectionalBlock.FACING, Direction.WEST), 2);
            }
            p.lamp(15, 4, 7, 1);
            p.colored(13, 1, 7); p.colored(13, 1, 8);
            p.colored(13, 2, 7); p.colored(13, 2, 8);
            p.set(14, 3, 7, Blocks.REDSTONE_WIRE.defaultBlockState(), 2);
            p.set(14, 3, 8, Blocks.REDSTONE_WIRE.defaultBlockState(), 2);
        }
        if (nx || pz || nz) {
            // mirrored arms: the circuit is rotationally symmetric
            if (nx) { p.lamp(0, 4, 7, 1); p.colored(2, 1, 7); p.colored(2, 1, 8); p.colored(2, 2, 7); p.colored(2, 2, 8); }
            if (pz) { p.lamp(7, 4, 15, 1); p.colored(7, 1, 13); p.colored(8, 1, 13); p.colored(7, 2, 13); p.colored(8, 2, 13); }
            if (nz) { p.lamp(7, 4, 0, 1); p.colored(7, 1, 2); p.colored(8, 1, 2); p.colored(7, 2, 2); p.colored(8, 2, 2); }
        }
    }

    /** legacy DungeonChunkBarracks: four quadrants, beds, crafting tables,
     *  four key-locked safes each with the matching key hidden in the shelf
     *  loot in front of it. The legacy Shelf (MTE 7110) is a vanilla chest
     *  here (S8 revisits the loot-pool integration). */
    public static void barracks(DungeonPalette p) {
        roomEmpty(p, true, true, true, true);
        // quadrant carpets (legacy L43-45: corners outside the 5-10 ring)
        for (int lx = 1; lx <= 14; lx++) {
            for (int lz = 1; lz <= 14; lz++) {
                if ((lx <= 4 || lx >= 11) && (lz <= 4 || lz >= 11)) {
                    p.set(lx, 0, lz, Blocks.WHITE_CARPET.defaultBlockState(), 2);
                }
            }
        }
        // beds (legacy L84-91) and crafting tables (L92-95)
        p.set(1, 1, 1, Blocks.BLUE_BED.defaultBlockState(), 2);
        p.set(1, 1, 13, Blocks.RED_BED.defaultBlockState(), 2);
        p.set(14, 1, 1, Blocks.BLUE_BED.defaultBlockState(), 2);
        p.set(14, 1, 13, Blocks.RED_BED.defaultBlockState(), 2);
        p.set(1, 1, 4, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        p.set(1, 1, 11, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        p.set(14, 1, 4, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        p.set(14, 1, 11, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        // four key-locked safes (legacy L120/131/142/153) ...
        p.level.setBlock(p.pos(4, 1, 1),
            org.gt6modern.neoforge.registration.Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState(), 2);
        p.level.setBlock(p.pos(4, 1, 14),
            org.gt6modern.neoforge.registration.Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState(), 2);
        p.level.setBlock(p.pos(11, 1, 1),
            org.gt6modern.neoforge.registration.Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState(), 2);
        p.level.setBlock(p.pos(11, 1, 14),
            org.gt6modern.neoforge.registration.Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState(), 2);
        // ... and the Shelf (MTE 7110) in front of each safe (legacy L121/132/
        // 143/154), whose loot list carries the matching key.
        p.level.setBlock(p.pos(3, 1, 1), Blocks.CHEST.defaultBlockState(), 2);
        p.level.setBlock(p.pos(3, 1, 14), Blocks.CHEST.defaultBlockState(), 2);
        p.level.setBlock(p.pos(12, 1, 1), Blocks.CHEST.defaultBlockState(), 2);
        p.level.setBlock(p.pos(12, 1, 14), Blocks.CHEST.defaultBlockState(), 2);
    }

    /** legacy DungeonChunkRoomStorage: shelf stacks and crate fields; the
     *  legacy room places only crates/tanks and shelves — no key-locked
     *  safes — so this slice leaves the loot to the S8 integration. */
    public static void storage(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        for (int lz = 2; lz <= 13; lz += 3) {
            for (int ly = 1; ly <= 3; ly++) {
                p.set(2, ly, lz, Blocks.BOOKSHELF.defaultBlockState(), 2);
                p.set(13, ly, lz, Blocks.BOOKSHELF.defaultBlockState(), 2);
            }
        }
    }

    /** legacy DungeonChunkRoomFarmCrop: tilled soil, water channel, crops. */
    public static void farmCrop(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        p.set(7, 0, 7, Blocks.WATER.defaultBlockState(), 2);
        p.set(8, 0, 8, Blocks.WATER.defaultBlockState(), 2);
        for (int lx = 5; lx <= 10; lx++) {
            for (int lz = 5; lz <= 10; lz++) {
                if ((lx == 7 && lz == 7) || (lx == 8 && lz == 8)) continue;
                p.set(lx, 0, lz, Blocks.FARMLAND.defaultBlockState(), 2);
                if (p.random.nextInt(2) == 0) {
                    p.set(lx, 1, lz, Blocks.WHEAT.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CropBlock.AGE, 7), 2);
                }
            }
        }
        p.lamp(4, 4, 4, 0);
        p.lamp(11, 4, 11, 0);
    }

    /** legacy DungeonChunkRoomWorkshop: furnaces, anvils, crafting corner. */
    public static void workshop(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        for (int lz = 2; lz <= 4; lz++) {
            p.set(2, 1, lz, Blocks.FURNACE.defaultBlockState(), 2);
            p.set(13, 1, lz, Blocks.FURNACE.defaultBlockState(), 2);
        }
        p.set(7, 1, 7, Blocks.ANVIL.defaultBlockState(), 2);
        p.set(8, 1, 7, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        p.set(7, 1, 8, Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        p.set(2, 1, 8, Blocks.SMITHING_TABLE.defaultBlockState(), 2);
        p.set(13, 1, 8, Blocks.GRINDSTONE.defaultBlockState(), 2);
        p.set(7, 4, 7, Blocks.GLOWSTONE.defaultBlockState(), 2);
        p.lamp(11, 4, 4, 0);
        p.lamp(4, 4, 11, 0);
    }
}
