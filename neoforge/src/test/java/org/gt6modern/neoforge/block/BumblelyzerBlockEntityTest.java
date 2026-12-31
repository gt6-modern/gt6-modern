// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

/**
 * NeoForge behavior lock for the Bumblelyzer machine shell (pinned legacy
 * {@code 3703e403}, MTE 20541-20545): five tier bodies on one block entity type,
 * legacy scan/pass-through costs, honey-gated tank and persistence.
 */
class BumblelyzerBlockEntityTest {

    private static final EnergyTypeId ELECTRICITY =
        EnergyTypeId.parse("gt6modern:electricity");

    private static BumblelyzerBlockEntity analyzer(int tier) {
        return new BumblelyzerBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BUMBLELYZERS.get(tier - 1).get().defaultBlockState());
    }

    private static ItemStack bee(boolean scanned) {
        return bee(BumbleSpeciesCatalog.all().get(0).id(), scanned);
    }

    private static ItemStack bee(int speciesId, boolean scanned) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), speciesId);
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        return stack;
    }

    private static ItemStack plate() {
        Item item = Gt6Items.catalogFormItems().get(ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "form_plate_tiny")).get();
        ItemStack stack = new ItemStack(item);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:paper");
        return stack;
    }

    private static void charge(BumblelyzerBlockEntity analyzer, long units) {
        analyzer.energyBuffer().receive(new EnergyPacket(ELECTRICITY,
            analyzer.maximumInputUnits(), units / analyzer.maximumInputUnits()), false);
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    @Test
    void machineIdentityOwnsFiveTierBodiesAndOneBlockEntityType() {
        assertEquals("gt6modern:bumblelyzer",
            BuiltInRegistries.BLOCK.getKey(Gt6Blocks.BUMBLELYZERS.get(0).get()).toString());
        for (int tier = 2; tier <= 5; tier++) {
            assertEquals("gt6modern:bumblelyzer_tier_" + tier,
                BuiltInRegistries.BLOCK.getKey(Gt6Blocks.BUMBLELYZERS.get(tier - 1).get())
                    .toString());
        }
        var validBlocks = Gt6BlockEntities.BUMBLELYZER.get().getValidBlocks();
        for (var block : Gt6Blocks.BUMBLELYZERS) {
            assertTrue(validBlocks.contains(block.get()));
        }
        assertEquals("gt6modern:bumblelyzer",
            BuiltInRegistries.MENU.getKey(Gt6Menus.BUMBLELYZER.get()).toString());
        for (int tier = 1; tier <= 5; tier++) {
            assertTrue(Gt6Blocks.selfDroppingBlockIds().contains(
                BuiltInRegistries.BLOCK.getKey(Gt6Blocks.BUMBLELYZERS.get(tier - 1).get())));
        }
    }

    @Test
    void voltageTierScalesTheLegacyPacketGate() {
        long[] expected = {32, 128, 512, 2048, 8192};
        for (int tier = 1; tier <= 5; tier++) {
            BumblelyzerBlockEntity analyzer = analyzer(tier);
            assertEquals(expected[tier - 1], analyzer.maximumInputUnits());
            assertEquals(600 * expected[tier - 1], analyzer.energyBuffer().capacity());
            assertEquals(ELECTRICITY, analyzer.energyBuffer().family().id());
            assertEquals(tier, analyzer.tier());
        }
    }

    @Test
    void tinyPaperPlateDetectionIsMaterialBound() {
        ItemStack paper = plate();
        assertTrue(BumblelyzerBlockEntity.isTinyPaperPlate(paper));
        ItemStack wrongMaterial = paper.copy();
        wrongMaterial.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:iron");
        assertFalse(BumblelyzerBlockEntity.isTinyPaperPlate(wrongMaterial));
        assertFalse(BumblelyzerBlockEntity.isTinyPaperPlate(ItemStack.EMPTY));
    }

    @Test
    void scanningRunConsumesLegacyCostsAndPublishesTheScannedTwin() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        ItemStack input = bee(false);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, input);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        assertEquals(1000, analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE));
        charge(analyzer, 1024);

        analyzer.tickMachine(null); // accepts the job and consumes the inputs
        assertEquals(0, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE)
            .getCount());
        assertEquals(0, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE)
            .getCount());
        assertEquals(990, analyzer.tank().getFluidInTank(0).getAmount());

        for (int tick = 0; tick < 63; tick++) {
            analyzer.tickMachine(null);
        }
        ItemStack output = analyzer.inventory()
            .getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertTrue(output.isEmpty(), "the 64th powered tick completes the job");
        analyzer.tickMachine(null);
        output = analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertFalse(output.isEmpty(), "scanned twin published on completion");
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(BumbleSpeciesCatalog.all().get(0).id(),
            output.get(Gt6DataComponents.BUMBLE_SPECIES.get()));
        assertEquals(1024 - 64 * 16, analyzer.energyBuffer().storedUnits());
    }

    @Test
    void missingPlateOrHoneyBlocksTheScanningBranch() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        charge(analyzer, 1024);

        analyzer.tickMachine(null);
        assertTrue(analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE)
            .getCount() == 1, "no plate: the bee stays");

        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tickMachine(null);
        assertTrue(analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE)
            .getCount() == 1, "no honey: the bee stays");
    }

    @Test
    void passThroughRepublishesTheScannedBeeWithoutCosts() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        ItemStack scanned = bee(true);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, scanned);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        charge(analyzer, 1024);

        analyzer.tickMachine(null); // accept
        analyzer.tickMachine(null); // the single pass-through tick completes

        ItemStack output = analyzer.inventory()
            .getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertFalse(output.isEmpty());
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(1, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE)
            .getCount(), "pass-through consumes no plates");
        assertEquals(0, analyzer.tank().getFluidInTank(0).getAmount());
    }

    @Test
    void persistenceResumesTheCountdownExactly() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 1024);
        analyzer.tickMachine(null);
        for (int tick = 0; tick < 10; tick++) {
            analyzer.tickMachine(null);
        }

        CompoundTag saved = new CompoundTag();
        HolderLookup.Provider registries = registries();
        analyzer.saveAdditional(saved, registries);

        BumblelyzerBlockEntity restored = analyzer(1);
        restored.loadAdditional(saved, registries);
        // 54 remaining ticks must finish exactly here, not earlier and not later.
        for (int tick = 0; tick < 53; tick++) {
            restored.tickMachine(null);
            assertTrue(restored.inventory()
                .getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        }
        restored.tickMachine(null);
        ItemStack output = restored.inventory()
            .getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertFalse(output.isEmpty(), "restored countdown completes on the persisted tick");
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
    }

    @Test
    void corruptPendingOutputFailsClosedInsteadOfThrowing() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 1024);
        analyzer.tickMachine(null);
        analyzer.tickMachine(null);

        HolderLookup.Provider registries = registries();
        CompoundTag saved = new CompoundTag();
        analyzer.saveAdditional(saved, registries);
        CompoundTag pending = saved.getCompound("gt6modern_bumblelyzer").getCompound("pending");
        // Corrupt the pending output with a non-bee stack: the semantic conversion must
        // refuse it rather than cast a generic Item to BumbleBeeItem.
        pending.put("output",
            new ItemStack(net.minecraft.world.item.Items.STONE).save(registries));

        BumblelyzerBlockEntity restored = analyzer(1);
        restored.loadAdditional(saved, registries);
        restored.tickMachine(null);
        restored.tickMachine(null);
        assertTrue(restored.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty(),
            "a corrupt pending output is dropped, not published");
    }

    @Test
    void pendingOutputWithIncompleteOrUnknownSpeciesFailsClosed() {
        // A bee item whose species component is missing, and one naming a species that is
        // not in the catalog, must both be refused by the semantic conversion rather than
        // throwing out of loadAdditional.
        assertPendingOutputDropped(new ItemStack(Gt6BumbleItems.QUEEN.get()));
        assertPendingOutputDropped(bee(999_999, true));
    }

    private static void assertPendingOutputDropped(ItemStack corrupt) {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 1024);
        analyzer.tickMachine(null);
        analyzer.tickMachine(null);

        HolderLookup.Provider registries = registries();
        CompoundTag saved = new CompoundTag();
        analyzer.saveAdditional(saved, registries);
        saved.getCompound("gt6modern_bumblelyzer").getCompound("pending")
            .put("output", corrupt.save(registries));

        BumblelyzerBlockEntity restored = analyzer(1);
        restored.loadAdditional(saved, registries);
        restored.tickMachine(null);
        assertTrue(restored.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty(),
            "an incomplete-species pending output is dropped, not published");
    }
}
