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
    @org.junit.jupiter.params.provider.ValueSource(ints = {
        1100,1101,1103,1104,1105,1106,1107,1108,1109,1110,1111,1112,
        1150,1151,1152,1153,1154,1155,1156,1157,1158,1159,1160,1161,1162})
    void metalFamilyFuelSidesAndIdentityBoundSave(int id) {
        var host = machine(id);
        var runtime = host.survivalSteam();
        assertNotNull(runtime);
        assertNotNull(runtime.box);
        assertNull(host.itemHandler(host.facing()));
        for (var side : Direction.values()) {
            assertNull(host.nativeEnergyHandler(side), "no externally paid HU input");
            if (side != host.facing()) assertNotNull(host.itemHandler(side));
        }
        var handler = host.itemHandler(Direction.DOWN);
        var coal = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 2);
        assertTrue(handler.insertItem(0, coal, false).isEmpty());
        runtime.ignite();
        runtime.box.tick(true);
        var saved = new net.minecraft.nbt.CompoundTag();
        host.saveAdditional(saved, registries());
        assertEquals(id, saved.getCompound("gt6modern_machine").getCompound("survival_steam").getInt("legacy_id"));
        var restored = machine(id);
        restored.loadAdditional(saved, registries());
        assertFalse(restored.hasUnreadableSurvivalSteamState());
        assertEquals(runtime.box.snapshot(), restored.survivalSteam().box.snapshot());
        var bad = saved.copy();
        bad.getCompound("gt6modern_machine").getCompound("survival_steam").putInt("legacy_id", id == 1100 ? 1101 : 1100);
        restored.loadAdditional(bad, registries());
        assertTrue(restored.hasUnreadableSurvivalSteamState());
        var retained = new net.minecraft.nbt.CompoundTag(); restored.saveAdditional(retained, registries());
        assertEquals(bad.getCompound("gt6modern_machine"), retained.getCompound("gt6modern_machine"));
        assertEquals(runtime.box.snapshot(), restored.survivalSteam().box.snapshot());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1100,1104,1152,1154})
    void onlyEmptyKnownGenericMetalShellMigrates(int id) {
        var source = machine(id);
        var empty = new net.minecraft.nbt.CompoundTag(); source.saveAdditional(empty, registries());
        var envelope = empty.getCompound("gt6modern_machine");
        envelope.remove("survival_steam");
        envelope.put("energy", org.gt6modern.neoforge.energy.PacketEnergyNbt.write(
            new org.gt6modern.core.energy.PacketEnergySnapshot(1, source.energyState().emittedType(), 0, 0)));
        var upgraded = machine(id);
        upgraded.loadAdditional(empty, registries());
        assertFalse(upgraded.hasUnreadableSurvivalSteamState());
        assertEquals(0, upgraded.survivalSteam().box.snapshot().heat());
        assertEquals(0, upgraded.survivalSteam().box.snapshot().fuelCount());
        for (boolean unexplained : new boolean[]{false, true}) {
            var bad = empty.copy(); var old = bad.getCompound("gt6modern_machine");
            if (unexplained) old.putString("unknown_payload", "retain");
            else {
                old.getCompound("energy").putLong("stored_units", 100);
                old.getCompound("energy").putInt("last_sign", 1);
            }
            var refused = machine(id);
            refused.loadAdditional(bad, registries());
            assertTrue(refused.hasUnreadableSurvivalSteamState());
            assertNull(refused.itemHandler(Direction.DOWN));
            var retained = new net.minecraft.nbt.CompoundTag(); refused.saveAdditional(retained, registries());
            assertEquals(old, retained.getCompound("gt6modern_machine"));
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void sixPlanksRetainIdentityAcrossSaveAndRejectMismatchedFuel(int id) {
        var planks = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.OAK_PLANKS,
            net.minecraft.world.item.Items.SPRUCE_PLANKS, net.minecraft.world.item.Items.BIRCH_PLANKS,
            net.minecraft.world.item.Items.JUNGLE_PLANKS, net.minecraft.world.item.Items.ACACIA_PLANKS,
            net.minecraft.world.item.Items.DARK_OAK_PLANKS};
        for (var plank : planks) {
            var host = machine(id); var handler = host.itemHandler(Direction.UP);
            var modified = new net.minecraft.world.item.ItemStack(plank);
            modified.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("paid plank"));
            assertTrue(net.minecraft.world.item.ItemStack.matches(modified, handler.insertItem(0, modified, false)));
            assertTrue(handler.getStackInSlot(0).isEmpty());
            assertTrue(handler.insertItem(0, new net.minecraft.world.item.ItemStack(plank, 2), false).isEmpty());
            var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, registries());
            var restored = machine(id); restored.loadAdditional(saved, registries());
            assertFalse(restored.hasUnreadableSurvivalSteamState());
            assertTrue(restored.itemHandler(Direction.UP).getStackInSlot(0).is(plank));
            assertEquals(2, restored.itemHandler(Direction.UP).getStackInSlot(0).getCount());
            assertEquals(1, restored.itemHandler(Direction.UP).insertItem(0,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL), false).getCount());
            assertTrue(restored.survivalSteam().playerExtract().is(plank));
            var bad = saved.copy(); bad.getCompound("gt6modern_machine").getCompound("survival_steam")
                .putString("fuel_form", "vanilla_unknown_planks");
            var cold = machine(id); cold.loadAdditional(bad, registries());
            assertTrue(cold.hasUnreadableSurvivalSteamState());
            var retained = new net.minecraft.nbt.CompoundTag(); cold.saveAdditional(retained, registries());
            assertEquals(bad.get("gt6modern_machine"), retained.get("gt6modern_machine"));
        }
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102, unknown", "1199, unknown", "1102, missing", "1199, missing", "1202, missing", "1102, type", "1199, type", "1202, type", "1102, future", "1199, future", "1202, future", "1102, count", "1199, count", "1102, boolean", "1199, boolean", "1202, boolean", "1102, form", "1199, form", "1102, identity", "1199, identity", "1202, identity", "1102, covers", "1199, covers", "1202, covers", "1102, cover_sides", "1199, cover_sides", "1202, cover_sides", "1102, cover_host", "1199, cover_host", "1202, cover_host"})
    void unreadableColdAndLiveStateRoundTripsWithoutExposingItemsOrOverwritingRawData(int id, String damage) {
        for (boolean alreadyLoaded : new boolean[]{false, true}) {
            var source = machine(id);
            if (id != 1202) source.itemHandler(Direction.UP).insertItem(0,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 3), false);
            else source.fluidHandler(Direction.DOWN).fill(new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 1000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            var valid = new net.minecraft.nbt.CompoundTag(); source.saveAdditional(valid, registries());
            var bad = valid.copy();
            var envelope = bad.getCompound("gt6modern_machine");
            envelope.putString("unknown_extension", "preserve exactly");
            var steam = envelope.getCompound("survival_steam");
            switch (damage) {
                case "unknown" -> { steam.putInt("schema", 2); steam.remove("ash_form"); steam.remove("pending_form"); steam.putString("pending_type", "gt6modern:unknown"); steam.putInt("pending_ash", 1); }
                case "count" -> steam.putInt("fuel_count", -1);
                case "boolean" -> steam.putByte(id==1202?"distilled":"burning", (byte)2);
                case "form" -> { steam.putString("ash", "gt6modern:dark_ashes"); steam.putInt("ash_count",1); steam.putString("ash_form","unknown_form"); }
                case "identity" -> envelope.putString("machine_id", "gt6modern:foreign");
                case "covers" -> envelope.putString("covers", "invalid cover payload");
                case "cover_sides" -> {
                    var sides = new net.minecraft.nbt.ListTag();
                    sides.add(net.minecraft.nbt.StringTag.valueOf("paid cover data must survive"));
                    var covers=source.attachments().savePersistent(); covers.put("sides", sides);
                    envelope.put("covers",covers);
                    assertEquals(net.minecraft.nbt.Tag.TAG_STRING,((net.minecraft.nbt.ListTag)envelope.getCompound("covers").get("sides")).getElementType());
                }
                case "cover_host" -> {
                    var covers=source.attachments().savePersistent();covers.putString("host_state","unreadable host state");
                    envelope.put("covers",covers);
                    assertTrue(envelope.getCompound("covers").contains("host_state",net.minecraft.nbt.Tag.TAG_STRING));
                }
                case "missing" -> steam.remove("heat");
                case "future" -> steam.putInt("schema", 97);
                case "type" -> bad.putString("gt6modern_machine", "opaque wrong-type envelope");
                default -> throw new AssertionError(damage);
            }
            var host = machine(id);
            if (alreadyLoaded) host.loadAdditional(valid, registries());
            var staleItems = host.itemHandler(Direction.UP);
            var staleWater = host.fluidHandler(Direction.DOWN);
            var staleEnergy = host.nativeEnergyHandler(Direction.DOWN);
            host.loadAdditional(bad, registries());
            host.loadAdditional(new net.minecraft.nbt.CompoundTag(), registries()); // Missing root is a partial update.
            var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, registries());
            assertEquals(bad.get("gt6modern_machine"), saved.get("gt6modern_machine"), "cold/live save must preserve original failed tag");
            assertNull(host.itemHandler(Direction.UP)); assertNull(host.fluidHandler(Direction.DOWN)); assertNull(host.nativeEnergyHandler(Direction.DOWN));
            assertTrue(host.survivalSteam().playerExtract().isEmpty());
            assertTrue(host.survivalSteam().pendingAsh().isEmpty());
            if (staleItems != null) {
                assertTrue(staleItems.getStackInSlot(0).isEmpty());
                assertEquals(1, staleItems.insertItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL), false).getCount());
                assertTrue(staleItems.extractItem(1, 64, false).isEmpty());
            }
            if (staleWater != null) { assertTrue(staleWater.getFluidInTank(0).isEmpty()); assertEquals(0, staleWater.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)); }
            if (staleEnergy != null) assertEquals(0, staleEnergy.receive(new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 1, 24), false).acceptedPackets());
            var cold = machine(id); cold.loadAdditional(saved, registries());
            var savedAgain = new net.minecraft.nbt.CompoundTag(); cold.saveAdditional(savedAgain, registries());
            assertEquals(bad.get("gt6modern_machine"), savedAgain.get("gt6modern_machine"), "second cold reload/save must retain raw tag");
            // A clean reload is the recovery boundary; no item could be taken while quarantined.
            cold.loadAdditional(valid, registries());
            if (id != 1202) {
                assertEquals(3, cold.survivalSteam().playerExtract().getCount());
                assertTrue(cold.survivalSteam().playerExtract().isEmpty());
            } else assertEquals(1000, cold.fluidHandler(Direction.DOWN).getFluidInTank(0).getAmount());
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199, 1202})
    void coverlessSteamRecoveryClearsQuarantinedLayoutAndPreservesNormalLoads(int id) {
        var side=org.gt6modern.core.attachment.AttachmentSide.UP;
        for(boolean rejectedFirst:new boolean[]{true,false}) {
            var live=machine(id);
            live.attachments().install(side,org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
            live.loadAdditional(new net.minecraft.nbt.CompoundTag(),registries());
            assertTrue(live.attachments().attachment(side).isPresent(),"partial update discarded live cover");
            var clean=new net.minecraft.nbt.CompoundTag();machine(id).saveAdditional(clean,registries());
            clean.getCompound("gt6modern_machine").remove("covers");
            if(rejectedFirst) {
                var bad=clean.copy();bad.getCompound("gt6modern_machine").getCompound("survival_steam").remove("heat");
                live.loadAdditional(bad,registries());
                live.loadAdditional(new net.minecraft.nbt.CompoundTag(),registries());
                assertTrue(live.hasUnreadableSurvivalSteamState(),"partial update released rejected owner");
                var retained=new net.minecraft.nbt.CompoundTag();live.saveAdditional(retained,registries());
                assertEquals(bad.get("gt6modern_machine"),retained.get("gt6modern_machine"));
            }
            live.loadAdditional(clean,registries());
            assertFalse(live.hasUnreadableSurvivalSteamState());
            if(!rejectedFirst) {
                assertTrue(live.attachments().attachment(side).isPresent(),"normal coverless load must retain the existing layout");
                var normalSaved=new net.minecraft.nbt.CompoundTag();live.saveAdditional(normalSaved,registries());
                var normalReload=machine(id);normalReload.loadAdditional(normalSaved,registries());
                assertTrue(normalReload.attachments().attachment(side).isPresent(),"normal retained layout must persist");
                continue;
            }
            assertTrue(live.attachments().attachment(side).isEmpty(),"accepted coverless recovery resurrected old cover");
            assertTrue(live.attachments().remove(side).isEmpty(),"old cover refunded after recovery");
            var fresh=machine(id);fresh.loadAdditional(clean,registries());
            var liveSaved=new net.minecraft.nbt.CompoundTag();live.saveAdditional(liveSaved,registries());
            var freshSaved=new net.minecraft.nbt.CompoundTag();fresh.saveAdditional(freshSaved,registries());
            assertEquals(freshSaved.get("gt6modern_machine"),liveSaved.get("gt6modern_machine"),"cold/live recovery differ");
            var again=machine(id);again.loadAdditional(liveSaved,registries());
            assertTrue(again.attachments().attachment(side).isEmpty(),"old cover persisted again");
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199, 1202})
    void supportedCoverShapesAndUnknownExtensionKeysDoNotBlockSteamLoad(int id) {
        for (String shape : new String[]{"current", "without_host", "legacy_list", "absent", "extensions"}) {
            var source=machine(id);
            source.attachments().install(org.gt6modern.core.attachment.AttachmentSide.UP,org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
            if(id!=1202) source.survivalSteam().insert(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,2));
            var tag=new net.minecraft.nbt.CompoundTag();source.saveAdditional(tag,registries());
            var envelope=tag.getCompound("gt6modern_machine");
            var covers=envelope.getCompound("covers");
            switch(shape) {
                case "without_host" -> covers.remove("host_state");
                case "legacy_list" -> envelope.put("covers",new net.minecraft.nbt.ListTag());
                case "absent" -> envelope.remove("covers");
                case "extensions" -> { covers.putString("future_extension","allowed");covers.getCompound("host_state").putString("future_extension","allowed"); }
            }
            var first=machine(id);first.loadAdditional(tag,registries());
            assertFalse(first.hasUnreadableSurvivalSteamState(),shape);
            var saved=new net.minecraft.nbt.CompoundTag();first.saveAdditional(saved,registries());
            var second=machine(id);second.loadAdditional(saved,registries());
            assertFalse(second.hasUnreadableSurvivalSteamState(),shape);
            assertEquals(!shape.equals("absent")&&!shape.equals("legacy_list"),second.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isPresent(),shape);
            if(id!=1202) { assertEquals(2,second.survivalSteam().playerExtract().getCount());assertTrue(second.survivalSteam().playerExtract().isEmpty()); }
            else assertNotNull(second.fluidHandler(Direction.DOWN));
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102,1", "1102,2", "1102,3", "1199,1", "1199,2", "1199,3", "1202,1", "1202,2"})
    void validSolidAndBoilerSchemasSurviveTwoColdOwnerLoads(int id, int schema) {
        var original = machine(id);
        if (id != 1202) original.itemHandler(Direction.UP).insertItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,2),false);
        var saved = new net.minecraft.nbt.CompoundTag(); original.saveAdditional(saved,registries());
        var steam = saved.getCompound("gt6modern_machine").getCompound("survival_steam");
        steam.putInt("schema",schema);
        if (id != 1202 && schema < 3) { steam.remove("ash_form"); steam.remove("pending_form"); }
        if (id != 1202) {
            steam.putString("ash",schema==1?"coal":"gt6modern:dark_ashes");steam.putInt("ash_count",2);
            steam.putString("pending_type",schema==1?"coal":"gt6modern:dark_ashes");steam.putInt("pending_ash",1);
            if(schema==3) { steam.putString("ash_form","tiny_dust");steam.putString("pending_form","dust"); }
            if(schema==1) steam.putString("fuel","coal");
        }
        var first=machine(id);first.loadAdditional(saved,registries());
        var next=new net.minecraft.nbt.CompoundTag();first.saveAdditional(next,registries());
        var second=machine(id);second.loadAdditional(next,registries());
        if(id!=1202) {
            assertEquals(schema==3?"tiny_dust":"dust_small",second.survivalSteam().box.snapshot().ashForm());
            assertEquals(schema==3?"dust":"dust_small",second.survivalSteam().box.snapshot().pendingForm());
            assertEquals(1,second.survivalSteam().pendingAsh().getCount());
            assertEquals(2,second.survivalSteam().playerExtract().getCount()); // Ash first, then fuel exactly once.
            assertEquals(2,second.survivalSteam().playerExtract().getCount());
            assertTrue(second.survivalSteam().playerExtract().isEmpty());
        } else assertNotNull(second.fluidHandler(Direction.DOWN));
    }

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
