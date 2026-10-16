// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ItemBarrelBoxVariantTest {
    @Test void exactHistoricalSeventeenWithoutNewRegistrations() {
        assertEquals(17, ItemBarrelBoxVariant.values().length);
        assertEquals(17, MachineCatalog.loadDefault().entries().stream().filter(e -> ItemBarrelBoxVariant.forEntry(e).isPresent()).count());
        assertEquals(13, Arrays.stream(ItemBarrelBoxVariant.values()).filter(v -> !v.box()).count());
        assertEquals(15, Arrays.stream(ItemBarrelBoxVariant.values()).filter(ItemBarrelBoxVariant::nativeRecipe).count());
        for (var v : ItemBarrelBoxVariant.values()) {
            assertEquals(v, ItemBarrelBoxVariant.forEntry(v.entry()).orElseThrow());
            assertEquals(v.capacity(), v.entry().capacity()); assertEquals(v.hardness(), Float.parseFloat(v.entry().hardness()));
            assertEquals(v.hardness(), Float.parseFloat(v.entry().resistance()));
            assertEquals(v.fire(), (v.entry().flammability().isBlank() || v.entry().flammability().equals("-")) ? 0 : Integer.parseInt(v.entry().flammability()));
            assertEquals(64, v.maxItemStack()); assertTrue(v.sourceHarvestLevel() >= 0 && v.sourceHarvestLevel() <= 15);
        }
        assertTrue(ItemBarrelBoxVariant.forEntry(null).isEmpty());
    }
    @Test void realProviderGatesAndExactResetCycle() {
        assertEquals(Set.of("plankSkyroot", "plankWeedwood"), Arrays.stream(ItemBarrelBoxVariant.values())
            .filter(v -> !v.nativeRecipe()).map(ItemBarrelBoxVariant::plankInput).collect(Collectors.toSet()));
        var box = ItemBarrelBoxVariant.BOX_1024;
        for (int id : new int[]{6993, 6994, 6995, 6996}) { box = box.resetTarget(); assertEquals(id, box.legacyId()); }
        assertThrows(IllegalStateException.class, ItemBarrelBoxVariant.LEAD::resetTarget);
        assertEquals(4, Arrays.stream(ItemBarrelBoxVariant.values()).filter(ItemBarrelBoxVariant::box).map(ItemBarrelBoxVariant::pattern).distinct().count());
    }
}
