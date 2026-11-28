// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MeasuringPotBlock;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

class MeasuringPotRegistrationTest {
    @Test
    void exactlyFourFluidTankCatalogEntriesAreDedicatedPots() {
        Set<Integer> literalPotIds = Set.of(32738, 32743, 32744, 32077);
        var pots = MachineCatalog.loadDefault().entries().stream()
            .filter(p -> literalPotIds.contains(p.legacyId())).toList();
        assertEquals(literalPotIds, pots.stream().map(p -> p.legacyId()).collect(java.util.stream.Collectors.toSet()));
        assertTrue(pots.stream().allMatch(p -> p.family() == MachineFamily.FLUID_TANK));
        var genericFluidTankIds = Gt6Blocks.machineBlockIdsByFamily()
            .getOrDefault(MachineFamily.FLUID_TANK, java.util.List.of());
        long expectedGenericFluidTanks = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.family() == MachineFamily.FLUID_TANK)
            .filter(entry -> !Gt6Blocks.isMeasuringPot(entry))
            .filter(entry -> !Gt6Blocks.isBarometerGasCylinder(entry))
            .filter(entry -> !Gt6Blocks.isPorcelainCup(entry))
            .filter(entry -> !Gt6Blocks.isCeramicJug(entry))
            .filter(entry -> !Gt6Blocks.isThermos(entry))
            .filter(entry -> !Gt6Blocks.isBronzeDrum(entry))
            .filter(entry -> !Gt6Blocks.isCatalogFluidStorage(entry))
            .filter(entry -> entry.legacyId() != 10061)
            .count();
        assertEquals(expectedGenericFluidTanks, genericFluidTankIds.size());
        for (var entry : MachineCatalog.loadDefault().entries()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            if (literalPotIds.contains(entry.legacyId())) {
                assertInstanceOf(MeasuringPotBlock.class, Gt6Blocks.machineBlocks().get(id).get());
                assertTrue(Gt6BlockEntities.MEASURING_POT.get().isValid(Gt6Blocks.machineBlocks().get(id).get().defaultBlockState()));
                assertNull(Gt6BlockEntities.familyType(MachineFamily.FLUID_TANK));
            } else if (entry.family() == MachineFamily.FLUID_TANK
                    && !Gt6Blocks.isBarometerGasCylinder(entry)
                    && !Gt6Blocks.isPorcelainCup(entry)
                    && !Gt6Blocks.isCeramicJug(entry) && !Gt6Blocks.isThermos(entry)
                    && !Gt6Blocks.isBronzeDrum(entry) && !Gt6Blocks.isCatalogFluidStorage(entry)
                    && entry.legacyId() != 10061) {
                assertInstanceOf(MachineBlock.class, Gt6Blocks.machineBlocks().get(id).get());
                assertFalse(Gt6BlockEntities.MEASURING_POT.get().isValid(Gt6Blocks.machineBlocks().get(id).get().defaultBlockState()));
                assertTrue(Gt6BlockEntities.familyType(MachineFamily.FLUID_TANK).isValid(Gt6Blocks.machineBlocks().get(id).get().defaultBlockState()));
            }
        }
        // D188: exactly 40 catalogue rows are deliberately not registered. Pin the
        // concrete number rather than re-using the eligibility predicate, so this
        // assertion can still fail if the publication filter were removed.
        assertEquals(2_082 - 40 - 63, Gt6Blocks.machineBlocks().size());
        assertEquals(40, MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.family() == MachineFamily.FLUX_COMPAT
                || entry.family() == MachineFamily.BUILDCRAFT_COMPAT)
            .count());
    }

    @Test
    void dedicatedPotBlocksStillUseCatalogBlockItemsWithoutMachineBlockCasting() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isMeasuringPot(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            var item = Gt6Items.catalogMachineBlockItems().get(id).get();
            assertInstanceOf(MachineBlockItem.class, item);
            assertEquals(entry, ((MachineBlockItem) item).entry());
            assertSame(Gt6Blocks.machineBlocks().get(id).get(), ((MachineBlockItem) item).getBlock());
        }
    }
}
