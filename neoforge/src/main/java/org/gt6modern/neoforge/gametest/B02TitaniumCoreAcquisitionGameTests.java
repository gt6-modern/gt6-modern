// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.gt6modern.neoforge.gametest.B02CoreAcquisitionGameTestSupport.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Source-paid Titanium workbench acquisition and obtained-host native entry points. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TitaniumCoreAcquisitionGameTests {
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTitaniumOreWoodSourceWorkbench(GameTestHelper helper) { runOreWood(helper,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTitaniumFormingSourceWorkbench(GameTestHelper helper) { runForming(helper,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumShredderGrindsRefinedCopper(GameTestHelper h) { shredderGrindsRefinedCopper(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=400)
    public void paidTitaniumCrusherCrushesCopperOre(GameTestHelper h) { crusherCrushesCopperOre(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumLatheMakesOakSticks(GameTestHelper h) { latheMakesOakSticks(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2200)
    public void paidTitaniumSifterSiftsCopperPebbles(GameTestHelper h) { sifterSiftsCopperPebbles(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=600)
    public void paidTitaniumBuzzsawCutsRedstoneAlloy(GameTestHelper h) { buzzsawCutsRedstoneAlloy(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=500)
    public void paidTitaniumCompressorMakesDensePlate(GameTestHelper h) { compressorMakesDensePlate(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2600)
    public void paidTitaniumRollingMillMakesSteelPlate(GameTestHelper h) { rollingMillMakesSteelPlate(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumRollBenderMakesCurvedPlate(GameTestHelper h) { rollBenderMakesCurvedPlate(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumRollFormerMakesRails(GameTestHelper h) { rollFormerMakesRails(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumClusterMillMakesFoil(GameTestHelper h) { clusterMillMakesFoil(h,TITANIUM); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumWiremillMakesCopperWire(GameTestHelper h) { wiremillMakesCopperWire(h,TITANIUM); }
}
