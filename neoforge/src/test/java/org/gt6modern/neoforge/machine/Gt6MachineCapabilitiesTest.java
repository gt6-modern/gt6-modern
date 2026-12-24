// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * P12-G03 S4 gap 5: the drill-only capability filter must not widen the
 * automation surface of the other {@code MULTIBLOCK_PROCESSOR} machines. The
 * NeoForge registration is per BlockEntity type, so this entry-based predicate
 * is what keeps the Coke Oven's handlers null (D156).
 */
class Gt6MachineCapabilitiesTest {

    @Test
    void onlyTheBedrockDrillExposesTheFamilyHandlers() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        assertTrue(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(
            catalog.get(NamespacedId.parse("gt6modern:machine/multiblock_processor/17999"))
                .orElseThrow()),
            "legacy 17999 owns the RU input, the lubricant tank and the output slot");
        assertFalse(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(
            catalog.get(NamespacedId.parse("gt6modern:machine/multiblock_processor/17000"))
                .orElseThrow()),
            "the coke oven keeps its previous null handlers");
        assertFalse(Gt6MachineCapabilities.exposesBedrockDrillCapabilities(null));
    }
    @Test
    void onlyFortyFourSourceFluidBurningBoxesPublishWorldFuelCapability(){
        var catalog=MachineCatalog.loadDefault();
        var actual=catalog.entries().stream().filter(Gt6MachineCapabilities::exposesLiquidBurningBoxFuelCapabilities)
            .map(org.gt6modern.core.machine.MachineCatalogEntry::legacyId).collect(java.util.stream.Collectors.toSet());
        var expected=new java.util.HashSet<Integer>();
        for(int id:new int[]{1402,1403,1404,1405,1406,1407,1408,1409,1410,1411,1412}){
            expected.add(id);expected.add(id+50);expected.add(id+200);expected.add(id+250);
        }
        org.junit.jupiter.api.Assertions.assertEquals(expected,actual);
        for(int id:new int[]{1102,1199,1202,1600,1651,9103}){
            for(var row:catalog.getByLegacyId(id))
                assertFalse(Gt6MachineCapabilities.exposesLiquidBurningBoxFuelCapabilities(row),"unrelated host "+id);
        }
        assertFalse(Gt6MachineCapabilities.exposesLiquidBurningBoxFuelCapabilities(null));
    }
    @Test
    void onlyTwentySixSourceFluidBedHostsPublishPairedFuelCapabilities(){
        var actual=MachineCatalog.loadDefault().entries().stream().filter(Gt6MachineCapabilities::exposesFluidBedBurningBoxCapabilities)
            .map(org.gt6modern.core.machine.MachineCatalogEntry::legacyId).collect(java.util.stream.Collectors.toSet());
        var expected=new java.util.HashSet<Integer>();
        for(int id=9000;id<=9012;id++){expected.add(id);expected.add(id+50);}
        org.junit.jupiter.api.Assertions.assertEquals(expected,actual);
        assertFalse(Gt6MachineCapabilities.exposesFluidBedBurningBoxCapabilities(null));
    }
}
