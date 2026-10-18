// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class B03AxleRuntimeTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static CatalogTransportBlockEntity owner() {
        var block = (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks()
            .get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24810")).get();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    @Test void allFiftyTwoProfilesMatchIndependentPinnedLoaderFixtures() {
        // Loader_MultiTileEntities 1663..1763 and CS.VMAX, not values derived from production parser.
        int[] bases = {24800,24810,24770,24780,24790,24820,24830,24840,24850,24860,24870,24880,24890};
        long[] speeds = {16,64,64,64,64,256,1024,4096,16384,65536,262144,1048576,4194304};
        long[] powers = {1,2,2,2,3,4,8,16,32,64,128,256,512};
        int[] diameter = {6,9,12,16};
        var catalog = CompleteTransportCatalog.loadDefault();
        assertEquals(52, catalog.entries(TransportKind.ROTATIONAL_AXLE).size());
        for (int material = 0; material < bases.length; material++) for (int size = 0; size < 4; size++) {
            var entry = catalog.byLegacyId(bases[material] + size).orElseThrow();
            assertEquals(TransportKind.ROTATIONAL_AXLE, entry.kind());
            assertEquals(speeds[material], entry.maximumPacketSize());
            assertEquals(powers[material] << size, entry.bandwidth());
            assertEquals(diameter[size], entry.diameterPixels());
            assertEquals(0, entry.perSegmentLoss());
        }
    }
    @Test void explicitMasksPermitOnlyOneAxisIncludingSingleEndedConnections() {
        for (int mask = 0; mask < 64; mask++) {
            boolean expected = mask == 0 || mask == 1 || mask == 2 || mask == 3 || mask == 4
                || mask == 8 || mask == 12 || mask == 16 || mask == 32 || mask == 48;
            assertEquals(expected, CatalogAxleRuntime.straight(mask), "mask " + mask);
        }
        assertFalse(CatalogAxleRuntime.straight(-1)); assertFalse(CatalogAxleRuntime.straight(64));
    }
    @Test void futureForeignMalformedSnapshotsAreRetainedAndRecoverAtomically() {
        var original = owner();
        CompoundTag valid = original.saveWithoutMetadata(REGISTRIES);
        for (String corruption : new String[]{"schema", "legacy_id", "connections", "rotation", "type"}) {
            var target = owner(); CompoundTag raw = valid.copy();
            if (corruption.equals("type")) raw.putString("gt6modern_axle", "opaque");
            else raw.getCompound("gt6modern_axle").putInt(corruption, switch(corruption) {
                case "schema" -> 99; case "legacy_id" -> 24800; case "connections" -> 5; default -> 3;
            });
            target.loadWithComponents(raw, REGISTRIES);
            assertTrue(target.hasUnreadableAxleState(), corruption);
            assertEquals(raw.get("gt6modern_axle"), target.saveWithoutMetadata(REGISTRIES).get("gt6modern_axle"));
            assertTrue(target.axleRotationReading().isEmpty());
            target.loadWithComponents(new CompoundTag(), REGISTRIES);
            assertTrue(target.hasUnreadableAxleState());
            target.loadWithComponents(valid, REGISTRIES);
            assertFalse(target.hasUnreadableAxleState());
            assertEquals(0, target.axleRotationReading().orElseThrow().value());
        }
    }
    @Test void detachedAndCachedHandlersCannotFabricateTransfersOrProbeActivity() {
        var entity = owner();
        assertNull(entity.nativeEnergyHandler(null));
        var handler = entity.nativeEnergyHandler(Direction.NORTH);
        var offer = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1);
        assertEquals(0, handler.receive(offer, true).acceptedPackets());
        assertEquals(0, handler.receive(offer, false).acceptedPackets());
        assertEquals(0, entity.axleRotationReading().orElseThrow().value());
        assertEquals(128, entity.axleRotationReading().orElseThrow().max());
    }
}
