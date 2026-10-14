// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;

/** Pinned BottleCrate geometry and the six vanilla Loader_MultiTileEntities:184 identities. */
public final class BottleCrateState {
    public static final int SLOT_COUNT = 9;
    public static final int SLOT_LIMIT = 64;
    public static final double FIRST_BOUNDARY = 5.5 / 16.0;
    public static final double SECOND_BOUNDARY = 10.5 / 16.0;
    public static final double COLLISION_HEIGHT = 10.0 / 16.0;
    public static final double SELECTION_HEIGHT = 6.0 / 16.0;
    public static final List<Wood> WOODS = List.of(
        new Wood(0, "oak", "8700229"), new Wood(1, "spruce", "8701"),
        new Wood(2, "birch", "8702"), new Wood(3, "jungle", "8703"),
        new Wood(4, "acacia", "8704"), new Wood(5, "dark_oak", "8705"));

    private BottleCrateState() {}

    /** Source uses world-aligned X/Z on every clicked face; facing only changes the crate rails. */
    public static int slotAt(double localX, double localZ) {
        if (!Double.isFinite(localX) || !Double.isFinite(localZ)
                || localX < 0 || localX > 1 || localZ < 0 || localZ > 1) return -1;
        return band(localX) + 3 * band(localZ);
    }

    private static int band(double coordinate) {
        return coordinate < FIRST_BOUNDARY ? 0 : coordinate < SECOND_BOUNDARY ? 1 : 2;
    }

    public static Optional<Wood> variant(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM
                || !"MultiTileEntityBottleCrate".equals(entry.legacyClass())
                || entry.sourceLine() != 184) return Optional.empty();
        return WOODS.stream().filter(wood -> wood.machineId().equals(entry.id().toString())
            && wood.legacyId() == entry.legacyId()).findFirst();
    }

    public static void validateSlot(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) throw new IndexOutOfBoundsException("Bottle crate slot " + slot);
    }

    public record Wood(int index, String name, String registryTail) {
        public int legacyId() { return 8700 + index; }
        public String machineId() { return "gt6modern:machine/storage_item/" + registryTail; }
        public String plankId() { return "minecraft:" + name + "_planks"; }
    }
}
