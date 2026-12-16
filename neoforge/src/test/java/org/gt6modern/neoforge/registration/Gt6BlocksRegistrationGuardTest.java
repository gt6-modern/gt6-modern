// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.Test;

class Gt6BlocksRegistrationGuardTest {
    @Test
    void duplicateKeyIsRejectedAndTheFirstRegistrationIsKept() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/test");
        Supplier<Block> first = () -> null;
        Gt6Blocks.putUniqueBlock(blocks, id, first, "machine Block");
        assertSame(first, blocks.get(id));

        IllegalStateException duplicate = assertThrows(IllegalStateException.class,
            () -> Gt6Blocks.putUniqueBlock(blocks, id, () -> null, "machine Block"));
        assertEquals("Duplicate machine Block: gt6modern:machine/test", duplicate.getMessage());
        assertSame(first, blocks.get(id), "a rejected duplicate must not replace the first entry");
    }
}
