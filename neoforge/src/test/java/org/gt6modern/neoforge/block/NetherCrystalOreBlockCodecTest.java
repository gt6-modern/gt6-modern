// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import com.mojang.serialization.JsonOps;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.junit.jupiter.api.Test;

final class NetherCrystalOreBlockCodecTest {
    @Test void codecRoundTripsEveryLegacyMaterialIdentity() {
        for (String material : NetherCrystalCatalog.MATERIAL_IDS) {
            NetherCrystalOreBlock original = (NetherCrystalOreBlock) org.gt6modern.neoforge.registration.Gt6Blocks.netherCrystalBlocks().get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "nether_crystal_" + material)).get();
            var encoded = NetherCrystalOreBlock.CODEC.codec().encodeStart(JsonOps.INSTANCE, original).getOrThrow();
            NetherCrystalOreBlock restored = NetherCrystalOreBlock.CODEC.codec().parse(JsonOps.INSTANCE, encoded).getOrThrow();
            assertEquals(material, restored.material());
            assertSame(original, restored, "codec must restore the registered instance and its properties");
            assertEquals(original.defaultBlockState(), restored.defaultBlockState());
        }
    }
}
