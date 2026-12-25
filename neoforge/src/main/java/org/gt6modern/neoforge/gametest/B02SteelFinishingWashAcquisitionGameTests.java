// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static org.gt6modern.neoforge.gametest.B02FinishingWashAcquisitionGameTestSupport.*;

/** Exact Steel paid source acquisition and processing through the shared native witness. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelFinishingWashAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void steelFinishingWashSourceAssemblyBaseline(GameTestHelper helper) {
        sourceAssemblyBaseline(helper, BRONZE, STEEL);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 600)
    public void paidSteelSluiceFeedsPaidSteelCentrifuge(GameTestHelper helper) {
        paidSluiceFeedsPaidCentrifuge(helper, STEEL);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void paidSteelSanderSharpensCopper(GameTestHelper helper) {
        paidSanderSharpensCopper(helper, STEEL);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void paidSteelPressureWasherDebarksCherry(GameTestHelper helper) {
        paidPressureWasherDebarksCherry(helper, STEEL);
    }
}
