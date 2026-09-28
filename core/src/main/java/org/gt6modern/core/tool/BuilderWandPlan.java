// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.tool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure planning logic for the Builder's Wand (P12-E09 S6).
 *
 * <p>Legacy anchor: {@code gregtech/items/behaviors/Behavior_Builderwand.java}
 * (pinned 3703e403) and the inventory-consumption branch of
 * {@code ITileEntityMultiBlockController.Util.checkAndSetTarget}. The scan covers
 * a {@code (2q+1)^3} cube around the clicked cell flattened along the clicked
 * face's axis; only cells equal to the clicked block qualify; the inventory is
 * scanned from the hot end backwards for a stack equal to the clicked block
 * (same block + same meta, or the same {@code BlockMetaType} family base and
 * slab/wall/stair kind with the same meta).</p>
 *
 * <p>This class is pure Java: no Minecraft or NeoForge types. Callers translate
 * world state into {@link CellState} summaries and inventory stacks into
 * {@link InventorySlot} summaries; the returned placements list the cell to fill
 * and the inventory slot that funds it (one item per cell).</p>
 */
public final class BuilderWandPlan {

    private BuilderWandPlan() {
    }

    /** The world axis of the clicked face; the scan is flattened along it. */
    public enum Axis { X, Y, Z }

    /**
     * Semantic identity of a block in the world or of an item stack. {@code variant}
     * stands in for the legacy metadata. {@code metaType} models the legacy
     * {@code BlockMetaType} family branch: {@code familyBase} plus the
     * slab/wall/stair kind flags must agree for a family stack to fill a family
     * cell. {@code extendedMeta} models {@code IBlockExtendedMetaData} blocks,
     * whose cells match across variants.
     */
    public record BlockIdentity(
        String blockId,
        String variant,
        boolean metaType,
        String familyBase,
        boolean wall,
        boolean slab,
        boolean stair,
        boolean extendedMeta
    ) {
        public BlockIdentity {
            Objects.requireNonNull(blockId, "blockId");
            variant = variant == null ? "" : variant;
        }

        public static BlockIdentity plain(String blockId, String variant) {
            return new BlockIdentity(blockId, variant, false, "", false, false, false, false);
        }

        public static BlockIdentity metaType(String blockId, String variant, String familyBase,
                                             boolean wall, boolean slab, boolean stair) {
            return new BlockIdentity(blockId, variant, true,
                Objects.requireNonNull(familyBase, "familyBase"), wall, slab, stair, false);
        }

        public static BlockIdentity extendedMeta(String blockId, String variant) {
            return new BlockIdentity(blockId, variant, false, "", false, false, false, true);
        }

        /**
         * Legacy cell scan predicate: same block; the variant is ignored when
         * the cell carries the extended-meta identity, otherwise it must equal
         * the anchor's variant (same block implies the same block class, so a
         * cell-level extended-meta flag is equivalent to legacy checking the
         * clicked block's class).
         */
        public boolean matchesCellOf(BlockIdentity anchor) {
            if (!blockId.equals(anchor.blockId)) {
                return false;
            }
            return extendedMeta || variant.equals(anchor.variant);
        }

        /**
         * Legacy inventory predicate: a stack fills the anchor's cells when it is
         * the same block with the same variant, or when both are BlockMetaType
         * blocks of the same family base and kind with the same variant.
         */
        public boolean canFillCellsOf(BlockIdentity anchor) {
            if (blockId.equals(anchor.blockId)) {
                return variant.equals(anchor.variant);
            }
            return metaType && anchor.metaType
                && variant.equals(anchor.variant)
                && familyBase.equals(anchor.familyBase)
                && wall == anchor.wall
                && slab == anchor.slab
                && stair == anchor.stair;
        }
    }

    /**
     * Per-cell world summary the planner consumes.
     *
     * <p>{@code placementTargetReplaceable} describes the cell's real placement
     * target: vanilla aims a placement at the cell itself when that cell is
     * replaceable and at the cell in front of the clicked face otherwise. A cell
     * where neither of the two accepts a block cannot consume an item, so the
     * planner must not reserve one for it.</p>
     */
    public record CellState(BlockIdentity identity, boolean placementTargetReplaceable,
                            boolean editableTarget, boolean editableSupport) {
        public CellState {
            Objects.requireNonNull(identity, "identity");
        }
    }

    /** Inventory summary: one stack per slot index, legacy index order. */
    public record InventorySlot(int slot, BlockIdentity identity, int count) {
        public InventorySlot {
            Objects.requireNonNull(identity, "identity");
        }
    }

    /** One planned action: fill the cell with one item from the slot. */
    public record Placement(int x, int y, int z, int slot) {
    }

    /** A structure cell that should be filled from the inventory (AIR/replaceable). */
    public record RequiredAirCell(int x, int y, int z, BlockIdentity required,
                                  boolean replaceable, boolean editable) {
        public RequiredAirCell {
            Objects.requireNonNull(required, "required");
        }
    }

    @FunctionalInterface
    public interface CellLookup {
        CellState at(int x, int y, int z);
    }

    /**
     * Plans the Behavior_Builderwand replacement scan around the clicked cell.
     * The scan is inclusive of the clicked cell (legacy runs the whole
     * {@code -q..q} range): that placement is the one that fills the cell in
     * front of the clicked face.
     */
    public static List<Placement> planReplacementScan(int cx, int cy, int cz, Axis axis, int radius,
                                                      BlockIdentity anchor, CellLookup world,
                                                      List<InventorySlot> inventory) {
        Objects.requireNonNull(axis, "axis");
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(inventory, "inventory");
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be >= 0");
        }
        List<Placement> placements = new ArrayList<>();
        // Simulated per-slot remaining counts: legacy ST.use consumes one item
        // per placed cell, so a spent slot drops out before earlier slots.
        Map<Integer, Integer> remaining = new java.util.HashMap<>();
        for (InventorySlot stack : inventory) {
            remaining.put(stack.slot(), stack.count());
        }
        int[] xs = axis == Axis.X ? new int[] {0} : range(-radius, radius);
        int[] ys = axis == Axis.Y ? new int[] {0} : range(-radius, radius);
        int[] zs = axis == Axis.Z ? new int[] {0} : range(-radius, radius);
        for (int dx : xs) {
            for (int dy : ys) {
                for (int dz : zs) {
                    int x = cx + dx;
                    int y = cy + dy;
                    int z = cz + dz;
                    CellState cell = world.at(x, y, z);
                    if (!cell.identity().matchesCellOf(anchor)) {
                        continue;
                    }
                    if (!cell.editableTarget() || !cell.editableSupport()) {
                        continue;
                    }
                    if (!cell.placementTargetReplaceable()) {
                        // Both the cell and the cell in front of the clicked face
                        // are occupied, so the placement fails without consuming an
                        // item; it must not claim a reservation ahead of cells that
                        // can still be filled.
                        continue;
                    }
                    int slot = pickSlot(anchor, inventory, remaining);
                    if (slot < 0) {
                        return placements;
                    }
                    remaining.merge(slot, -1, Integer::sum);
                    placements.add(new Placement(x, y, z, slot));
                }
            }
        }
        return placements;
    }

    /**
     * Plans the checkAndSetTarget inventory branch: AIR cells of a structure
     * within {@code |dx|,|dy|,|dz| < 2} of the clicked cell are filled with one
     * exact-matching item each from the inventory (scanned hot end backwards).
     */
    public static List<Placement> planAirFill(int clickX, int clickY, int clickZ,
                                              List<RequiredAirCell> cells,
                                              List<InventorySlot> inventory) {
        Objects.requireNonNull(cells, "cells");
        Objects.requireNonNull(inventory, "inventory");
        List<Placement> placements = new ArrayList<>();
        Map<Integer, Integer> remaining = new HashMap<>();
        for (InventorySlot stack : inventory) {
            remaining.merge(stack.slot(), stack.count(), Integer::sum);
        }
        for (RequiredAirCell cell : cells) {
            if (Math.abs(cell.x() - clickX) >= 2
                || Math.abs(cell.y() - clickY) >= 2
                || Math.abs(cell.z() - clickZ) >= 2) {
                continue;
            }
            if (!cell.replaceable() || !cell.editable()) {
                continue;
            }
            int slot = pickExactSlot(cell.required(), inventory, remaining);
            if (slot < 0) {
                continue;
            }
            remaining.merge(slot, -1, Integer::sum);
            placements.add(new Placement(cell.x(), cell.y(), cell.z(), slot));
        }
        return placements;
    }

    private static int[] range(int from, int to) {
        int[] values = new int[to - from + 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = from + i;
        }
        return values;
    }

    /** Legacy order: scan from the hot end (last slot) backwards; -1 when nothing fits. */
    private static int pickSlot(BlockIdentity anchor, List<InventorySlot> inventory, Map<Integer, Integer> remaining) {
        for (int i = inventory.size() - 1; i >= 0; i--) {
            InventorySlot stack = inventory.get(i);
            if (remaining.getOrDefault(stack.slot(), 0) > 0 && stack.identity().canFillCellsOf(anchor)) {
                return stack.slot();
            }
        }
        return -1;
    }

    /**
     * checkAndSetTarget branch: exact identity equality only. {@code remaining}
     * carries the still-unclaimed count per slot, so several missing cells cannot
     * all be funded from one stack beyond its size (the caller decrements it).
     */
    private static int pickExactSlot(BlockIdentity required, List<InventorySlot> inventory,
                                     Map<Integer, Integer> remaining) {
        for (int i = inventory.size() - 1; i >= 0; i--) {
            InventorySlot stack = inventory.get(i);
            if (remaining.getOrDefault(stack.slot(), 0) > 0
                && stack.identity().blockId().equals(required.blockId())
                && stack.identity().variant().equals(required.variant())) {
                return stack.slot();
            }
        }
        return -1;
    }
}
