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

    @Test void allFiftyTwoAxlesRetainBothDistinctIdentitiesOwnersAndAllHistoricalShellAssets() {
        var transportRows = CompleteTransportCatalog.loadDefault().entries(TransportKind.ROTATIONAL_AXLE);
        assertEquals(52, transportRows.size());
        int assets = 0;
        for (var axle : transportRows) {
            var oldRows = MachineCatalog.loadDefault().getByLegacyId(axle.legacyId()).stream()
                .filter(entry -> entry.legacyClass().equals("MultiTileEntityAxle")).toList();
            assertEquals(1, oldRows.size());
            var old = oldRows.getFirst();
            var oldId = ResourceLocation.parse(old.id().toString());
            var newId = ResourceLocation.parse("gt6modern:transport/rotational_axle/" + axle.legacyId());
            assertNotEquals(oldId, newId);
            var oldBlock = Gt6Blocks.machineBlocks().get(oldId).get();
            var realBlock = Gt6Blocks.catalogTransportBlocks().get(newId).get();
            assertNotSame(oldBlock, realBlock);
            assertNotSame(oldBlock.asItem(), realBlock.asItem());
            assertInstanceOf(MachineBlockEntity.class,
                ((EntityBlock) oldBlock).newBlockEntity(BlockPos.ZERO, oldBlock.defaultBlockState()));
            assertInstanceOf(CatalogTransportBlockEntity.class,
                ((EntityBlock) realBlock).newBlockEntity(BlockPos.ZERO, realBlock.defaultBlockState()));
            assertFalse(Gt6BlockEntities.CUSTOM_GEARBOX.get().isValid(oldBlock.defaultBlockState()));
            assertFalse(Gt6BlockEntities.CUSTOM_GEARBOX.get().isValid(realBlock.defaultBlockState()));
            for (String kind : new String[]{"blockstates/", "models/block/", "models/item/"}) {
                String resource = "/assets/gt6modern/" + kind + oldId.getPath() + ".json";
                assertNotNull(CustomGearboxRegistrationTest.class.getResource(resource), resource);
                assets++;
            }
        }
        assertEquals(156, assets);
    }
}
