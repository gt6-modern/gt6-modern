// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class DrinkFluidCatalogTest {
    @Test
    void runtimeResolvesOwnedAliasesAndExistingVanillaWaterReplacement() {
        var catalog = DrinkFluidCatalog.loadDefault();
        var coconutId = CompleteFluidCatalog.loadDefault().resolveLegacyName("coconutmilk").orElseThrow().id();
        var coconut = catalog.find(coconutId).orElseThrow();
        assertEquals(6, coconut.nutrition());
        assertEquals(0.8F, coconut.saturation());
        assertEquals(20, coconut.trackers().sugar());
        assertEquals(411, coconut.sourceLine());
        assertEquals(new DrinkFluidDefinition.Effect("Potion.damageBoost.id", 200, 1, 25), coconut.effects().getFirst());
        assertTrue(catalog.find(FluidId.parse("minecraft:water")).orElseThrow().extinguish());
        assertTrue(catalog.find(CompleteFluidCatalog.loadDefault().resolveLegacyName("milk").orElseThrow().id())
            .orElseThrow().milk());
        assertTrue(catalog.find(FluidId.gt6Modern("molten_copper")).isEmpty());
        assertTrue(catalog.find(FluidId.parse("binnie:uninstalled_drink")).isEmpty());
    }
}
