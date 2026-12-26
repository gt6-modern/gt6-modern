// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class B03ElectricMotorReversalSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void sourceBase11PersistsReversalAndPaysActualToolDirection() throws Exception {
        var base=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase11Motor.java"));
        assertTrue(base.contains("extends TileEntityBase10EnergyConverter"));
        assertTrue(base.contains("mCounterClockwise = F"));
        assertTrue(base.contains("UT.NBT.setBoolean(aNBT, NBT_REVERSED, mCounterClockwise)"));
        assertTrue(base.contains("if (aNBT.hasKey(NBT_REVERSED)) mCounterClockwise = aNBT.getBoolean(NBT_REVERSED)"));
        var reversed=base.substring(base.indexOf("if (mCounterClockwise)"),base.indexOf("public void addToolTips"));
        assertTrue(reversed.contains("mConRevert  = new TE_Behavior_Energy_Converter(this, aNBT, mStorage, mEnergyIN, mEnergyOUT, tMultiplier, aNBT.getBoolean(NBT_WASTE_ENERGY), F,"));
        assertTrue(reversed.contains("mConverter  = new TE_Behavior_Energy_Converter(this, aNBT, mStorage, mEnergyIN, mEnergyOUT, tMultiplier, aNBT.getBoolean(NBT_WASTE_ENERGY), T,"));
        var monkey=base.substring(base.indexOf("if (aTool.equals(TOOL_monkeywrench))"),base.indexOf("if (aTool.equals(TOOL_magnifyingglass))"));
        for(String token:new String[]{"mStorage.mEnergy = 0","mCounterClockwise = !mCounterClockwise","mConverter = mConRevert",
            "mConRevert = tConverter","aChatReturn.add(mCounterClockwise ? \"Counterclockwise\" : \"Clockwise\")","return 10000;"})
            assertTrue(monkey.contains(token),token);
        var lens=base.substring(base.indexOf("if (aTool.equals(TOOL_magnifyingglass))"),base.indexOf("public boolean onTickCheck"));
        assertTrue(lens.contains("aChatReturn.add(mCounterClockwise ? \"Counterclockwise\" : \"Clockwise\")"));
        assertTrue(lens.contains("return 1;"));assertFalse(lens.contains("mStorage.mEnergy ="));
        var converter=Files.readString(legacy("gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java"));
        assertTrue(converter.contains("public byte mFactor = 1"));
        assertTrue(converter.contains("if (aNegativeOutput) mFactor = -1"));
        assertTrue(converter.contains("aNegative ? -tOutput*mFactor : tOutput*mFactor, mMultiplier"));
        var input=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java"));
        assertTrue(input.contains("if (aDoInject) mNegativeInput = (aSize < 0);"));
        assertFalse(input.substring(input.indexOf("public void readFromNBT2"),input.indexOf("public void readEnergyBehavior")).contains("mNegativeInput"));
    }
    private static Path legacy(String p){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/").resolve(p);}
}
