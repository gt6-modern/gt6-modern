// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ToolMoldShapeTest {
    @Test void everySourceRecipeFamilySurvivesRotations() {
        // Independent source prototypes from MultiTileEntityMold628–842, i=j=0 where shifted.
        family("tool_head_builderwand", 0b00100_11111_01110_01010_00000);
        family("billet", 0b00000_00110_01111_01111_00110);
        family("tool_head_raw_plow", bits(0,1,2,3,5,6,7,8,10,11,12,13,14,15,16,17,18,20,21,22,23));
        family("stick_long", bits(4,8,12,16,20));
        family("casing_small", bits(0,1,2,4,5,6,7,9,10,11,12,14,19,20,21,22));
        family("gear_gt", bits(0,2,4,6,7,8,10,11,13,14,16,17,18,20,22,24));
        family("gear_gt_small", bits(1,3,5,6,7,8,9,11,13,15,16,17,18,19,21,23));
        family("tool_head_raw_axe_double", bits(0,1,2,5,6,10,11,15,16,20,21,22));
        family("tool_head_hammer", bits(0,1,2,5,6,7,10,12,15,16,17,20,21,22));
        family("stick", bits(0,5,10,15,20));
        family("tool_head_raw_chisel", bits(0,1,2,6,11,16,21));
        family("tool_head_file", bits(0,1,2,5,6,7,10,11,12,16,21));
        family("tool_head_raw_sword", bits(1,5,6,7,10,11,12,15,16,17,20,21,22));
        family("tool_head_raw_arrow", bits(1,6,10,11,12));
        family("tool_head_raw_axe", bits(0,1,2,5,6,7,10));
        family("chunk_gt", bits(0,1,5,6));
        family("ring", bits(0,1,2,5,7,10,11,12));
        family("plate_tiny", bits(0,1,2,5,6,7,10,11,12));
        family("bolt", bits(0,5));
        family("tool_head_raw_shovel", bits(1,5,6,7,10,11,12,15,16,17));
        family("tool_head_raw_spade", bits(0,1,2,5,6,7,10,11,12,15,17));
        family("tool_head_raw_universal_spade", bits(1,5,6,7,10,11,15,16,17));
        family("tool_head_screwdriver", bits(0,5,10,15));
        family("tool_head_raw_pickaxe", bits(1,5,10,15,21));
        family("tool_head_raw_saw", bits(0,1,5,6,10,11,15,16,20,21));
        family("tool_head_raw_sense", bits(0,1,5,6,10,11,15,16,21));
    }
    private static int bits(int... positions) {
        int result = 0;
        for (int position : positions) result |= 1 << position;
        return result;
    }
    private static void family(String expected, int mask) {
        for (int turn = 0; turn < 4; turn++) {
            assertEquals(expected, ToolMoldShape.form(mask));
            mask = ToolMoldShape.rotate(mask);
        }
    }
    @Test void unrecognizedShapeCountsNuggetsWhileZeroHasNoRecipe() {
        assertEquals("nugget", ToolMoldShape.form(1));
        assertEquals(72072000L, ToolMoldShape.requiredUnits(1));
        assertEquals(144144000L, ToolMoldShape.requiredUnits(1 | (1 << 24)));
        assertNull(ToolMoldShape.form(0));
        assertEquals(0, ToolMoldShape.requiredUnits(0));
    }
    @Test void sourcePlateAndThreeColumnIngotHaveExactMaterialAmounts() {
        assertEquals("plate", ToolMoldShape.form(0x1ffffff));
        assertEquals(648648000L, ToolMoldShape.requiredUnits(0x1ffffff));
        assertEquals("ingot", ToolMoldShape.form(0b00111_00111_00111_00111_00111));
        assertEquals(648648000L, ToolMoldShape.requiredUnits(0b00111_00111_00111_00111_00111));
    }
    @Test void sourceRotationMovesCornerToCornerAndPreservesAsymmetricRecipe() {
        assertEquals(1 << 4, ToolMoldShape.rotate(1));
        int hoe = (1 << 1) | (1 << 2) | (1 << 5) | (1 << 6) | (1 << 7);
        for (int turn = 0; turn < 4; turn++) {
            assertEquals("tool_head_raw_hoe", ToolMoldShape.form(hoe));
            hoe = ToolMoldShape.rotate(hoe);
        }
        assertEquals((1 << 1) | (1 << 2) | (1 << 5) | (1 << 6) | (1 << 7), hoe);
    }
}
