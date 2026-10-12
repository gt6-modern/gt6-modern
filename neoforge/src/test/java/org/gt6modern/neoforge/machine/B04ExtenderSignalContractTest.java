// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class B04ExtenderSignalContractTest {
    @Test void onlyBothUniversalProfilesEnableSignals() {
        for (int id : new int[] {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755}) {
            var host = detached(id);
            assertEquals(id == 30255 || id == 30755, host.extender().supportsRedstone());
            for (Direction direction : Direction.values()) {
                assertEquals(0, host.extender().weakSignal(direction));
                assertEquals(0, host.extender().comparatorOn(direction));
            }
            assertEquals(0, host.extender().unsidedComparator());
            host.extender().tickSignals();
        }
    }

    @Test void schemaOneFacingsRemainExactAndSignalSamplesAreNotSaved() {
        for (int id : new int[] {30255, 30755}) {
            var runtime = detached(id).extender();
            runtime.setFront(Direction.UP);
            runtime.setSecond(Direction.UP);
            var saved = runtime.save();
            assertEquals(Set.of("schema_version", "front", "second"), saved.getAllKeys());
            assertEquals(1, saved.getInt("schema_version"));
            var restored = detached(id).extender();
            restored.load(saved);
            assertEquals(Direction.UP, restored.front());
            assertEquals(Direction.UP, restored.second());
            assertEquals(saved, restored.save());
        }
    }

    @Test void invalidAndRemovedHostNeverActsAsSignalSource() {
        var host = detached(30755);
        assertFalse(ExtenderSignalAccess.current(host));
        assertEquals(0, host.extender().weakSignal(null));
        assertEquals(0, host.extender().comparatorOn(null));
        host.setRemoved();
        for (Direction direction : Direction.values()) {
            assertEquals(0, ExtenderSignalAccess.redstoneIncoming(host, direction));
            assertEquals(0, ExtenderSignalAccess.comparatorIncoming(host, direction));
        }
    }

    private static MachineBlockEntity detached(int legacyId) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).get(0);
        return new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(), entry);
    }
}
