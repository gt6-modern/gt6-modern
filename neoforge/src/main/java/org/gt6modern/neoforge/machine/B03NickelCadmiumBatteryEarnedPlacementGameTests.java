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
public final class B03NickelCadmiumBatteryEarnedPlacementGameTests {
    private static final B03BatteryEarnedPlacementTestSupport HARNESS =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.NICKEL_CADMIUM);

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14020EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 0, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14021EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 1, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14022EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, MV_TIER, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14023EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 3, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14024EarnedPlacement(GameTestHelper helper) { HARNESS.earned(helper, 4, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14022BothAnnealedHigherCircuit(GameTestHelper helper) { HARNESS.earned(helper, MV_TIER, true); }

}
