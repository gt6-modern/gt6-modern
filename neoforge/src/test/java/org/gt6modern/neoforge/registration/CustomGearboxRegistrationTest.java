// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.CustomGearboxBlock;
import org.gt6modern.neoforge.machine.CustomGearboxBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class CustomGearboxRegistrationTest {
    private static final Set<Integer> IDS = Set.of(24779,24789,24799,24809,24819,24829,24839,
        24849,24859,24869,24879,24889,24899);
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactlyThirteenTrueBoxesUseDedicatedBlocksOwnersAndTypeValidity() {
        Set<Integer> actual = new HashSet<>();
        for (var row : Gt6Blocks.machineBlocks().entrySet()) {
            var block = row.getValue().get();
            if (block instanceof CustomGearboxBlock gearbox) {
                actual.add(gearbox.entry().legacyId());
                assertEquals("MultiTileEntityGearBox", gearbox.entry().legacyClass());
                assertEquals(ResourceLocation.parse("gt6modern:machine/gear_box/" + gearbox.entry().legacyId()), row.getKey());
                assertTrue(Gt6BlockEntities.CUSTOM_GEARBOX.get().isValid(block.defaultBlockState()));
                var owner = assertInstanceOf(CustomGearboxBlockEntity.class,
                    gearbox.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
                assertSame(Gt6BlockEntities.CUSTOM_GEARBOX.get(), owner.getType());
                assertEquals(gearbox.entry().legacyId(), owner.definition().legacyId());
            } else assertFalse(Gt6BlockEntities.CUSTOM_GEARBOX.get().isValid(block.defaultBlockState()));
        }
        assertEquals(IDS, actual);
    }

    @Test void oldGenericOuterFactoryRestoresAllThirteenTrueBoxesWithoutInventingAssembly() {
        for (int id : IDS) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/gear_box/" + id)).get();
            var legacy = new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState(),
                NamespacedId.parse("gt6modern:machine/gear_box/" + id));
            var tag = legacy.saveWithFullMetadata(REGISTRIES);
            assertEquals("gt6modern:machine_gear_box", tag.getString("id"));
            var owner = assertInstanceOf(CustomGearboxBlockEntity.class,
                BlockEntity.loadStatic(BlockPos.ZERO, block.defaultBlockState(), tag, REGISTRIES));
            assertSame(Gt6BlockEntities.CUSTOM_GEARBOX.get(), owner.getType());
            assertFalse(owner.hasUnreadableState());
            assertEquals(0, owner.configuration());
            assertEquals(0, owner.rotationReading().value());
            assertEquals("gt6modern:custom_gearbox", owner.saveWithFullMetadata(REGISTRIES).getString("id"));
        }
    }

    @Test void allFiftyTwoAxlesHaveExactlyOneRegisteredBlockAndNoCatalogueShellAssets() {
        var transportRows = CompleteTransportCatalog.loadDefault().entries(TransportKind.ROTATIONAL_AXLE);
        assertEquals(52, transportRows.size());
        int absentAssets = 0;
        for (var axle : transportRows) {
            var catalogueRows = MachineCatalog.loadDefault().getByLegacyId(axle.legacyId()).stream()
                .filter(entry -> entry.legacyClass().equals("MultiTileEntityAxle")).toList();
            assertEquals(1, catalogueRows.size(), "one catalogue row per axle legacy id");
            var catalogue = catalogueRows.getFirst();
            var shellId = ResourceLocation.parse(catalogue.id().toString());
            var realId = ResourceLocation.parse("gt6modern:transport/rotational_axle/" + axle.legacyId());

            // #485 / #456: the catalogue row is evidence, not a second block. Only the transport
            // registration may own the identity, so exactly one block and one item exist.
            assertNotEquals(shellId, realId);
            assertFalse(Gt6Blocks.machineBlocks().containsKey(shellId),
                "the catalogue shell must not be registered: " + shellId);
            assertFalse(Gt6Items.catalogMachineBlockItems().containsKey(shellId),
                "the catalogue shell must not have an item: " + shellId);
            var realBlock = Gt6Blocks.catalogTransportBlocks().get(realId).get();
            assertInstanceOf(CatalogTransportBlockEntity.class,
                ((EntityBlock) realBlock).newBlockEntity(BlockPos.ZERO, realBlock.defaultBlockState()));
            assertFalse(Gt6BlockEntities.CUSTOM_GEARBOX.get().isValid(realBlock.defaultBlockState()));

            // The shell's resources are gone too, or the client keeps loading models for a block
            // that no longer exists.
            for (String kind : new String[]{"blockstates/", "models/block/", "models/item/"}) {
                String resource = "/assets/gt6modern/" + kind + shellId.getPath() + ".json";
                assertNull(CustomGearboxRegistrationTest.class.getResource(resource),
                    "stale shell asset still packaged: " + resource);
                absentAssets++;
            }
        }
        assertEquals(156, absentAssets);
    }
}
