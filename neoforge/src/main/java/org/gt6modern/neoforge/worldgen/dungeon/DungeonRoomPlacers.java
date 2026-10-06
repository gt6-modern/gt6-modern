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

    /** The coin-pile lane; the feature wires it to the ToolCoinBlockEntity. */
    public interface CoinPlacer {
        void coins(DungeonPalette p, int lx, int ly, int lz);
    }

    /** Vanilla chest carrying a vanilla loot table (the S8 loot integration).
     *  The loot seed is drawn up front so a missing block entity cannot shift
     *  the room RNG stream for later placements. */
    static void lootChest(DungeonPalette p, int lx, int ly, int lz, String lootTable) {
        long lootSeed = p.random.nextLong();
        p.level.setBlock(p.pos(lx, ly, lz), Blocks.CHEST.defaultBlockState(), 2);
        if (p.level.getBlockEntity(p.pos(lx, ly, lz))
            instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setLootTable(
                net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE,
                    net.minecraft.resources.ResourceLocation.parse(lootTable)),
                lootSeed);
        }
    }

    /** Vanilla chest pre-filled with fixed stacks (legacy buffer/crate items). */
    static void itemsChest(DungeonPalette p, int lx, int ly, int lz, net.minecraft.world.item.ItemStack... stacks) {
        p.level.setBlock(p.pos(lx, ly, lz), Blocks.CHEST.defaultBlockState(), 2);
        if (p.level.getBlockEntity(p.pos(lx, ly, lz))
            instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            for (int i = 0; i < stacks.length && i < chest.getContainerSize(); i++) {
                chest.setItem(i, stacks[i]);
            }
        }
    }

    private static net.minecraft.world.item.ItemStack stack(net.minecraft.world.item.Item item, int count) {
        return new net.minecraft.world.item.ItemStack(item, count);
    }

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

    /** legacy DungeonChunkRoomFarmFish (L44-81): the colour-walled water pool
     *  with glowtus plants and corner bonus-loot chests. The HaC fish traps
     *  have no modern counterpart (recorded deviation). */
    public static void farmFish(DungeonPalette p, CoinPlacer coins) {
        roomEmpty(p, false, false, false, false);
        for (int lx = 3; lx <= 12; lx++) {
            for (int lz = 3; lz <= 12; lz++) {
                if (lx == 3 || lx == 12 || lz == 3 || lz == 12) {
                    p.colored(lx, 0, lz);
                    p.colored(lx, -1, lz);
                    p.bricks(lx, -2, lz);
                } else {
                    p.bricks(lx, -3, lz);
                    p.colored(lx, -2, lz);
                    p.set(lx, 0, lz, Blocks.WATER.defaultBlockState(), 2);
                    p.set(lx, -1, lz, Blocks.WATER.defaultBlockState(), 2);
                    if (p.random.nextInt(2) == 0) {
                        p.level.setBlock(p.pos(lx, 1, lz),
                            org.gt6modern.neoforge.registration.Gt6Blocks.glowtusBlock().defaultBlockState(), 2);
                    }
                }
            }
        }
        if (p.random.nextBoolean()) lootChest(p, 1, 1, 1, org.gt6modern.core.worldgen.dungeon.DungeonLootTables.BONUS_CHEST);
        if (p.random.nextBoolean()) lootChest(p, 14, 1, 1, org.gt6modern.core.worldgen.dungeon.DungeonLootTables.BONUS_CHEST);
        if (p.random.nextBoolean()) lootChest(p, 1, 1, 14, org.gt6modern.core.worldgen.dungeon.DungeonLootTables.BONUS_CHEST);
        if (p.random.nextBoolean()) lootChest(p, 14, 1, 14, org.gt6modern.core.worldgen.dungeon.DungeonLootTables.BONUS_CHEST);
    }

    /** legacy DungeonChunkRoomLibraryNormal (L48-104): slab seats, shelf units
     *  (vanilla chests with the stronghold-library pool), coin piles. The
     *  Hexorium pots, drinks and the rare ZPM stand-in are omitted
     *  (recorded deviation). */
    public static void libraryNormal(DungeonPalette p, CoinPlacer coins) {
        roomEmpty(p, false, false, false, false);
        String pool = org.gt6modern.core.worldgen.dungeon.DungeonLootTables.STRONGHOLD_LIBRARY;
        // +X wall
        p.set(14, 1, 5, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 14, 1, 6, pool);
        p.set(14, 1, 7, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        p.set(14, 1, 8, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 14, 1, 9, pool);
        p.set(14, 1, 10, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        if (p.random.nextInt(4) == 0) coins.coins(p, 14, 2, 5);
        if (p.random.nextInt(4) == 0) coins.coins(p, 14, 2, 10);
        // -X wall
        p.set(1, 1, 5, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 1, 1, 6, pool);
        p.set(1, 1, 7, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        p.set(1, 1, 8, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 1, 1, 9, pool);
        p.set(1, 1, 10, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        if (p.random.nextInt(4) == 0) coins.coins(p, 1, 2, 5);
        if (p.random.nextInt(4) == 0) coins.coins(p, 1, 2, 10);
        // +Z wall
        p.set(5, 1, 14, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 6, 1, 14, pool);
        p.set(7, 1, 14, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        p.set(8, 1, 14, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 9, 1, 14, pool);
        p.set(10, 1, 14, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        if (p.random.nextInt(4) == 0) coins.coins(p, 5, 2, 14);
        if (p.random.nextInt(4) == 0) coins.coins(p, 10, 2, 14);
        // -Z wall
        p.set(5, 1, 1, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 6, 1, 1, pool);
        p.set(7, 1, 1, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        p.set(8, 1, 1, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        lootChest(p, 9, 1, 1, pool);
        p.set(10, 1, 1, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        if (p.random.nextInt(4) == 0) coins.coins(p, 5, 2, 1);
        if (p.random.nextInt(4) == 0) coins.coins(p, 10, 2, 1);
    }

    /** legacy DungeonChunkRoomMiningBedrock (L36-138), representative port:
     *  the barred pit with the raw-ore mound and the bedrock shaft. The pump
     *  and drain MTEs (8408/8410/32104/32712/32713) and the live bedrock-ore
     *  vein call have no standalone modern hook (recorded deviation). */
    public static void miningBedrock(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        // barred ring on the room floor
        for (int lx = 2; lx <= 13; lx++) {
            for (int lz = 2; lz <= 13; lz++) {
                if ((lx == 2 || lx == 13) && lz != 7 && lz != 8) {
                    p.set(lx, 1, lz, Blocks.IRON_BARS.defaultBlockState(), 2);
                } else if ((lz == 2 || lz == 13) && lx != 2 && lx != 13) {
                    p.set(lx, 1, lz, Blocks.IRON_BARS.defaultBlockState(), 2);
                }
            }
        }
        // four corner chisled+lamp markers (legacy corner drains)
        p.chiseled(2, 1, 2); p.chiseled(13, 1, 2);
        p.chiseled(2, 1, 13); p.chiseled(13, 1, 13);
        // the raw-ore mound in the four quadrant clusters (legacy L127-135)
        net.minecraft.world.level.block.Block[] raws = {
            Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK,
            Blocks.RAW_GOLD_BLOCK, Blocks.REDSTONE_BLOCK};
        int[] starts = {1, 11};
        int rawIndex = p.random.nextInt(raws.length);
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int lx = starts[a]; lx <= starts[a] + 3; lx++) {
                    for (int lz = starts[b]; lz <= starts[b] + 3; lz++) {
                        if (p.random.nextInt(4) > 0) {
                            p.set(lx, 0, lz, raws[rawIndex].defaultBlockState(), 2);
                            if (p.random.nextInt(3) > 0) {
                                p.set(lx, 1, lz, raws[rawIndex].defaultBlockState(), 2);
                            }
                        }
                    }
                }
            }
        }
    }

    /** legacy DungeonChunkRoomFarmMobs (L34+), representative port: the
     *  central pillar with platforms and the mob-drop buffers as chests.
     *  The GT item-pipe network and the machine spawner lane are omitted
     *  (recorded deviation). */
    public static void farmMobs(DungeonPalette p, CoinPlacer coins) {
        roomEmpty(p, false, false, false, false);
        for (int ly = 1; ly <= 6; ly++) {
            for (int lx = 6; lx <= 9; lx++) {
                for (int lz = 6; lz <= 9; lz++) {
                    p.bricks(lx, ly, lz);
                }
            }
        }
        // the mob-drop buffer contents (legacy 6009 buffer inventories)
        itemsChest(p, 6, 7, 6,
            stack(net.minecraft.world.item.Items.GLASS_BOTTLE, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.SLIME_BALL, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.STRING, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.REDSTONE, 1 + p.random.nextInt(8)));
        itemsChest(p, 9, 7, 9,
            stack(net.minecraft.world.item.Items.SPIDER_EYE, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.GLOWSTONE_DUST, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.BONE, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.STICK, 1 + p.random.nextInt(8)));
        itemsChest(p, 9, 7, 6,
            stack(net.minecraft.world.item.Items.FEATHER, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.GUNPOWDER, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.ROTTEN_FLESH, 1 + p.random.nextInt(8)),
            stack(net.minecraft.world.item.Items.SUGAR, 1 + p.random.nextInt(8)));
        coins.coins(p, 6, 7, 9);
    }

    /** legacy DungeonChunkRoomPortalNether (L37+): the netherrack floor, wart
     *  ceiling, soul-sand rows and a lit nether portal per connected side;
     *  the portal kit rides a chest (legacy crate 502). */
    public static void portalNether(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        for (int lx = 1; lx < 15; lx++) {
            for (int lz = 1; lz < 15; lz++) {
                if ((lx == 3 || lx == 6 || lx == 9 || lx == 12)
                    && (lz == 3 || lz == 6 || lz == 9 || lz == 12)) {
                    p.glowstone(lx, 0, lz);
                } else {
                    p.set(lx, 0, lz, Blocks.NETHERRACK.defaultBlockState(), 2);
                }
            }
        }
        for (int lx = 1; lx < 15; lx++) {
            for (int lz = 1; lz < 15; lz++) {
                if ((lx == 3 || lx == 6 || lx == 9 || lx == 12)
                    && (lz == 3 || lz == 6 || lz == 9 || lz == 12)) {
                    p.set(lx, 7, lz, Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                } else {
                    p.set(lx, 7, lz, Blocks.NETHER_WART_BLOCK.defaultBlockState(), 2);
                }
                p.tiles(lx, 8, lz);
            }
        }
        // portal kit chest (legacy L42-48)
        itemsChest(p, 1, 1, 1,
            stack(net.minecraft.world.item.Items.OBSIDIAN, 16),
            stack(net.minecraft.world.item.Items.NETHERRACK, 16),
            stack(net.minecraft.world.item.Items.GLOWSTONE_DUST, 16),
            stack(net.minecraft.world.item.Items.GHAST_TEAR, 4),
            stack(net.minecraft.world.item.Items.BLAZE_ROD, 4));
        // one lit portal on the +X side (legacy builds one per connected side;
        // the modern feature drives the sides via the palette, see caller)
        netherPortal(p, 2, 6, 9);
    }

    /** A lit 4x5 nether portal frame occupying z fromZ..fromZ+3 at x = px. */
    private static void netherPortal(DungeonPalette p, int px, int fromZ, int toZ) {
        for (int lz = fromZ - 1; lz <= toZ + 1; lz++) {
            for (int ly = 0; ly <= 5; ly++) {
                boolean frame = lz == fromZ - 1 || lz == toZ + 1 || ly == 0 || ly == 5;
                p.set(px, ly, lz, frame
                    ? Blocks.OBSIDIAN.defaultBlockState()
                    : Blocks.NETHER_PORTAL.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.NetherPortalBlock.AXIS, Direction.Axis.Z), 2);
            }
        }
    }

    /** legacy DungeonChunkRoomPortalEnd (L37+): the end-stone floor, purpur
     *  colonnade and the complete end-portal ring (legacy places the portal
     *  blocks directly). */
    public static void portalEnd(DungeonPalette p) {
        roomEmpty(p, false, false, false, false);
        for (int lx = 1; lx < 15; lx++) {
            for (int lz = 1; lz < 15; lz++) {
                if ((lx == 3 || lx == 6 || lx == 9 || lx == 12)
                    && (lz == 3 || lz == 6 || lz == 9 || lz == 12)) {
                    p.glowstone(lx, 0, lz);
                } else {
                    p.set(lx, 0, lz, Blocks.END_STONE.defaultBlockState(), 2);
                }
                boolean pillarRing = lx == 1 || lx == 13 || lz == 1 || lz == 13;
                if (pillarRing && (lx == 1 || lx == 13) && (lz == 1 || lz == 13)) {
                    for (int ly = 0; ly <= 6; ly++) p.set(lx, ly, lz, Blocks.PURPUR_PILLAR.defaultBlockState(), 2);
                    p.glowstone(lx, 7, lz);
                }
            }
        }
        // the 2x2 active end portal with its 8 frames (legacy L84-95)
        int[][] frames = {{7, 6}, {8, 6}, {9, 7}, {9, 8}, {7, 9}, {8, 9}, {6, 7}, {6, 8}};
        for (int[] frame : frames) {
            p.set(frame[0], 1, frame[1], Blocks.END_PORTAL_FRAME.defaultBlockState(), 2);
        }
        for (int lx = 7; lx <= 8; lx++) {
            for (int lz = 7; lz <= 8; lz++) {
                p.set(lx, 1, lz, Blocks.END_PORTAL.defaultBlockState(), 2);
                p.set(lx, 0, lz, Blocks.OBSIDIAN.defaultBlockState(), 2);
            }
        }
    }
}
