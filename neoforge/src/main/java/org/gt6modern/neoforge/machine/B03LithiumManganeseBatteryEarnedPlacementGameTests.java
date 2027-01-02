// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03BatteryEarnedPlacementTestSupport.MV_TIER;
import static org.gt6modern.neoforge.machine.B03BatteryEarnedPlacementTestSupport.TEMPLATE;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LithiumManganeseBatteryEarnedPlacementGameTests {
    private static final B03BatteryEarnedPlacementTestSupport HARNESS =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.LITHIUM_MANGANESE);

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14040EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 0, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14040ShiftedEarnedPlacement(GameTestHelper helper) { HARNESS.earnedShiftedUlv(helper); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14041EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 1, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14042EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, MV_TIER, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14043EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 3, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14044EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 4, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumManganese14042BothAnnealedHigherCircuit(GameTestHelper helper) { HARNESS.earned(helper, MV_TIER, true); }

}
