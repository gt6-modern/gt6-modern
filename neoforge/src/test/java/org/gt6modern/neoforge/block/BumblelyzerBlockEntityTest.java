// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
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

    private static BumblelyzerBlockEntity analyzerFacing(int tier, Direction facing) {
        return new BumblelyzerBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BUMBLELYZERS.get(tier - 1).get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing));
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
    void differentOutputItemOrComponentsBlocksTheRunLikeCanOutput() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 1024);

        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT,
            new ItemStack(Items.DIAMOND, 1));
        analyzer.tickMachine(null);
        assertEquals(1, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "a different output item blocks the run");
        assertEquals(1, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(1000, analyzer.tank().getFluidInTank(0).getAmount());
        assertEquals(1024, analyzer.energyBuffer().storedUnits());

        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT, bee(false));
        analyzer.tickMachine(null);
        assertEquals(1, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "same item with different components (unscanned vs scanned output) still blocks");
        assertEquals(1024, analyzer.energyBuffer().storedUnits());
    }

    @Test
    void pendingOutputWithImpossibleBatchOrEnergyFailsClosed() {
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
        CompoundTag original = new CompoundTag();
        analyzer.saveAdditional(original, registries);

        CompoundTag zeroEnergy = original.copy();
        zeroEnergy.getCompound("gt6modern_bumblelyzer").getCompound("pending")
            .putLong("energy_per_tick", 0);
        BumblelyzerBlockEntity restoredZero = analyzer(1);
        restoredZero.loadAdditional(zeroEnergy, registries);
        for (int tick = 0; tick < 64; tick++) {
            restoredZero.tickMachine(null);
        }
        assertTrue(restoredZero.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty(),
            "a zero-energy pending job is rejected");

        CompoundTag tooMany = original.copy();
        CompoundTag pending = tooMany.getCompound("gt6modern_bumblelyzer").getCompound("pending");
        ItemStack oversized = ItemStack.parse(registries, pending.getCompound("output")).orElseThrow();
        oversized.setCount(65);
        pending.put("output", oversized.save(registries));
        BumblelyzerBlockEntity restoredMany = analyzer(1);
        restoredMany.loadAdditional(tooMany, registries);
        for (int tick = 0; tick < 64; tick++) {
            restoredMany.tickMachine(null);
        }
        assertTrue(restoredMany.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty(),
            "a batch above the legacy parallel limit is rejected");
    }

    @Test
    void persistenceResumesPassThroughBatch() {
        BumblelyzerBlockEntity analyzer = analyzer(2);
        ItemStack scanned = bee(true);
        scanned.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, scanned);
        charge(analyzer, 16000);
        analyzer.tickMachine(null);
        assertEquals(2, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "tier 2 accepts eight pass-through copies, leaving two");

        CompoundTag saved = new CompoundTag();
        HolderLookup.Provider registries = registries();
        analyzer.saveAdditional(saved, registries);
        BumblelyzerBlockEntity restored = analyzer(2);
        restored.loadAdditional(saved, registries);
        restored.tickMachine(null);
        ItemStack output = restored.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertEquals(8, output.getCount());
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(16000 - 8 * 16, restored.energyBuffer().storedUnits());
    }

    @Test
    void clientMirrorDataDrivesMenuAndServerDataSlotsIgnoreWrites() {
        SimpleContainerData mirror = new SimpleContainerData(BumblelyzerMenu.DATA_COUNT);
        mirror.set(0, 12);
        mirror.set(1, 64);
        mirror.set(2, 500);
        mirror.set(3, 8192);
        mirror.set(4, 750);
        mirror.set(5, 1000);
        mirror.set(6, 8);
        mirror.set(7, 1);
        BumblelyzerMenu menu = new BumblelyzerMenu(0, new Inventory(null),
            new ItemStackHandler(BumblelyzerBlockEntity.SLOT_COUNT), mirror,
            ContainerLevelAccess.NULL);
        assertEquals(12, menu.progressTicks());
        assertEquals(64, menu.durationTicks());
        assertEquals(20, menu.scaledProgress(108), "12/64 of the 108px progress bar");
        assertEquals(500, menu.storedEnergy());
        assertEquals(8192, menu.energyCapacity());
        assertEquals(750, menu.honeyAmount());
        assertEquals(1000, menu.honeyCapacity());
        assertEquals(8, menu.parallelCount());
        assertTrue(menu.active());
        mirror.set(1, 0);
        assertEquals(0, menu.scaledProgress(108), "a zero duration never divides by zero");

        BumblelyzerBlockEntity analyzer = analyzer(1);
        analyzer.menuData().set(0, 123456);
        assertEquals(0, analyzer.menuData().get(0), "server data slots are read-only");
        analyzer.menuData().set(2, 999);
        assertEquals(0, analyzer.menuData().get(2), "client writes cannot grant energy");
    }

    @Test
    void menuDataMirrorsActiveJobProgressEnergyHoneyAndBatch() {
        BumblelyzerBlockEntity analyzer = analyzer(5);
        ItemStack bees = bee(false);
        bees.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bees);
        ItemStack plates = plate();
        plates.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plates);
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 65536);

        BumblelyzerMenu menu = new BumblelyzerMenu(0, new Inventory(null), analyzer);
        assertEquals(65536, menu.storedEnergy());
        assertEquals(8192 * 600, menu.energyCapacity());
        assertEquals(1000, menu.honeyAmount());
        assertEquals(1000, menu.honeyCapacity());
        assertEquals(0, menu.progressTicks());
        assertEquals(0, menu.durationTicks());
        assertFalse(menu.active());
        assertEquals(0, menu.parallelCount());

        analyzer.tickMachine(null);
        assertEquals(64, menu.durationTicks());
        assertEquals(10, menu.parallelCount());
        assertTrue(menu.active());
        assertEquals(900, menu.honeyAmount(), "10 copies consume 100 mB honey");

        for (int tick = 0; tick < 10; tick++) {
            analyzer.tickMachine(null);
        }
        assertEquals(10, menu.progressTicks());
        assertEquals(16, menu.scaledProgress(108), "10/64 of the 108px progress bar");
        assertEquals(65536 - 10 * 160, menu.storedEnergy());
        for (int tick = 0; tick < 53; tick++) {
            analyzer.tickMachine(null);
        }
        assertTrue(menu.active());
        assertEquals(63, menu.progressTicks());
        analyzer.tickMachine(null);
        assertFalse(menu.active());
        assertEquals(0, menu.progressTicks());
        assertEquals(0, menu.durationTicks());
        assertEquals(0, menu.parallelCount());
        assertEquals(10, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).getCount());
    }

    @Test
    void parallelScanRunsUpToLegacySixtyFourOnHighTier() {
        BumblelyzerBlockEntity analyzer = analyzer(5);
        ItemStack bees = bee(false);
        bees.setCount(64);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bees);
        ItemStack plates = plate();
        plates.setCount(64);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plates);
        assertEquals(1000, analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE));
        charge(analyzer, 64L * 16 * 64);

        analyzer.tickMachine(null);
        assertEquals(0, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount());
        assertEquals(0, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(360, analyzer.tank().getFluidInTank(0).getAmount(),
            "64 scanned bees consume 640 mB honey");

        for (int tick = 0; tick < 63; tick++) {
            analyzer.tickMachine(null);
        }
        assertTrue(analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty(),
            "the 64th powered tick completes the whole batch");
        analyzer.tickMachine(null);
        ItemStack output = analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertEquals(64, output.getCount());
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(0, analyzer.energyBuffer().storedUnits(),
            "64 copies * 16 EU/t * 64 ticks");
    }

    @Test
    void tierOneParallelIsCappedByLegacyVoltageGate() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        ItemStack bees = bee(false);
        bees.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bees);
        ItemStack plates = plate();
        plates.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plates);
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 2048);

        analyzer.tickMachine(null);
        assertEquals(8, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "tier 1 NBT_INPUT 32 / mEUt 16 allows only two copies");
        assertEquals(8, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(980, analyzer.tank().getFluidInTank(0).getAmount());
        for (int tick = 0; tick < 64; tick++) {
            analyzer.tickMachine(null);
        }
        assertEquals(2, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).getCount());
        assertEquals(0, analyzer.energyBuffer().storedUnits());
    }

    @Test
    void partialOutputRoomLimitsBatchAndMatchingOutputIsKept() {
        BumblelyzerBlockEntity analyzer = analyzer(5);
        ItemStack bees = bee(false);
        bees.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bees);
        ItemStack plates = plate();
        plates.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plates);
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        ItemStack existing = bee(true);
        existing.setCount(60);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT, existing);
        charge(analyzer, 65536);

        analyzer.tickMachine(null);
        assertEquals(6, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "only four output slots are free");
        assertEquals(6, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(960, analyzer.tank().getFluidInTank(0).getAmount());
        for (int tick = 0; tick < 64; tick++) {
            analyzer.tickMachine(null);
        }
        ItemStack output = analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertEquals(64, output.getCount(), "the matching existing stack completes to a full stack");
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(65536 - 4L * 16 * 64, analyzer.energyBuffer().storedUnits());
    }

    @Test
    void passThroughBatchProcessesUpToVoltageGateWithoutConsumingPlates() {
        BumblelyzerBlockEntity analyzer = analyzer(2);
        ItemStack scanned = bee(true);
        scanned.setCount(10);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, scanned);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        charge(analyzer, 10L * 16 * 100); // enough packet multiples for tier 2 (128)

        analyzer.tickMachine(null);
        assertEquals(2, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "tier 2 NBT_INPUT 128 / mEUt 16 allows eight pass-through copies");
        assertEquals(1, analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount(),
            "pass-through consumes no plates");
        analyzer.tickMachine(null);
        ItemStack output = analyzer.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertEquals(8, output.getCount());
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
    }

    @Test
    void persistenceResumesParallelBatchCountAndEnergy() {
        BumblelyzerBlockEntity analyzer = analyzer(5);
        ItemStack bees = bee(false);
        bees.setCount(64);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bees);
        ItemStack plates = plate();
        plates.setCount(64);
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plates);
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(analyzer, 65536);
        analyzer.tickMachine(null);
        for (int tick = 0; tick < 10; tick++) {
            analyzer.tickMachine(null);
        }

        CompoundTag saved = new CompoundTag();
        HolderLookup.Provider registries = registries();
        analyzer.saveAdditional(saved, registries);

        BumblelyzerBlockEntity restored = analyzer(5);
        restored.loadAdditional(saved, registries);
        for (int tick = 0; tick < 53; tick++) {
            restored.tickMachine(null);
            assertTrue(restored.inventory()
                .getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        }
        restored.tickMachine(null);
        ItemStack output = restored.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT);
        assertEquals(64, output.getCount(), "all 64 pending scanned bees resume");
        assertEquals(Boolean.TRUE, output.get(Gt6DataComponents.BUMBLE_SCANNED.get()));
        assertEquals(0, restored.energyBuffer().storedUnits());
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

    @Test
    void visualStateMatchesLegacyActiveRunningAndIdleOverlaySelection() {
        BumblelyzerBlockEntity idle = analyzer(1);
        idle.tickMachine(null);
        assertEquals(BumblelyzerVisualState.IDLE, idle.visualState(),
            "an unpowered idle machine uses the static overlay");

        BumblelyzerBlockEntity running = analyzer(1);
        charge(running, 32); // one tier-1 packet; NBT_INPUT / 2 = 16
        assertEquals(32, running.energyBuffer().storedUnits());
        running.tickMachine(null);
        assertEquals(BumblelyzerVisualState.RUNNING, running.visualState(),
            "stored energy at least NBT_INPUT/2 shows overlay_running while idle");

        BumblelyzerBlockEntity active = analyzer(1);
        active.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        active.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        active.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
        charge(active, 32);
        active.tickMachine(null);
        assertEquals(BumblelyzerVisualState.ACTIVE, active.visualState(),
            "starting a job uses overlay_active");
        active.tickMachine(null);
        assertEquals(BumblelyzerVisualState.ACTIVE, active.visualState());
        active.tickMachine(null);
        assertEquals(0, active.energyBuffer().storedUnits());
        assertEquals(BumblelyzerVisualState.ACTIVE, active.visualState(),
            "the powered tick that drains the buffer is still active");
        active.tickMachine(null);
        assertEquals(BumblelyzerVisualState.IDLE, active.visualState(),
            "an active job without enough energy falls back to the static overlay");
    }

    @Test
    void visualStateSelectionUsesLegacyHalfPacketThreshold() {
        assertEquals(BumblelyzerVisualState.ACTIVE,
            BumblelyzerBlockEntity.chooseVisualState(true, false, 16, 64),
            "D222: a started fixed-rate run stays active below NBT_INPUT/2");
        assertEquals(BumblelyzerVisualState.ACTIVE,
            BumblelyzerBlockEntity.chooseVisualState(true, true, 0, 64),
            "the completing tick stays active for one tick like legacy doActive");
        assertEquals(BumblelyzerVisualState.RUNNING,
            BumblelyzerBlockEntity.chooseVisualState(false, true, 64, 64));
        assertEquals(BumblelyzerVisualState.IDLE,
            BumblelyzerBlockEntity.chooseVisualState(false, true, 63, 64));
        assertEquals(BumblelyzerVisualState.IDLE,
            BumblelyzerBlockEntity.chooseVisualState(false, false, 16, 64),
            "an unpowered active job is neither active nor running");
    }

    @Test
    void startRequiresLegacyHalfPacketThresholdAndNeverConsumesInputsWithoutEnergy() {
        BumblelyzerBlockEntity zero = analyzer(2);
        fillScanningInputs(zero);
        zero.tickMachine(null);
        assertEquals(0, zero.energyBuffer().storedUnits());
        assertEquals(1, zero.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "zero energy must not start a run or consume the bee");
        assertEquals(1, zero.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(1000, zero.tank().getFluidInTank(0).getAmount());
        assertEquals(BumblelyzerVisualState.IDLE, zero.visualState());

        BumblelyzerBlockEntity low = analyzer(2);
        fillScanningInputs(low);
        charge(low, 128); // one tier-2 packet; NBT_INPUT / 2 = 64
        assertTrue(low.energyBuffer().consumeExact(96, false));
        assertEquals(32, low.energyBuffer().storedUnits());
        low.tickMachine(null);
        assertEquals(1, low.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "below NBT_INPUT/2 the job must not start");
        assertEquals(1, low.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
        assertEquals(1000, low.tank().getFluidInTank(0).getAmount());
        assertEquals(BumblelyzerVisualState.IDLE, low.visualState());

        BumblelyzerBlockEntity ready = analyzer(2);
        fillScanningInputs(ready);
        charge(ready, 128);
        ready.tickMachine(null);
        assertEquals(0, ready.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount(),
            "with at least half a packet the run starts");
        assertEquals(BumblelyzerVisualState.ACTIVE, ready.visualState());
        assertTrue(ready.energyBuffer().consumeExact(80, false)); // 128 -> 48, below 64
        ready.tickMachine(null); // fixed-rate 16-unit tick still progresses
        assertEquals(32, ready.energyBuffer().storedUnits());
        assertEquals(BumblelyzerVisualState.ACTIVE, ready.visualState(),
            "D222: a started fixed-rate run continues below NBT_INPUT/2");
    }

    @Test
    void completionTickStaysActiveThenFallsBackToRunningOrIdle() {
        BumblelyzerBlockEntity drained = analyzer(1);
        fillScanningInputs(drained);
        charge(drained, 1024);
        drained.tickMachine(null);
        for (int tick = 0; tick < 63; tick++) {
            drained.tickMachine(null);
        }
        assertTrue(drained.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        assertEquals(BumblelyzerVisualState.ACTIVE, drained.visualState());
        drained.tickMachine(null); // completing powered tick
        assertFalse(drained.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        assertEquals(0, drained.energyBuffer().storedUnits());
        assertEquals(BumblelyzerVisualState.ACTIVE, drained.visualState(),
            "the completing tick still shows overlay_active");
        drained.tickMachine(null);
        assertEquals(BumblelyzerVisualState.IDLE, drained.visualState());

        BumblelyzerBlockEntity energized = analyzer(1);
        fillScanningInputs(energized);
        charge(energized, 2048);
        energized.tickMachine(null);
        for (int tick = 0; tick < 64; tick++) {
            energized.tickMachine(null);
        }
        assertFalse(energized.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        energized.tickMachine(null);
        assertEquals(BumblelyzerVisualState.RUNNING, energized.visualState(),
            "an energized idle machine shows overlay_running after completion");
    }

    @Test
    void blockStateUpdateHelperChangesOnlySupportedState() {
        BlockState idle = Gt6Blocks.BUMBLELYZERS.get(0).get().defaultBlockState();
        assertEquals(BumblelyzerVisualState.IDLE, idle.getValue(BumblelyzerBlock.VISUAL_STATE));
        BlockState active = BumblelyzerBlockEntity.withVisualState(
            idle, BumblelyzerVisualState.ACTIVE);
        assertEquals(BumblelyzerVisualState.ACTIVE,
            active.getValue(BumblelyzerBlock.VISUAL_STATE));
        assertEquals(BumblelyzerVisualState.IDLE,
            BumblelyzerBlockEntity.withVisualState(active, BumblelyzerVisualState.IDLE)
                .getValue(BumblelyzerBlock.VISUAL_STATE));
        BlockState stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        assertSame(stone, BumblelyzerBlockEntity.withVisualState(
            stone, BumblelyzerVisualState.ACTIVE),
            "blocks without the machine_state property are left untouched");
    }

    private static void fillScanningInputs(BumblelyzerBlockEntity analyzer) {
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
    }

    @Test
    void automationItemSidesFollowLegacyRelativeTable() {
        BumblelyzerBlockEntity north = analyzer(1); // default facing NORTH
        for (Direction side : new Direction[] {Direction.UP, Direction.EAST}) {
            var handler = north.itemHandler(side);
            assertNotNull(handler, "input side " + side);
            assertEquals(2, handler.getSlots());
            // Legacy canInsertItem2 only admits the bee (slot 0) and tiny paper plate (slot 1).
            assertEquals(2, handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 2), false).getCount(),
                "cobblestone is refused by the bee slot");
            assertEquals(3, handler.insertItem(1, new ItemStack(Items.PAPER, 3), false).getCount(),
                "vanilla paper is not a tiny paper plate");
            assertTrue(handler.insertItem(0, bee(false), false).isEmpty());
            assertEquals(1, north.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_BEE).getCount());
            assertTrue(handler.extractItem(0, 1, false).isEmpty(),
                "legacy canExtractItem2 refuses input slots");
            assertTrue(handler.insertItem(1, plate(), false).isEmpty());
            assertEquals(1, north.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE).getCount());
            north.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_BEE, ItemStack.EMPTY);
            north.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_PLATE, ItemStack.EMPTY);
        }
        north.inventory().setStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT,
            new ItemStack(Items.DIAMOND, 3));
        for (Direction side : new Direction[] {Direction.DOWN, Direction.WEST}) {
            var handler = north.itemHandler(side);
            assertNotNull(handler, "output side " + side);
            assertEquals(1, handler.getSlots());
            assertTrue(handler.getStackInSlot(0).is(Items.DIAMOND));
            assertEquals(1, handler.insertItem(0, new ItemStack(Items.DIAMOND, 1), false).getCount(),
                "legacy canInsertItem2 refuses the output slot");
            assertEquals(3, handler.extractItem(0, 3, true).getCount());
        }
        assertEquals(3, north.itemHandler(Direction.DOWN).extractItem(0, 3, false).getCount());
        assertTrue(north.inventory().getStackInSlot(BumblelyzerBlockEntity.SLOT_OUTPUT).isEmpty());
        assertNull(north.itemHandler(Direction.NORTH), "FRONT exposes no item access");
        assertNull(north.itemHandler(Direction.SOUTH), "BACK exposes no item access");
        assertSame(north.inventory(), north.itemHandler(null));

        // Rotate the machine: LEFT becomes SOUTH and RIGHT becomes NORTH for an east-facing body.
        BumblelyzerBlockEntity east = analyzerFacing(1, Direction.EAST);
        assertNotNull(east.itemHandler(Direction.UP));
        assertNotNull(east.itemHandler(Direction.SOUTH));
        assertNull(east.itemHandler(Direction.EAST));
        assertNotNull(east.itemHandler(Direction.DOWN));
        assertNotNull(east.itemHandler(Direction.NORTH));
        assertNull(east.itemHandler(Direction.WEST));
    }

    @Test
    void automationSidesFollowRotationOfExistingEntity() {
        BumblelyzerBlockEntity analyzer = analyzerFacing(1, Direction.NORTH);
        assertSame(analyzer.nativeEnergyHandler(), analyzer.energyHandler(Direction.SOUTH));

        analyzer.setBlockState(analyzer.getBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));

        assertNull(analyzer.itemHandler(Direction.EAST));
        assertNull(analyzer.itemHandler(Direction.WEST));
        assertEquals(2, analyzer.itemHandler(Direction.SOUTH).getSlots());
        assertEquals(1, analyzer.itemHandler(Direction.NORTH).getSlots());
        assertNull(analyzer.energyHandler(Direction.SOUTH));
        assertSame(analyzer.nativeEnergyHandler(), analyzer.energyHandler(Direction.WEST));
    }

    @Test
    void tankFillsOnlyOnVerticalSidesAndNeverDrains() {
        BumblelyzerBlockEntity analyzer = analyzer(1);
        var honey = new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 100);
        assertNull(analyzer.fluidHandler(Direction.NORTH));
        assertNull(analyzer.fluidHandler(Direction.EAST));
        assertNull(analyzer.fluidHandler(Direction.WEST));
        assertNull(analyzer.fluidHandler(Direction.SOUTH));
        for (Direction side : new Direction[] {Direction.UP, Direction.DOWN}) {
            var handler = analyzer.fluidHandler(side);
            assertNotNull(handler, "tank side " + side);
            assertEquals(1, handler.getTanks());
            assertTrue(handler.drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty());
            assertEquals(100, handler.fill(honey, IFluidHandler.FluidAction.EXECUTE));
            assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "the input tank never drains through automation");
        }
        assertSame(analyzer.tank(), analyzer.fluidHandler(null));
        assertEquals(200, analyzer.tank().drain(200, IFluidHandler.FluidAction.EXECUTE).getAmount());
    }

    @Test
    void energyAcceptedOnlyFromTheBackFace() {
        BumblelyzerBlockEntity north = analyzer(1);
        assertSame(north.nativeEnergyHandler(), north.energyHandler(Direction.SOUTH));
        for (Direction side : new Direction[] {Direction.UP, Direction.DOWN, Direction.NORTH,
                Direction.EAST, Direction.WEST}) {
            assertNull(north.energyHandler(side), "energy face " + side);
        }
        assertSame(north.nativeEnergyHandler(), north.energyHandler(null));
        BumblelyzerBlockEntity west = analyzerFacing(1, Direction.WEST);
        assertSame(west.nativeEnergyHandler(), west.energyHandler(Direction.EAST));
        assertNull(west.energyHandler(Direction.WEST));
    }
}
