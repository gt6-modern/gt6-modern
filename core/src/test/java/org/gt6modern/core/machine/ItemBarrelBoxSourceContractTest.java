// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Independent literal oracle transcribed from pinned Loader L155–178. */
class ItemBarrelBoxSourceContractTest {
    @Test void loaderRowsAndDistinctCheapMaterialsAreNotMerged() {
        int[][] rows = {{6998,155,5000,3,100},{6992,156,5000,3,100},{6991,157,5000,3,100},
            {6990,158,5000,3,100},{6999,159,10000,3,100},{6983,160,10000,4,100},{6989,161,5000,4,0},
            {6988,162,10000,3,100},{6987,163,10000,5,0},{6986,164,10000,5,0},{6997,165,10000,4,0},
            {6985,166,10000,3,100},{6984,167,10000,5,0},{6996,169,1024,4,0},{6995,170,512,4,0},
            {6994,171,256,4,0},{6993,172,128,4,0}};
        String[] material = {"wood","wood","wood","wood","wood_treated","skyroot","weedwood","livingwood",
            "dreamwood","shimmerwood","ironwood","greatwood","silverwood","plastic","plastic","plastic","plastic"};
        String[] fastener = {"lead","bismuth","bronze","brass","ANY.Iron","ANY.Iron","syrmorite","ANY.Iron",
            "ANY.MagicIron","ANY.MagicIron","ANY.Iron","ANY.Iron","ANY.MagicIron","plastic","plastic","plastic","plastic"};
        for (int i = 0; i < rows.length; i++) {
            var v = ItemBarrelBoxVariant.values()[i]; int[] e = rows[i];
            assertArrayEquals(e, new int[]{v.legacyId(),v.sourceLine(),v.capacity(),v.hardness(),v.fire()});
            assertEquals("gt6modern:" + material[i], v.materialId().toString()); assertEquals(fastener[i], v.fasteningMaterial());
        }
    }
}
