// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static org.gt6modern.neoforge.gametest.B02FinishingWashAcquisitionGameTestSupport.*;

/** Exact Titanium paid source acquisition and processing through the shared native witness. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TitaniumFinishingWashAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void titaniumFinishingWashSourceAssemblyBaseline(GameTestHelper helper) {
        sourceAssemblyBaseline(helper, STEEL, TITANIUM);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 600)
    public void paidTitaniumSluiceFeedsPaidTitaniumCentrifuge(GameTestHelper helper) {
        paidSluiceFeedsPaidCentrifuge(helper, TITANIUM);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void paidTitaniumSanderSharpensCopper(GameTestHelper helper) {
        paidSanderSharpensCopper(helper, TITANIUM);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void paidTitaniumPressureWasherDebarksCherry(GameTestHelper helper) {
        paidPressureWasherDebarksCherry(helper, TITANIUM);
    }
}
