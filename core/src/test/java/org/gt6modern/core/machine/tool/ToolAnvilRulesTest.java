// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class ToolAnvilRulesTest {
    @Test void all35SourceRegistrationsKeepTheirExactLongDurability() {
        // Loader_MultiTileEntities.java2185–2219, literal NBT_DURABILITY rather than tool-material stats.
        long[][] expected = {
            {32025,10000},{32095,100000},{32026,100000},{32027,100000},{32050,800000},
            {32028,1000000},{32106,1000000},{32107,2000000},{32029,2000000},{32030,7500000},
            {32031,10000000},{32071,12500000},{32092,20000000},{32032,25000000},{32033,25000000},
            {32034,30000000},{32035,40000000},{32036,50000000},{32037,70000000},{32038,80000000},
            {32039,90000000},{32091,100000000},{32040,100000000},{32088,150000000},{32041,200000000},
            {32042,300000000},{32043,400000000},{32044,1000000000},{32045,2000000000},
            {32046,10000000000L},{32047,100000000000L},{32048,1000000000000L},
            {32049,1000000000000L},{32068,2000000000000L},{32069,1000000000000000L}
        };
        var actualIds = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.legacyClass().equals("MultiTileEntityAnvil"))
            .map(entry -> entry.legacyId()).collect(Collectors.toSet());
        assertEquals(35, actualIds.size());
        assertEquals(Arrays.stream(expected).map(row -> (int) row[0]).collect(Collectors.toSet()), actualIds);
        assertAll(Arrays.stream(expected).map(row -> () -> assertEquals(row[1],
            ToolAnvilRules.initialDurability((int) row[0]), "source anvil" + row[0])));
    }
    @Test void sourceMinimumAndFatigueHasteApplyAfterCeilingQuarterWork() {
        assertAll(
            () -> assertEquals(10000, ToolAnvilRules.actionWork(512, 1, 1)),
            () -> assertEquals(10001, ToolAnvilRules.actionWork(40001, 1, 1)),
            () -> assertEquals(15002, ToolAnvilRules.actionWork(40001, 3, 2)),
            () -> assertEquals(5000, ToolAnvilRules.actionWork(1, 1, 2)));
    }
}
