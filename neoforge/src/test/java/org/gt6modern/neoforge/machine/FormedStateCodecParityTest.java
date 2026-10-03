// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S9 (issue #291): the formed state is persisted through two independent paths that use
 * <em>different</em> key names. Both are already versioned ({@code formed_v1} / {@code v1}) and both
 * fall back to {@link MultiblockFormedState#UNFORMED}, so this test pins the current contract rather
 * than introducing versioning: the two paths must agree on the payload, each must fall back when its
 * own key is missing, and neither may start honouring the other's key silently.
 *
 * <p>The key names are an accepted save format. Renaming one without a migration strategy is exactly
 * what {@link #eachPathReadsOnlyItsOwnKeyName()} catches: it fails as soon as the two paths start
 * sharing a key, which a per-path round-trip test would not notice.
 */
class FormedStateCodecParityTest {
    private static final MultiblockFormedState SAMPLE = MultiblockFormedState.of(1234, 56);

    @Test
    void bothPathsCarryTheSamePackedValueAndRestoreTheSameState() {
        MultiblockControllerRuntime controller =
            new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        CompoundTag seed = new CompoundTag();
        seed.putLong("formed_v1", SAMPLE.packed());
        controller.load(seed);
        assertEquals(SAMPLE, controller.formedState());

        CompoundTag controllerTag = controller.save();
        CompoundTag structureTag = MultiblockStructureRuntime.saveFormedState(SAMPLE);

        assertTrue(controllerTag.contains("formed_v1"));
        assertFalse(controllerTag.contains("v1"));
        assertTrue(structureTag.contains("v1"));
        assertFalse(structureTag.contains("formed_v1"));

        assertEquals(SAMPLE.packed(), controllerTag.getLong("formed_v1"));
        assertEquals(SAMPLE.packed(), structureTag.getLong("v1"),
            "both paths must persist the same packed encoding");

        MultiblockControllerRuntime reloaded =
            new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        reloaded.load(controllerTag);
        assertEquals(SAMPLE, reloaded.formedState());
        assertEquals(SAMPLE, MultiblockStructureRuntime.loadFormedState(structureTag));
    }

    @Test
    void eachPathFallsBackToUnformedWhenItsOwnKeyIsMissing() {
        MultiblockControllerRuntime controller =
            new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());

        controller.load(new CompoundTag());
        assertEquals(MultiblockFormedState.UNFORMED, controller.formedState());
        assertEquals(MultiblockFormedState.UNFORMED,
            MultiblockStructureRuntime.loadFormedState(new CompoundTag()));

        controller.load(null);
        assertEquals(MultiblockFormedState.UNFORMED, controller.formedState());
        assertEquals(MultiblockFormedState.UNFORMED, MultiblockStructureRuntime.loadFormedState(null));
    }

    @Test
    void eachPathReadsOnlyItsOwnKeyName() {
        CompoundTag controllerOnly = new CompoundTag();
        controllerOnly.putLong("formed_v1", SAMPLE.packed());
        CompoundTag structureOnly = new CompoundTag();
        structureOnly.putLong("v1", SAMPLE.packed());

        MultiblockControllerRuntime controller =
            new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());

        controller.load(controllerOnly);
        assertEquals(SAMPLE, controller.formedState(), "the controller path owns formed_v1");
        assertEquals(SAMPLE, MultiblockStructureRuntime.loadFormedState(structureOnly),
            "the structure path owns v1");

        controller.load(structureOnly);
        assertEquals(MultiblockFormedState.UNFORMED, controller.formedState(),
            "the controller path must not read the structure path's key");
        assertEquals(MultiblockFormedState.UNFORMED,
            MultiblockStructureRuntime.loadFormedState(controllerOnly),
            "the structure path must not read the controller path's key");
    }
}
