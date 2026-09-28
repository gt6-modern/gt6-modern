// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.tool.BuilderWandPlan.Axis;
import org.gt6modern.core.tool.BuilderWandPlan.BlockIdentity;
import org.gt6modern.core.tool.BuilderWandPlan.CellState;
import org.gt6modern.core.tool.BuilderWandPlan.InventorySlot;
import org.gt6modern.core.tool.BuilderWandPlan.Placement;
import org.junit.jupiter.api.Test;

class BuilderWandPlanTest {

    private static BlockIdentity plain(String blockId, String variant) {
        return BlockIdentity.plain(blockId, variant);
    }

    private static BlockIdentity metaType(String blockId, String variant, String familyBase,
                                          boolean wall, boolean slab, boolean stair) {
        return BlockIdentity.metaType(blockId, variant, familyBase, wall, slab, stair);
    }

    /** Simple world map keyed by "x,y,z" with per-cell edit flags folded into CellState. */
    private static final class World {
        final Map<String, CellState> cells = new HashMap<>();

        void put(int x, int y, int z, CellState state) {
            cells.put(x + "," + y + "," + z, state);
        }

        CellState at(int x, int y, int z) {
            return cells.getOrDefault(x + "," + y + "," + z,
                new CellState(plain("minecraft:stone", ""), false, false, false));
        }
    }

    @Test
    void scanCoversACubeAroundTheAnchorFlattenedAlongTheFaceAxis() {
        // Axis Y (clicked on top face): the Y loop is pinned to 0, so only XZ plane cells count.
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                world.put(10 + x, 5, 10 + z, new CellState(anchor, true, true, true));
            }
        }
        // Same block one layer up must be ignored (Y axis is pinned).
        world.put(10, 6, 10, new CellState(anchor, true, true, true));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 2, anchor,
            world::at, List.of(new InventorySlot(3, anchor, 99)));

        // Legacy scans the cube inclusively (Behavior_Builderwand L89-92), and a
        // placement aimed at the non-replaceable clicked cell is redirected to the
        // cell in front of the clicked face (BlockPlaceContext L27-L28, L51-L52),
        // so the anchor cell is the placement that fills the hole in front of the
        // click and must be planned too.
        assertEquals(25, plan.size(), "the full 5x5 face plane including the clicked anchor cell");
        assertEquals(1, plan.stream().filter(p -> p.x() == 10 && p.y() == 5 && p.z() == 10).count(),
            "the clicked anchor cell is planned exactly once");
        assertTrue(plan.stream().noneMatch(p -> p.y() != 5), "face axis stays pinned");
    }

    @Test
    void radiusZeroOnlyConsidersTheImmediateNeighbours() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        world.put(11, 5, 10, new CellState(anchor, true, true, true));
        world.put(13, 5, 10, new CellState(anchor, true, true, true));

        // Axis Z flattens the Z loop, so the X offsets spread across the scan plane.
        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Z, 1, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 9)));

        assertEquals(1, plan.size());
        assertEquals(new Placement(11, 5, 10, 0), plan.get(0));
    }

    @Test
    void cellsOnlyMatchWhenBlockAndVariantAgree() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        world.put(9, 5, 10, new CellState(anchor, true, true, true));
        world.put(11, 5, 10, new CellState(plain("gt6modern:stone_bricks", "cracked"), true, true, true));
        world.put(10, 5, 9, new CellState(plain("gt6modern:andesite", ""), true, true, true));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 9)));

        assertEquals(1, plan.size(),
            "only the exact block+variant match is planned; variant-mismatched and different blocks are skipped");
        assertEquals(new Placement(9, 5, 10, 0), plan.get(0));
    }

    @Test
    void extendedMetaBlocksMatchAcrossVariants() {
        World world = new World();
        BlockIdentity anchor = BlockIdentity.extendedMeta("gt6modern:gt_frame", "frame_box");
        world.put(11, 5, 10, new CellState(BlockIdentity.extendedMeta("gt6modern:gt_frame", "frame_pipe"), true, true, true));
        world.put(9, 5, 10, new CellState(plain("gt6modern:gt_frame", "frame_lamp"), true, true, true));

        // Axis Z flattens the Z loop, so the X offsets spread across the scan plane.
        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Z, 1, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 9)));

        assertEquals(1, plan.size());
        assertEquals(new Placement(11, 5, 10, 0), plan.get(0));
    }

    @Test
    void inventoryIsScannedFromTheHotEndBackwards() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        world.put(11, 5, 10, new CellState(anchor, true, true, true));
        world.put(10, 5, 11, new CellState(anchor, true, true, true));
        List<InventorySlot> inventory = List.of(
            new InventorySlot(0, anchor, 5),
            new InventorySlot(7, plain("gt6modern:dirt", ""), 64),
            new InventorySlot(8, anchor, 2));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, inventory);

        assertEquals(2, plan.size());
        assertEquals(8, plan.get(0).slot(), "first pick takes the last matching slot");
        assertEquals(8, plan.get(1).slot(), "the same slot keeps serving while it still has items");
    }

    @Test
    void slotExhaustionFallsThroughToEarlierSlots() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        world.put(11, 5, 10, new CellState(anchor, true, true, true));
        world.put(10, 5, 11, new CellState(anchor, true, true, true));
        List<InventorySlot> inventory = List.of(
            new InventorySlot(2, anchor, 1),
            new InventorySlot(5, anchor, 1));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, inventory);

        assertEquals(2, plan.size());
        assertEquals(5, plan.get(0).slot(), "hot end first");
        assertEquals(2, plan.get(1).slot(), "then the earlier slot once the hot one is spent");
    }

    @Test
    void metaTypeFamilyStacksFillFamilyCellsOfTheSameKind() {
        World world = new World();
        // Legacy BlockMetaType: the clicked cell is a GT slab; the inventory holds the
        // equivalent slab item keyed by the same family base and kind flags.
        BlockIdentity anchor = metaType("gt6modern:concrete_slab", "gray", "concrete", false, true, false);
        world.put(11, 5, 10, new CellState(anchor, true, true, true));
        BlockIdentity wallStack = metaType("gt6modern:concrete_wall_item", "gray", "concrete", true, false, false);
        BlockIdentity slabStack = metaType("gt6modern:concrete_slab_item", "gray", "concrete", false, true, false);

        List<Placement> slabPlan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, List.of(new InventorySlot(1, slabStack, 4)));
        assertEquals(1, slabPlan.size(), "same family + same kind fills the cell");

        List<Placement> wallPlan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, List.of(new InventorySlot(1, wallStack, 4)));
        assertTrue(wallPlan.isEmpty(), "same family but wall kind must not fill a slab cell");
    }

    @Test
    void nonEditableCellsAreSkipped() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        world.put(11, 5, 10, new CellState(anchor, true, false, true));
        world.put(12, 5, 10, new CellState(anchor, true, true, false));
        world.put(10, 5, 11, new CellState(anchor, true, true, true));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 9)));

        assertEquals(1, plan.size(), "target edit check and support edit check both gate placement");
        assertEquals(new Placement(10, 5, 11, 0), plan.get(0));
    }

    @Test
    void anchorCellIsPlannedBecauseThePlacementLandsInFrontOfTheClick() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        // Only the clicked anchor cell carries the anchor identity; the cell in
        // front of the clicked face (its outward cell) is air.
        world.put(10, 5, 10, new CellState(anchor, true, true, true));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 0, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 1)));

        assertEquals(List.of(new Placement(10, 5, 10, 0)), plan,
            "radius 0 still plans the anchor cell: BlockItem.place fills the cell in front of the click");
    }

    @Test
    void occupiedOutwardCellIsNotReservedSoLaterCellsStayFunded() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        // (9,5,10): the cell in front of it (its outward cell) is occupied, so a
        // placement there fails without consuming the item.
        world.put(9, 5, 10, new CellState(anchor, false, true, true));
        // The anchor cell's outward cell is occupied too (a wall two blocks deep).
        world.put(10, 5, 10, new CellState(anchor, false, true, true));
        world.put(11, 5, 10, new CellState(anchor, true, true, true));

        List<Placement> plan = BuilderWandPlan.planReplacementScan(10, 5, 10, Axis.Y, 1, anchor,
            world::at, List.of(new InventorySlot(4, anchor, 1)));

        assertEquals(List.of(new Placement(11, 5, 10, 4)), plan,
            "the single blocking item funds the only cell whose outward cell is empty");
    }

    @Test
    void radiusFourScansEightyOneCellsSoNoFixedExecutionCapMayTruncateThePlan() {
        World world = new World();
        BlockIdentity anchor = plain("gt6modern:stone_bricks", "");
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                world.put(20 + dx, 5, 20 + dz, new CellState(anchor, true, true, true));
            }
        }

        // Legacy bounds a use only by the quality-derived plane (L86, L89-91) and
        // by inventory/durability: quality 3 gives q = 4 and a 9x9 face plane.
        List<Placement> plan = BuilderWandPlan.planReplacementScan(20, 5, 20, Axis.Y, 4, anchor,
            world::at, List.of(new InventorySlot(0, anchor, 999)));

        assertEquals(81, plan.size(), "q = 4 plans the whole 9x9 face plane");
    }

    @Test
    void airFillOnlyTouchesCellsAdjacentToTheClickAndConsumesExactMatches() {
        BlockIdentity required = plain("gt6modern:casing_bronze", "");
        BuilderWandPlan.RequiredAirCell near =
            new BuilderWandPlan.RequiredAirCell(10, 6, 10, required, true, true);
        BuilderWandPlan.RequiredAirCell far =
            new BuilderWandPlan.RequiredAirCell(13, 6, 10, required, true, true);
        BuilderWandPlan.RequiredAirCell notReplaceable =
            new BuilderWandPlan.RequiredAirCell(10, 4, 10, required, false, true);
        BuilderWandPlan.RequiredAirCell notEditable =
            new BuilderWandPlan.RequiredAirCell(10, 6, 12, required, true, false);

        List<Placement> plan = BuilderWandPlan.planAirFill(10, 5, 10,
            List.of(near, far, notReplaceable, notEditable),
            List.of(new InventorySlot(4, required, 10)));

        assertEquals(1, plan.size(), "only replaceable, editable cells within 1 of the click");
        assertEquals(new Placement(10, 6, 10, 4), plan.get(0));
    }

    @Test
    void airFillSkipsCellsTheInventoryCannotCover() {
        BlockIdentity required = plain("gt6modern:casing_bronze", "");
        List<Placement> plan = BuilderWandPlan.planAirFill(10, 5, 10,
            List.of(new BuilderWandPlan.RequiredAirCell(10, 6, 10, required, true, true)),
            List.of(new InventorySlot(4, plain("gt6modern:casing_steel", ""), 10)));
        assertTrue(plan.isEmpty());
    }

    @Test
    void airFillExhaustsAStackBeforeFallingThroughToEarlierSlots() {
        BlockIdentity required = plain("gt6modern:casing_bronze", "");
        List<BuilderWandPlan.RequiredAirCell> cells = List.of(
            new BuilderWandPlan.RequiredAirCell(10, 6, 10, required, true, true),
            new BuilderWandPlan.RequiredAirCell(10, 6, 11, required, true, true),
            new BuilderWandPlan.RequiredAirCell(11, 6, 10, required, true, true));

        // Hot-end slot 9 holds one casing, slot 2 holds two more: the plan must
        // consume slot 9 once, then fall through instead of funding every cell
        // from the same (already empty) slot.
        List<Placement> plan = BuilderWandPlan.planAirFill(10, 5, 10, cells, List.of(
            new InventorySlot(2, required, 2),
            new InventorySlot(9, required, 1)));

        assertEquals(3, plan.size(), "every missing cell is funded");
        assertEquals(List.of(9, 2, 2), plan.stream().map(Placement::slot).toList(),
            "hot-end first, then the earlier stack after exhaustion");
    }
}
