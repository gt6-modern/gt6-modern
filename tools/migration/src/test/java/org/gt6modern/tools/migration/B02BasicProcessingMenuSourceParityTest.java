// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
class B02BasicProcessingMenuSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedMachineOpensTheSharedServerAndClientContainers() throws Exception {
        var source=source("gregapi/tileentity/machines/MultiTileEntityBasicMachine.java");
        assertTrue(source.contains("if (isServerSide()) openGUI(aPlayer, aSide)"));
        assertTrue(source.contains("new ContainerClientBasicMachine(aPlayer.inventory, this, mRecipes"));
        assertTrue(source.contains("new ContainerCommonBasicMachine(aPlayer.inventory, this, mRecipes"));
    }
    @Test void sourceDeniesOutputInsertionRestrictsShiftClickAndDisplaysFluidsReadOnly() throws Exception {
        var source=source("gregapi/gui/ContainerCommonBasicMachine.java");
        assertTrue(source.contains(".setCanPut(F)"));
        assertTrue(source.contains("getShiftClickSlotCount() {return mRecipes.mInputItemsCount"));
        assertTrue(source.contains("new Slot_Render"));
        assertTrue(source.contains("Extract using a Tap or Nozzle"));
        assertTrue(source.contains("tUpdate.sendProgressBarUpdate(this, 0"));
    }
    private static String source(String path)throws Exception{return Files.readString(Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/"+path));}
}
