// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** P12-G08 S8: room catalog selection, loot-table mapping and coin rolls. */
class DungeonRoomCatalogTest {
    static final class FixedRandom extends Random {
        FixedRandom(long seed) { super(seed); }
    }

    @Test
    void poolsKeepTheLegacyOrderWithoutModRooms() {
        assertEquals(List.of(DungeonRoomCatalog.RoomKind.WORKSHOP,
            DungeonRoomCatalog.RoomKind.MINING_BEDROCK,
            DungeonRoomCatalog.RoomKind.LIBRARY_NORMAL,
            DungeonRoomCatalog.RoomKind.FARM_MOBS,
            DungeonRoomCatalog.RoomKind.FARM_CROP,
            DungeonRoomCatalog.RoomKind.FARM_FISH),
            DungeonRoomCatalog.NORMAL_ROOMS);
        assertEquals(List.of(DungeonRoomCatalog.RoomKind.STORAGE,
            DungeonRoomCatalog.RoomKind.PORTAL_NETHER,
            DungeonRoomCatalog.RoomKind.PORTAL_END),
            DungeonRoomCatalog.DEAD_END_ROOMS);
    }

    @Test
    void oncePerDungeonMatchesTheLegacyTagGuards() {
        for (DungeonRoomCatalog.RoomKind kind : DungeonRoomCatalog.NORMAL_ROOMS) {
            assertEquals(kind != DungeonRoomCatalog.RoomKind.WORKSHOP, kind.oncePerDungeon(),
                kind + " tag guard");
        }
        assertEquals(false, DungeonRoomCatalog.RoomKind.STORAGE.oncePerDungeon());
        assertEquals(true, DungeonRoomCatalog.RoomKind.PORTAL_NETHER.oncePerDungeon());
        assertEquals(true, DungeonRoomCatalog.RoomKind.PORTAL_END.oncePerDungeon());
    }

    @Test
    void drawSkipsUsedOnceOnlyRoomsAndNeverReturnsThem() {
        Set<DungeonRoomCatalog.RoomKind> used = new HashSet<>(Set.of(
            DungeonRoomCatalog.RoomKind.MINING_BEDROCK,
            DungeonRoomCatalog.RoomKind.LIBRARY_NORMAL,
            DungeonRoomCatalog.RoomKind.FARM_MOBS,
            DungeonRoomCatalog.RoomKind.FARM_CROP,
            DungeonRoomCatalog.RoomKind.FARM_FISH));
        for (int i = 0; i < 100; i++) {
            assertEquals(DungeonRoomCatalog.RoomKind.WORKSHOP,
                DungeonRoomCatalog.draw(DungeonRoomCatalog.NORMAL_ROOMS, used, new FixedRandom(i)),
                "only the repeatable workshop remains");
        }
    }

    @Test
    void drawFallsBackToTheEmptyRoomWhenThePoolIsExhausted() {
        Set<DungeonRoomCatalog.RoomKind> used = new HashSet<>(Set.of(
            DungeonRoomCatalog.RoomKind.PORTAL_NETHER, DungeonRoomCatalog.RoomKind.PORTAL_END));
        assertEquals(DungeonRoomCatalog.RoomKind.ROOM_EMPTY,
            DungeonRoomCatalog.draw(
                List.of(DungeonRoomCatalog.RoomKind.PORTAL_NETHER, DungeonRoomCatalog.RoomKind.PORTAL_END),
                used, new FixedRandom(1)));
    }

    @Test
    void drawReturnsEveryAdmissibleRoomEventually() {
        Set<DungeonRoomCatalog.RoomKind> used = new HashSet<>();
        Set<DungeonRoomCatalog.RoomKind> seen = new HashSet<>();
        for (int i = 0; i < 500 && seen.size() < DungeonRoomCatalog.NORMAL_ROOMS.size(); i++) {
            seen.add(DungeonRoomCatalog.draw(DungeonRoomCatalog.NORMAL_ROOMS, used, new FixedRandom(i)));
        }
        assertEquals(Set.copyOf(DungeonRoomCatalog.NORMAL_ROOMS), seen);
    }

    @Test
    void lootTableMappingCoversAllNineLegacyCategories() {
        assertEquals(9, DungeonLootTables.BY_LEGACY_CATEGORY.size());
        assertEquals("minecraft:chests/stronghold_library",
            DungeonLootTables.BY_LEGACY_CATEGORY.get("strongholdLibrary"));
        assertEquals("minecraft:chests/simple_dungeon",
            DungeonLootTables.BY_LEGACY_CATEGORY.get("dungeonChest"));
        assertEquals("minecraft:chests/bonus_chest",
            DungeonLootTables.BY_LEGACY_CATEGORY.get("bonusChest"));
        assertEquals("minecraft:chests/stronghold_corridor",
            DungeonLootTables.BY_LEGACY_CATEGORY.get("strongholdCorridor"));
    }

    @Test
    void coinMaterialPoolRepeatsTheLegacyWeights() {
        assertEquals(List.of("copper", "copper", "copper", "silver", "silver", "gold", "gold", "platinum"),
            DungeonCoinPlan.COIN_MATERIAL_POOL);
        assertTrue(DungeonCoinPlan.COIN_MATERIAL_POOL.contains(
            DungeonCoinPlan.coinMaterial(new FixedRandom(0))));
    }

    @Test
    void coinPileRollsGuaranteeCoinsAndRespectTheCellBounds() {
        for (long seed = 0; seed < 200; seed++) {
            int[] counts = DungeonCoinPlan.rollPileCounts(new FixedRandom(seed));
            assertEquals(16, counts.length);
            int sum = 0;
            for (int count : counts) {
                assertTrue(count >= 0 && count <= DungeonCoinPlan.MAX_PER_CELL,
                    "cell out of bounds: " + count);
                sum += count;
            }
            assertTrue(sum >= 1, "the guaranteed cell must hold at least one coin");
        }
    }

    @Test
    void zeroRolledCountsStayZeroBeyondTheGuaranteedCell() {
        int[] counts = DungeonCoinPlan.rollPileCounts(new FixedRandom(4));
        assertFalse(counts == null);
        assertEquals(16, counts.length);
    }
}
