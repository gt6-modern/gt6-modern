// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03BatteryAcquisitionTestSupport.COPPER_CABLE;
import static org.gt6modern.neoforge.machine.B03BatteryAcquisitionTestSupport.TEMPLATE;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.B03BatteryAcquisitionTestSupport.Row;

/** Named native source workbench fixtures; chemistry-specific source rows only. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03AlkalineBatteryAcquisitionGameTests {
    private static final B03BatteryAcquisitionTestSupport HARNESS =
        new B03BatteryAcquisitionTestSupport("B03_ALKALINE_BATTERY_ACQUISITION", "alkaline", 20003, 20002);

    private static final Row ULV = new Row(14010, 0, 28116, "Wx B  P  ");
    private static final Row LV = new Row(14011, 1, 28066, " WxPBP B ");
    private static final Row MV = new Row(14012, 2, COPPER_CABLE, "WxWBCBPBP");
    private static final Row HV = new Row(14013, 3, 28716, "WxWBCBBPB");
    private static final Row EV = new Row(14014, 4, 29016, "WPWBCBBBB");

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkalineExistingHeaterPaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkalineExistingBronzeLathePaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkaline14010SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, ULV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkaline14011SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkaline14012SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkaline14013SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void alkaline14014SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, EV);
    }

}
