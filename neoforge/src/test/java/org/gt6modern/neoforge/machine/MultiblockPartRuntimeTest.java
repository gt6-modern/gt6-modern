// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;

import org.gt6modern.core.multiblock.MultiblockPartBinding;
import org.junit.jupiter.api.Test;

class MultiblockPartRuntimeTest {

    private static final long CONTROLLER = 0x0102030405060708L;

    @Test
    void unboundPartIsStandaloneValid() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        assertFalse(rt.isBound());
        assertTrue(rt.validate(pos -> false), "an unbound part is standalone and always valid");
    }

    @Test
    void bindingSurvivesWhenTheControllerIsPresent() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", CONTROLLER, 3, 4));
        assertTrue(rt.validate(pos -> true));
        assertTrue(rt.isBound());
        assertEquals(CONTROLLER, rt.binding().controllerPos());
        assertEquals(3, rt.binding().design());
        assertEquals(4, rt.binding().mode());
    }

    @Test
    void missingControllerDetachesAndReportsInvalid() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", CONTROLLER, 0, 0));
        assertFalse(rt.validate(pos -> false), "gone controller must invalidate the binding");
        assertFalse(rt.isBound(), "the part must auto-detach");
        assertEquals(MultiblockPartBinding.UNBOUND, rt.binding());
    }

    @Test
    void lastControllerWinsOnRebind() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", 1L, 0, 0));
        rt.bind(MultiblockPartBinding.of("coke_oven", 2L, 1, 1));
        assertEquals(2L, rt.binding().controllerPos());
        assertTrue(rt.validate(pos -> pos == 2L));
    }

    @Test
    void manualDetachClearsTheBinding() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", 1L, 0, 0));
        rt.detach();
        assertFalse(rt.isBound());
    }

    @Test
    void tagRoundTripPreservesTheBinding() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", CONTROLLER, Integer.MAX_VALUE, 77));
        CompoundTag tag = rt.save();

        MultiblockPartRuntime restored = new MultiblockPartRuntime();
        restored.load(tag);
        assertTrue(restored.isBound());
        assertEquals("coke_oven", restored.binding().structureId());
        assertEquals(CONTROLLER, restored.binding().controllerPos());
        assertEquals(Integer.MAX_VALUE, restored.binding().design());
        assertEquals(77, restored.binding().mode());
    }

    @Test
    void emptyOrMissingTagLoadsAsUnbound() {
        MultiblockPartRuntime rt = new MultiblockPartRuntime();
        rt.bind(MultiblockPartBinding.of("coke_oven", 1L, 0, 0));
        rt.load(new CompoundTag());
        assertFalse(rt.isBound());
        rt.load(null);
        assertFalse(rt.isBound());
    }

    @Test
    void saveOfUnboundPartProducesAnEmptyTag() {
        assertTrue(new MultiblockPartRuntime().save().isEmpty());
    }
}
