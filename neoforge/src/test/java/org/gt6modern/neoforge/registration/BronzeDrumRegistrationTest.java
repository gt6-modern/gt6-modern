// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.machine.BronzeDrumBlock;
import org.junit.jupiter.api.Test;

class BronzeDrumRegistrationTest {
    @Test void threeExactLegacyMetalDrumsShareOnlyTheDedicatedRuntime() {
        for (int legacyId : java.util.List.of(32102, 32064, 32716)) {
            var entry = MachineCatalog.loadDefault().entries().stream()
                .filter(candidate -> candidate.legacyId() == legacyId).findFirst().orElseThrow();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            assertTrue(Gt6Blocks.isBronzeDrum(entry));
            assertInstanceOf(BronzeDrumBlock.class, block);
            assertTrue(Gt6BlockEntities.BRONZE_DRUM.get().isValid(block.defaultBlockState()));
            assertFalse(Gt6BlockEntities.familyType(entry.family()).isValid(block.defaultBlockState()));
        }
        assertEquals(3, Gt6Blocks.bronzeDrumBlocks().size());
    }
}
