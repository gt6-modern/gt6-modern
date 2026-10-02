// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.Set;

/**
 * The DungeonGT room catalog (P12-G08 S8, D-3/D-4; pinned legacy
 * {@code 3703e403}, {@code WorldgenDungeonGT} L85-103): the normal-room and
 * dead-end pools with the legacy draw-with-removal selection and the
 * once-per-dungeon tags. The mod-dependent rooms (Mystcraft/Thaumcraft
 * libraries, Twilight/Aether/Myst portals) have no modern counterpart and
 * stay out of the pools (recorded deviation).
 */
public final class DungeonRoomCatalog {
    public enum RoomKind {
        WORKSHOP, MINING_BEDROCK, LIBRARY_NORMAL, FARM_MOBS, FARM_CROP, FARM_FISH,
        STORAGE, PORTAL_NETHER, PORTAL_END, ROOM_EMPTY;

        /** legacy tag-guarded rooms: at most one instance per dungeon. */
        public boolean oncePerDungeon() {
            return this != WORKSHOP && this != STORAGE && this != ROOM_EMPTY;
        }
    }

    /** legacy L85-93 order, the mod-dependent libraries removed. */
    public static final List<RoomKind> NORMAL_ROOMS = List.of(
        RoomKind.WORKSHOP, RoomKind.MINING_BEDROCK, RoomKind.LIBRARY_NORMAL,
        RoomKind.FARM_MOBS, RoomKind.FARM_CROP, RoomKind.FARM_FISH);

    /** legacy L96-103 order, the mod-dependent portals removed. */
    public static final List<RoomKind> DEAD_END_ROOMS = List.of(
        RoomKind.STORAGE, RoomKind.PORTAL_NETHER, RoomKind.PORTAL_END);

    /**
     * Legacy L262-274: draw a room with removal; tag-conflicting draws drop
     * the entry and keep drawing; the empty pool falls back to the empty
     * room. The caller records generated once-only rooms via {@code used}.
     */
    public static RoomKind draw(List<RoomKind> pool, Set<RoomKind> used, RandomGenerator random) {
        List<RoomKind> remaining = new ArrayList<>(pool);
        while (!remaining.isEmpty()) {
            RoomKind pick = remaining.remove(random.nextInt(remaining.size()));
            if (!pick.oncePerDungeon() || !used.contains(pick)) return pick;
        }
        return RoomKind.ROOM_EMPTY;
    }

    private DungeonRoomCatalog() {}
}
