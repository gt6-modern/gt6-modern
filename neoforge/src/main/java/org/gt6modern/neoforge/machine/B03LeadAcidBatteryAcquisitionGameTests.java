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
public final class B03LeadAcidBatteryAcquisitionGameTests {
    private static final B03BatteryAcquisitionTestSupport HARNESS =
        new B03BatteryAcquisitionTestSupport("B03_LEAD_ACID_BATTERY_ACQUISITION", "lead-acid", 20001, 20000);

    private static final Row ULV = new Row(14000, 0, 28116, "Wx B  P  ");
    private static final Row LV = new Row(14001, 1, 28066, " WxPBP B ");
    private static final Row MV = new Row(14002, 2, COPPER_CABLE, "WxWBCBPBP");
    private static final Row HV = new Row(14003, 3, 28716, "WxWBCBBPB");
    private static final Row EV = new Row(14004, 4, 29016, "WPWBCBBBB");

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void existingHeaterPaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void existingBronzeLathePaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void leadAcid14000SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, ULV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void leadAcid14001SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void leadAcid14002SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void leadAcid14003SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void leadAcid14004SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, EV);
    }

}
