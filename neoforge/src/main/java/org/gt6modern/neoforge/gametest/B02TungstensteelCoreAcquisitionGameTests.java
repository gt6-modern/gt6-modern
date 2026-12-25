// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B02CoreAcquisitionGameTestSupport.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Source-paid Tungstensteel workbench acquisition and obtained-host native entry points. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TungstensteelCoreAcquisitionGameTests {
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTungstensteelOreWoodSourceWorkbench(GameTestHelper helper) { runOreWood(helper,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTungstensteelFormingSourceWorkbench(GameTestHelper helper) { runForming(helper,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelShredderGrindsRefinedCopper(GameTestHelper h) { shredderGrindsRefinedCopper(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=400)
    public void paidTungstensteelCrusherCrushesCopperOre(GameTestHelper h) { crusherCrushesCopperOre(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelLatheMakesOakSticks(GameTestHelper h) { latheMakesOakSticks(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2200)
    public void paidTungstensteelSifterSiftsCopperPebbles(GameTestHelper h) { sifterSiftsCopperPebbles(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=600)
    public void paidTungstensteelBuzzsawCutsRedstoneAlloy(GameTestHelper h) { buzzsawCutsRedstoneAlloy(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=500)
    public void paidTungstensteelCompressorMakesDensePlate(GameTestHelper h) { compressorMakesDensePlate(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2600)
    public void paidTungstensteelRollingMillMakesSteelPlate(GameTestHelper h) { rollingMillMakesSteelPlate(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelRollBenderMakesCurvedPlate(GameTestHelper h) { rollBenderMakesCurvedPlate(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelRollFormerMakesRails(GameTestHelper h) { rollFormerMakesRails(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelClusterMillMakesFoil(GameTestHelper h) { clusterMillMakesFoil(h,TUNGSTENSTEEL); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTungstensteelWiremillMakesCopperWire(GameTestHelper h) { wiremillMakesCopperWire(h,TUNGSTENSTEEL); }
}
