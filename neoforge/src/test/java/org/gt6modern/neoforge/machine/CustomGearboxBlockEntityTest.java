// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.CustomGearboxDefinition;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CustomGearboxBlockEntityTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    static CustomGearboxBlockEntity owner(int id) {
        var block = (CustomGearboxBlock) Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/gear_box/" + id)).get();
        return new CustomGearboxBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    private static CustomGearboxBlockEntity load(int id, CompoundTag tag) {
        return assertInstanceOf(CustomGearboxBlockEntity.class, BlockEntity.loadStatic(BlockPos.ZERO, owner(id).getBlockState(), tag, REGISTRIES));
    }
    @Test void everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers() {
        for (var definition : CustomGearboxDefinition.all()) {
            var host = owner(definition.legacyId()); host.configure(1 | 4 | 64);
            host.attachments().install(AttachmentSide.EAST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            host.state().inject(0, 8, 9, false, (s,v,n) -> 0); host.state().setJammed(true);
            var saved = host.saveWithFullMetadata(REGISTRIES); var fresh = load(definition.legacyId(), saved);
            assertEquals(1 | 4 | 64, fresh.configuration()); assertTrue(fresh.state().jammed());
            assertEquals(0, fresh.state().currentPower()); assertEquals(0, fresh.rotationData());
            assertEquals(0, fresh.rotationReading().value()); assertEquals(definition.maximumSpeed() * 16, fresh.rotationReading().max());
            assertEquals(host.attachments().savePersistent(), fresh.attachments().savePersistent());
            assertEquals(saved, fresh.saveWithFullMetadata(REGISTRIES));
            assertFalse(fresh.live()); assertNull(fresh.nativeEnergyHandler(net.minecraft.core.Direction.DOWN));
        }
    }
    @Test void itemCarriesAssemblyNotJamOrRuntimeAndInvalidConfigurationCannotInstall() {
        var host = owner(24779); host.configure(5 | 128); host.toggleJam();
        var item = new ItemStack(host.getBlockState().getBlock()); host.writeItem(item);
        var placed = owner(24779); placed.readItem(item);
        assertEquals(host.configuration(), placed.configuration()); assertFalse(placed.state().jammed());
        assertEquals(0, placed.state().currentPower());
        var tag = item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
        tag.getCompound("CustomGearbox").putInt("Configuration", 256);
        item.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        var rejected = owner(24779); rejected.readItem(item); assertEquals(0, rejected.configuration());
    }
    @Test void oldGenericOuterIdentityPreservesCoverAndOpaqueEnergyWithoutReplayingPackets() {
        for (var definition : CustomGearboxDefinition.all()) {
            var original = new MachineBlockEntity(BlockPos.ZERO, owner(definition.legacyId()).getBlockState(),
                org.gt6modern.core.registry.NamespacedId.parse(definition.id()));
            original.attachments().install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            assertEquals(73, original.nativeEnergyHandler(net.minecraft.core.Direction.WEST).receive(
                new org.gt6modern.core.energy.EnergyPacket(StarterEnergyTypes.HEAT, 1, 73), false).acceptedPackets());
            var raw = original.saveWithFullMetadata(REGISTRIES);
            assertEquals("gt6modern:machine_gear_box", raw.getString("id"));
            var packet = raw.getCompound("gt6modern_machine").getCompound("energy").copy();
            assertEquals(StarterEnergyTypes.HEAT, PacketEnergyNbt.read(packet).energyType());
            var fresh = load(definition.legacyId(), raw);
            assertSame(Gt6BlockEntities.CUSTOM_GEARBOX.get(), fresh.getType()); assertFalse(fresh.hasUnreadableState());
            assertEquals(0, fresh.configuration()); assertEquals(0, fresh.state().currentPower());
            assertEquals(original.attachments().savePersistent(), fresh.attachments().savePersistent());
            assertEquals(packet, fresh.saveWithoutMetadata(REGISTRIES).getCompound(CustomGearboxBlockEntity.DATA).get("legacy_packet"));
        }
    }
    @Test void malformedFutureAndForeignSavesRemainOpaqueAndRejectAttachmentOrPacketMutation() {
        var valid = owner(24779).saveWithFullMetadata(REGISTRIES);
        for (String field : new String[]{"schema_version", "machine_id", "configuration", "jammed", "covers"}) {
            var bad = valid.copy();
            if (field.equals("covers")) bad.getCompound("gt6modern_energy_covers").put("covers", StringTag.valueOf("wrong"));
            else bad.getCompound(CustomGearboxBlockEntity.DATA).put(field, StringTag.valueOf("wrong"));
            var host = load(24779, bad); assertTrue(host.hasUnreadableState());
            assertEquals(bad, host.saveWithFullMetadata(REGISTRIES)); assertFalse(host.canInstallAttachment(AttachmentSide.UP));
            host.configure(5); host.setMachineOn(true); assertEquals(0, host.configuration());
            host.loadWithComponents(new CompoundTag(), REGISTRIES); assertTrue(host.hasUnreadableState());
            host.loadWithComponents(valid, REGISTRIES); assertFalse(host.hasUnreadableState());
        }
    }
    @Test void updatesCarryOnlyValidatedVisualAssemblyAndCovers() {
        var host = owner(24779); host.configure(5);
        var update = host.getUpdateTag(REGISTRIES);
        assertEquals(5, update.getInt("gear_configuration")); assertFalse(update.contains(CustomGearboxBlockEntity.DATA));
        // Network packet construction requires a real Level; the lifecycle fixture asserts
        // getUpdatePacket and the exact transmitted tag on its live owner instead.
        host.handleUpdateTag(update, REGISTRIES);
        update.putInt("gear_configuration", -1); host.handleUpdateTag(update, REGISTRIES);
        assertEquals(5, host.configuration());
    }
    @Test void diagnosticRecheckPreservesRetainedPacketsAndTelemetryInsteadOfReconfiguring() {
        var host = owner(24779); host.configure(5);
        assertEquals(3, host.state().inject(0, 16, 3, false, (s,v,n) -> 0).acceptedPackets());
        host.state().tick((s,v,n) -> 0);
        long power=host.state().currentPower(), speed=host.state().currentSpeed();
        int rotations=host.rotationData(), inputs=host.state().lastInputSides();
        assertTrue(host.recheckGears()); assertTrue(host.recheckGears());
        assertEquals(power,host.state().currentPower()); assertEquals(speed,host.state().currentSpeed());
        assertEquals(rotations,host.rotationData()); assertEquals(inputs,host.state().lastInputSides());
        assertEquals(0,host.rotationReading().value()); assertFalse(host.state().jammed());
        assertEquals(0,host.state().inject(0,16,1,false,(s,v,n)->0).acceptedPackets());
        host.state().tick((s,v,n)->n);
        assertEquals(48,host.rotationReading().value()); assertEquals(0,host.state().currentPower());
        assertTrue(host.recheckGears()); assertEquals(48,host.rotationReading().value());
        host.state().setJammed(true); assertTrue(host.recheckGears()); assertTrue(host.state().jammed());
        host.configure(21); assertFalse(host.recheckGears());
    }

}
