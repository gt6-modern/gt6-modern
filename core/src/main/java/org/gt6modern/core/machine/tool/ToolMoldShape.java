// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source 5x5 casting-mask recipes, independent of block interaction coordinates. */
public final class ToolMoldShape {
    private static final int MASK = (1 << 25) - 1;
    private static final Map<Integer, String> RECIPES = recipes();
    private ToolMoldShape() {}
    public static String form(int mask) { return mask == 0 ? null : RECIPES.getOrDefault(mask & MASK, "nugget"); }
    public static long requiredUnits(int mask) {
        String form = form(mask);
        if (form == null) return 0;
        return "nugget".equals(form) ? Integer.bitCount(mask & MASK) * (MaterialAmount.UNITS_PER_WHOLE / 9)
            : RuleMaterialProfiles.formAmount(form).units();
    }
    /** Source index x*5+z rotates to z*5+(4-x). */
    public static int rotate(int mask) {
        int result = 0;
        for (int position = 0; position < 25; position++) {
            if ((mask & (1 << position)) != 0) result |= 1 << ((position % 5) * 5 + 4 - position / 5);
        }
        return result;
    }
    private static int mirror(int mask) {
        int result = 0;
        for (int position = 0; position < 25; position++) {
            if ((mask & (1 << position)) != 0) result |= 1 << ((position / 5) * 5 + 4 - position % 5);
        }
        return result;
    }
    private static int bits(int... positions) {
        int result = 0;
        for (int position : positions) result |= 1 << position;
        return result;
    }
    private static void add(Map<Integer, String> recipes, String form, int mask) {
        for (int turn = 0; turn < 4; turn++) {
            put(recipes, mask, form);
            put(recipes, mirror(mask), form);
            mask = rotate(mask);
        }
    }
    private static void put(Map<Integer, String> recipes, int mask, String form) {
        String previous = recipes.putIfAbsent(mask, form);
        if (previous != null && !previous.equals(form)) throw new IllegalStateException("Conflicting source mold recipes");
    }
    /** Full pinned MultiTileEntityMold628–922 table, preserving every source shift plus D4 symmetry. */
    private static Map<Integer, String> recipes() {
        Map<Integer, String> result = new LinkedHashMap<>();
        add(result, "tool_head_builderwand", 0b00100_11111_01110_01010_00000);
        add(result, "tool_head_builderwand", 0b00000_00100_11111_01110_01010);
        add(result, "billet", 0b00000_00110_01111_01111_00110);
        add(result, "billet", 0b00000_01100_11110_11110_01100);
        add(result, "billet", 0b00110_01111_01111_00110_00000);
        add(result, "billet", 0b01100_11110_11110_01100_00000);
        add(result, "tool_head_raw_plow", bits(0,1,2,3,5,6,7,8,10,11,12,13,14,15,16,17,18,20,21,22,23));
        add(result, "stick_long", bits(4,8,12,16,20));
        add(result, "plate", MASK);
        add(result, "casing_small", bits(0,1,2,4,5,6,7,9,10,11,12,14,19,20,21,22));
        add(result, "gear_gt", bits(0,2,4,6,7,8,10,11,13,14,16,17,18,20,22,24));
        add(result, "gear_gt_small", bits(1,3,5,6,7,8,9,11,13,15,16,17,18,19,21,23));
        for (int i = 0; i < 3; i++) {
            add(result, "ingot", bits(0,1,2,5,6,7,10,11,12,15,16,17,20,21,22) << i);
            add(result, "tool_head_raw_axe_double", bits(0,1,2,5,6,10,11,15,16,20,21,22) << i);
            add(result, "tool_head_hammer", bits(0,1,2,5,6,7,10,12,15,16,17,20,21,22) << i);
            add(result, "stick", bits(0,5,10,15,20) << i);
            add(result, "tool_head_raw_chisel", bits(0,1,2,6,11,16,21) << i);
            add(result, "tool_head_file", bits(0,1,2,5,6,7,10,11,12,16,21) << i);
            add(result, "tool_head_raw_sword", bits(1,5,6,7,10,11,12,15,16,17,20,21,22) << i);
            for (int j = 0; j < 4; j++) {
                add(result, "tool_head_raw_hoe", bits(1,2,5,6,7) << (i + j * 5));
            }
            for (int j = 0; j < 3; j++) {
                int shift = i + j * 5;
                add(result, "tool_head_raw_arrow", bits(1,6,10,11,12) << shift);
                add(result, "tool_head_raw_axe", bits(0,1,2,5,6,7,10) << shift);
                add(result, "chunk_gt", bits(0,1,5,6) << shift);
                add(result, "ring", bits(0,1,2,5,7,10,11,12) << shift);
                add(result, "plate_tiny", bits(0,1,2,5,6,7,10,11,12) << shift);
                add(result, "bolt", bits(0,5) << shift);
            }
            for (int j = 0; j < 2; j++) {
                int shift = i + j * 5;
                add(result, "tool_head_raw_shovel", bits(1,5,6,7,10,11,12,15,16,17) << shift);
                add(result, "tool_head_raw_spade", bits(0,1,2,5,6,7,10,11,12,15,17) << shift);
                add(result, "tool_head_raw_universal_spade", bits(1,5,6,7,10,11,15,16,17) << shift);
                add(result, "tool_head_screwdriver", bits(0,5,10,15) << shift);
            }
        }
        for (int i = 0; i < 4; i++) {
            add(result, "tool_head_raw_pickaxe", bits(1,5,10,15,21) << i);
            add(result, "tool_head_raw_saw", bits(0,1,5,6,10,11,15,16,20,21) << i);
            add(result, "tool_head_raw_sense", bits(0,1,5,6,10,11,15,16,21) << i);
        }
        return Collections.unmodifiableMap(result);
    }
}
