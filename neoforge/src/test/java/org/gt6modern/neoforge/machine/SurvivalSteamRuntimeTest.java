// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

/** Production boundaries required by legacy GeneratorSolid and BoilerTank. */
class SurvivalSteamRuntimeTest {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void legacySolidSchemasPreservePreviouslyVisibleAshInsteadOfGuessingFromCurrentFuel(int id) {
        for (int schema : new int[]{1, 2}) {
            var runtime = machine(id).survivalSteam();
            var old = runtime.save(); old.putInt("schema", schema);
            old.remove("ash_form"); old.remove("pending_form");
            old.putString("fuel", schema == 1 ? "coal" : "gt6modern:prismane");
            old.putString("fuel_form", "dust"); old.putInt("fuel_count", 1);
            old.putString("ash", schema == 1 ? "coal" : "gt6modern:dark_ashes"); old.putInt("ash_count", 2);
            old.putString("pending_type", schema == 1 ? "charcoal" : "gt6modern:dark_ashes"); old.putInt("pending_ash", 1);
            runtime.load(old);
            assertEquals("dust_small", runtime.box.snapshot().ashForm());
            assertEquals("dust_small", runtime.box.snapshot().pendingForm());
            assertEquals(2, runtime.box.snapshot().ashCount());
            assertEquals(1, runtime.box.snapshot().pendingAsh());
            var current = runtime.save(); assertEquals(3, current.getInt("schema"));
            var restored = machine(id).survivalSteam(); restored.load(current);
            assertEquals(runtime.box.snapshot(), restored.box.snapshot());
            assertTrue(net.minecraft.world.item.ItemStack.matches(runtime.pendingAsh(), restored.pendingAsh()));
            assertTrue(net.minecraft.world.item.ItemStack.matches(runtime.playerExtract(), restored.playerExtract()));
        }
        assertEquals(2, machine(1202).survivalSteam().save().getInt("schema"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void malformedAshFormsCannotPartiallyReplaceExistingState(int id) {
        var runtime = machine(id).survivalSteam();
        runtime.box.insert("gt6modern:coal_coke", "dust", 1, false); runtime.ignite(); runtime.box.tick(true);
        var before = runtime.box.snapshot(); var saved = runtime.save();
        for (String field : new String[]{"ash_form", "pending_form"}) {
            var missing = saved.copy(); missing.remove(field);
            assertThrows(IllegalArgumentException.class, () -> runtime.load(missing));
            assertEquals(before, runtime.box.snapshot());
        }
        var invalid = saved.copy(); invalid.putString("pending_form", "ingot");
        assertThrows(IllegalArgumentException.class, () -> runtime.load(invalid));
        assertEquals(before, runtime.box.snapshot());
        var oldUnknown = saved.copy(); oldUnknown.putInt("schema", 2); oldUnknown.putString("pending_type", "gt6modern:unknown");
        assertThrows(IllegalArgumentException.class, () -> runtime.load(oldUnknown));
        assertEquals(before, runtime.box.snapshot());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102, coal_coke, tiny_dust", "1199, coal_coke, tiny_dust", "1102, prismane, dust", "1199, prismane, dust"})
    void ashFormReproPendingSaveInventoryExtractionAndRemovalPayload(int id, String fuel, String form) {
        var box = machine(id);
        var input = org.gt6modern.neoforge.item.MaterialFormStacks.create(
            org.gt6modern.core.material.MaterialId.parse("gt6modern:" + fuel), "dust", 1);
        assertTrue(box.itemHandler(Direction.UP).insertItem(0, input, false).isEmpty());
        var runtime = box.survivalSteam();
        runtime.ignite(); runtime.box.tick(true);
        var expected = org.gt6modern.neoforge.item.MaterialFormStacks.create(
            org.gt6modern.core.material.MaterialId.parse("gt6modern:dark_ashes"), form, 1);
        var pending = runtime.pendingAsh(); // MachineBlock.onRemove uses this exact payload.
        var saved = new net.minecraft.nbt.CompoundTag(); box.saveAdditional(saved, registries());
        var restored = machine(id); restored.loadAdditional(saved, registries());
        var restoredPending = restored.survivalSteam().pendingAsh();
        for (int i = 0; i < 30000; i++) restored.survivalSteam().box.tick(true);
        var stored = restored.itemHandler(Direction.UP).getStackInSlot(1).copy();
        var storedSave = new net.minecraft.nbt.CompoundTag(); restored.saveAdditional(storedSave, registries());
        var finalOwner = machine(id); finalOwner.loadAdditional(storedSave, registries());
        var recovered = finalOwner.itemHandler(Direction.UP).extractItem(1, 64, false);
        assertAll(
            () -> assertTrue(net.minecraft.world.item.ItemStack.matches(expected, pending), "pending destruction payload: " + pending + " expected " + expected),
            () -> assertTrue(net.minecraft.world.item.ItemStack.matches(expected, restoredPending), "pending save reload"),
            () -> assertTrue(net.minecraft.world.item.ItemStack.matches(expected, stored), "output inventory and destruction payload"),
            () -> assertTrue(net.minecraft.world.item.ItemStack.matches(expected, recovered), "saved output extraction")
        );
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void ashFormReproDifferentFormsMustKeepPendingBackpressure(int id) {
        var host = machine(id);
        var box = host.survivalSteam().box;
        box.insert("gt6modern:coal_coke", "dust", 1, false); box.ignite();
        for (int i = 0; i < 30000; i++) box.tick(true);
        assertEquals(1, box.snapshot().ashCount());
        box.insert("gt6modern:prismane", "dust", 1, false); box.ignite(); box.tick(true);
        box.insert("gt6modern:coal", "dust", 1, false);
        for (int i = 0; i < 30000; i++) box.tick(true);
        var state = box.snapshot();
        assertAll(
            () -> assertEquals(1, state.ashCount(), "different ash forms must not stack"),
            () -> assertEquals(1, state.pendingAsh(), "incompatible pending ash must remain"),
            () -> assertEquals(1, state.fuelCount(), "pending mismatch must block next fuel")
        );
        assertEquals("tiny_dust", state.ashForm());
        assertEquals("dust", state.pendingForm());
        var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, registries());
        var restored = machine(id); restored.loadAdditional(saved, registries());
        assertEquals(state, restored.survivalSteam().box.snapshot());
        var taken = restored.survivalSteam().playerExtract();
        var expected = org.gt6modern.neoforge.item.MaterialFormStacks.create(
            org.gt6modern.core.material.MaterialId.parse("gt6modern:dark_ashes"), "tiny_dust", 1);
        assertTrue(net.minecraft.world.item.ItemStack.matches(expected, taken));
        restored.survivalSteam().ignite(); restored.survivalSteam().box.tick(true);
        assertEquals("dust", restored.survivalSteam().box.snapshot().ashForm());
        assertEquals("dust_small", restored.survivalSteam().box.snapshot().pendingForm());
        assertEquals(0, restored.survivalSteam().box.snapshot().fuelCount());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102, 1", "1102, 64", "1199, 1", "1199, 64"})
    void rejectedDifferentFuelFormSurvivesSaveAndPlayerExtraction(int id, int count) {
        var dust = org.gt6modern.neoforge.item.MaterialFormStacks.create(
            org.gt6modern.core.material.MaterialId.parse("gt6modern:coal"), "dust_tiny", count);
        var coal = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, count);
        for (boolean storeDust : new boolean[]{true, false}) {
            var stored = (storeDust ? dust : coal).copy();
            var offered = (storeDust ? coal : dust).copyWithCount(1);
            var box = machine(id);
            assertTrue(box.itemHandler(Direction.UP).insertItem(0, stored, false).isEmpty());
            var before = box.survivalSteam().save();
            for (boolean simulate : new boolean[]{true, false}) {
                var rejected = box.itemHandler(Direction.UP).insertItem(0, offered, simulate);
                assertTrue(net.minecraft.world.item.ItemStack.matches(offered, rejected), "different form must be returned intact");
                assertEquals(before, box.survivalSteam().save(), "rejection must not retag stored fuel");
            }
            var saved = new net.minecraft.nbt.CompoundTag();
            box.saveAdditional(saved, registries());
            var restored = machine(id);
            restored.loadAdditional(saved, registries());
            assertTrue(net.minecraft.world.item.ItemStack.matches(stored, restored.itemHandler(Direction.UP).getStackInSlot(0)));
            assertTrue(net.minecraft.world.item.ItemStack.matches(stored, restored.survivalSteam().playerExtract()), "player must recover the original form and count");
            assertTrue(restored.survivalSteam().playerExtract().isEmpty(), "no replay extraction");
            assertTrue(restored.itemHandler(Direction.UP).insertItem(0, offered, false).isEmpty());
            assertTrue(net.minecraft.world.item.ItemStack.matches(offered, restored.survivalSteam().playerExtract()));
        }
    }

    @Test
    void brick1199HasRealInventoryAndItsOwnRate() {
        var box = machine(1199);
        assertNotNull(box.itemHandler(Direction.UP));
        assertEquals(2, box.itemHandler(Direction.UP).getSlots());
        assertTrue(box.itemHandler(Direction.UP).insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL), false).isEmpty());
        box.survivalSteam().ignite(); box.survivalSteam().box.tick(true);
        assertEquals(10000, box.survivalSteam().box.snapshot().heat());
        assertEquals(16, box.survivalSteam().box.tick(true).heat());
    }

    @Test
    void brick1199RoundTripsPaidFuelAndRejectsBronzeState() {
        var box = machine(1199);
        assertTrue(box.itemHandler(Direction.UP).insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 2), false).isEmpty());
        box.survivalSteam().ignite(); box.survivalSteam().box.tick(true);
        var saved = new net.minecraft.nbt.CompoundTag(); box.saveAdditional(saved, registries());
        var restored = machine(1199); restored.loadAdditional(saved, registries());
        assertEquals(box.survivalSteam().box.snapshot(), restored.survivalSteam().box.snapshot());
        var before = restored.survivalSteam().box.snapshot();
        var bad=saved.copy();bad.getCompound("gt6modern_machine").getCompound("survival_steam").putString("kind", "solid_bronze");
        restored.loadAdditional(bad, registries());assertEquals(before,restored.survivalSteam().box.snapshot());
    }

    @Test
    void solidBurningBoxHasRealFuelAndAshInventory() {
        // A catalog shell without a fuel inventory cannot implement fuel consumption.
        MachineBlockEntity box = machine(1102);
        assertNotNull(box.itemHandler(Direction.UP), "1102 must accept real fuel items");
        assertEquals(2, box.itemHandler(Direction.UP).getSlots());
        assertTrue(box.itemHandler(Direction.UP).getStackInSlot(0).isEmpty());
        assertTrue(box.itemHandler(Direction.UP).getStackInSlot(1).isEmpty());
        assertNull(box.nativeEnergyHandler(Direction.UP), "burning box is a HU emitter, not a receiver");
    }

    @Test
    void bronzeBoilerHasRealWaterInputWithoutDrainableSteamBypass() {
        // BoilerTank.getFluidTankFillable2 permits bottom and horizontal water input.
        MachineBlockEntity boiler = machine(1202);
        assertNotNull(boiler.fluidHandler(Direction.DOWN), "1202 must expose a real water tank");
        assertNotNull(boiler.fluidHandler(Direction.NORTH));
        assertEquals(4000, boiler.fluidHandler(Direction.DOWN).getTankCapacity(0));
        assertNull(boiler.fluidHandler(Direction.UP), "steam is actively pushed above half pressure");
    }

    @Test
    void actualCoalInsertionIgnitionAndAshAreConservedAcrossReload() {
        MachineBlockEntity box = machine(1102);
        var items = box.itemHandler(Direction.UP);
        assertEquals(3, items.insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 3), false).getCount());
        assertTrue(items.insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 3), true).isEmpty());
        assertTrue(items.getStackInSlot(0).isEmpty());
        assertTrue(items.insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 3), false).isEmpty());
        box.survivalSteam().ignite();
        box.survivalSteam().box.tick(true);
        assertEquals(2, items.getStackInSlot(0).getCount());
        assertEquals(30000, box.survivalSteam().box.snapshot().heat());
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        box.saveAdditional(saved, registries());
        MachineBlockEntity restored = machine(1102);
        restored.loadAdditional(saved, registries());
        assertEquals(box.survivalSteam().box.snapshot(), restored.survivalSteam().box.snapshot());
        for (int i=0; i<1249; i++) restored.survivalSteam().box.tick(true);
        var ash = restored.itemHandler(Direction.DOWN).extractItem(1, 64, false);
        assertEquals(1, ash.getCount());
        assertEquals("gt6modern:dark_ashes", org.gt6modern.neoforge.item.MaterialFormStacks.material(ash).toString());
        assertEquals("dust_small", ((org.gt6modern.neoforge.item.MaterialFormItem)ash.getItem()).form().path());
        assertTrue(restored.itemHandler(Direction.DOWN).extractItem(1, 64, false).isEmpty());
    }

    @Test
    void boilerUsesRealHuWaterAndRejectsForeignOrMalformedSaveAtomically() {
        MachineBlockEntity boiler = machine(1202);
        var handler = boiler.fluidHandler(Direction.DOWN);
        var water = new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
        assertEquals(1000, handler.fill(water, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
        var packet = new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 24, 1);
        assertEquals(1, boiler.nativeEnergyHandler(Direction.DOWN).receive(packet, true).acceptedPackets());
        assertEquals(0, boiler.survivalSteam().boiler.snapshot().heat());
        for (int i=0; i<10; i++) boiler.nativeEnergyHandler(Direction.DOWN).receive(packet, false);
        boiler.survivalSteam().boiler.tick(false);
        assertEquals(997, handler.getFluidInTank(0).getAmount());
        assertEquals(480, boiler.survivalSteam().boiler.snapshot().steam());
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        boiler.saveAdditional(saved, registries());
        MachineBlockEntity restored = machine(1202);
        restored.loadAdditional(saved, registries());
        var before = restored.survivalSteam().boiler.snapshot();
        assertEquals(boiler.survivalSteam().boiler.snapshot(), before);
        var malformed = saved.copy();
        malformed.getCompound("gt6modern_machine").getCompound("survival_steam").putInt("efficiency", 1);
        restored.loadAdditional(malformed, registries());
        assertEquals(before, restored.survivalSteam().boiler.snapshot());
        var foreign = saved.copy();
        foreign.getCompound("gt6modern_machine").putString("machine_id", "gt6modern:foreign");
        restored.loadAdditional(foreign, registries());
        assertEquals(before, restored.survivalSteam().boiler.snapshot());
    }

    private static net.minecraft.core.RegistryAccess registries() {
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    private static MachineBlockEntity machine(int legacyId) {
        return new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst());
    }
}
