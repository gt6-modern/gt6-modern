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
public final class B03LithiumCobaltBatteryAcquisitionGameTests {
    private static final B03BatteryAcquisitionTestSupport HARNESS =
        new B03BatteryAcquisitionTestSupport("B03_LITHIUM_COBALT_BATTERY_ACQUISITION", "lithium-cobalt", 20007, 20006);

    private static final Row ULV = new Row(14030, 2, 28116, "Wx BC P  ");
    private static final Row LV = new Row(14031, 3, 28066, "CWxPBP B ");
    private static final Row MV = new Row(14032, 4, COPPER_CABLE, "WxWBCBPBP");
    private static final Row HV = new Row(14033, 5, 28716, "WxWBCBBPB");
    private static final Row EV = new Row(14034, 6, 29016, "WPWBCBBBB");

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobaltExistingHeaterPaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobaltExistingBronzeLathePaidControl(GameTestHelper helper) {
        HARNESS.positive(helper, false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14030SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, ULV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14031SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14032SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14033SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14034SourceAcquisition(GameTestHelper helper) {
        HARNESS.diagnose(helper, EV);
    }

}
