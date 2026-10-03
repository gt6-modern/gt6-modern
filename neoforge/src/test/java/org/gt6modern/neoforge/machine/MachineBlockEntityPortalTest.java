// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * P12-E08 S3: portal wiring on the real MachineBlockEntity — runtime presence,
 * diamond-gated activation and activation persistence. Relay resolution needs a
 * live level, so the world-free paths assert the safe null behaviour.
 */
class MachineBlockEntityPortalTest {

    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);

    private static MachineCatalogEntry portalEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL).stream()
                .filter(entry -> entry.legacyId() == 32001)
                .findFirst().orElseThrow();
    }

    private static MachineBlockEntity portal() {
        return new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), portalEntry());
    }

    @AfterEach
    void resetChannels() {
        PortalChannels.resetAll();
    }

    @Test
    void portalMachinesCarryARuntime() {
        MachineBlockEntity be = portal();
        assertNotNull(be.portal());
        assertFalse(be.portal().active(), "legacy portals start inactive");

        assertFalse(be.activatePortalByPlayer(false), "only a diamond activates");
        assertTrue(be.activatePortalByPlayer(true), "legacy: any diamond activates");
        assertTrue(be.portal().active());
    }

    @Test
    void nonPortalMachinesHaveNoRuntime() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.STORAGE_ITEM).stream().findFirst().orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
        assertNull(be.portal());
        assertFalse(be.activatePortalByPlayer(true));
    }

    @Test
    void activationSurvivesSaveAndLoad() {
        MachineBlockEntity original = portal();
        original.activatePortalByPlayer(true);
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);
        assertTrue(saved.getCompound(MACHINE_DATA).contains("portal"),
                "the activation flag must be persisted");

        MachineBlockEntity restored = portal();
        restored.loadAdditional(saved, REGISTRIES);
        assertTrue(restored.portal().active());

        MachineBlockEntity fresh = portal();
        fresh.loadAdditional(new CompoundTag(), REGISTRIES);
        assertFalse(fresh.portal().active(), "fresh portals start inactive");
    }

    @Test
    void unpairedPortalExposesNoCapabilitiesWithoutALevel() {
        MachineBlockEntity be = portal();
        be.activatePortalByPlayer(true);
        // No level attached: relay must resolve to null instead of crashing.
        assertNull(be.itemHandler(null));
        assertNull(be.fluidHandler(null));
        assertNull(be.nativeEnergyHandler(null));
    }

    @Test
    void everyPortalCatalogEntryAdvertisesItemAndFluidCoversWhileInactive() {
        var entries = MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL);
        assertFalse(entries.isEmpty(), "the PORTAL family must not be empty");
        for (MachineCatalogEntry entry : entries) {
            MachineBlockEntity be = new MachineBlockEntity(
                    BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
            assertNotNull(be.portal(), "portal catalog row " + entry.legacyId() + " has no runtime");
            assertFalse(be.portal().active(), "portals start inactive");
            assertTrue(be.supportsAttachment(AttachmentHostRequirement.ITEM),
                    "portal " + entry.legacyId() + " rejects item covers");
            assertTrue(be.supportsAttachment(AttachmentHostRequirement.FLUID),
                    "portal " + entry.legacyId() + " rejects fluid covers");
        }
    }

    @Test
    void unpairedPortalStillReturnsNullHandlersForRealDirections() {
        MachineBlockEntity inactive = portal();
        for (Direction side : Direction.values()) {
            assertNull(inactive.itemHandler(side), "inactive unpaired portal leaked item side " + side);
            assertNull(inactive.fluidHandler(side), "inactive unpaired portal leaked fluid side " + side);
        }

        MachineBlockEntity active = portal();
        active.activatePortalByPlayer(true);
        assertTrue(active.portal().active());
        for (Direction side : Direction.values()) {
            assertNull(active.itemHandler(side), "active unpaired portal leaked item side " + side);
            assertNull(active.fluidHandler(side), "active unpaired portal leaked fluid side " + side);
        }
    }
}
