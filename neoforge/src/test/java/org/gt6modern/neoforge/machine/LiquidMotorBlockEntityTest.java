// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.LiquidMotorDefinition;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.*;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class LiquidMotorBlockEntityTest {
    static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    static LiquidMotorBlockEntity owner(int id) {
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return new LiquidMotorBlockEntity(BlockPos.ZERO,block.defaultBlockState());
    }
    static LiquidMotorBlockEntity load(int id,CompoundTag data) {
        return assertInstanceOf(LiquidMotorBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,owner(id).getBlockState(),data,REGISTRIES));
    }
    @Test void burnedFuelAndExhaustResumeWithIdenticalNextTickAcrossAllTiers() {
        for(var definition:LiquidMotorDefinition.all()) {
            var original=owner(definition.legacyId());
            original.motor.fill(new FluidVolume(FluidId.gt6Modern("diesel"),definition.tankCapacity()),false);
            original.motor.tick(); original.motor.setStopped(true);
            var fresh=load(definition.legacyId(),original.saveWithFullMetadata(REGISTRIES));
            assertFalse(fresh.hasUnreadableState());assertEquals(original.state(),fresh.state());
            assertEquals(original.motor.tick(),fresh.motor.tick()); assertEquals(original.state(),fresh.state());
        }
    }
    @Test void oldGenericOuterIdPreservesPaidCoversWithoutConvertingOpaqueEnergyToFuel() {
        for(var definition:LiquidMotorDefinition.all()) {
            var fixture=owner(definition.legacyId());
            fixture.attachments().install(AttachmentSide.NORTH,Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            var cover=fixture.attachments().savePersistent();var old=new CompoundTag();
            old.putInt("schema_version",2);old.putString("machine_id",definition.id());old.put("covers",cover);
            var packet=PacketEnergyNbt.write(new PacketEnergySnapshot(1,StarterEnergyTypes.KINETIC_ROTATION,73,1));old.put("energy",packet);
            var raw=new CompoundTag();raw.putString("id","gt6modern:machine_energy_converter");raw.put("gt6modern_machine",old);
            var fresh=load(definition.legacyId(),raw);assertFalse(fresh.hasUnreadableState());
            assertNull(fresh.state().input());assertEquals(0,fresh.state().energy());assertEquals(cover,fresh.attachments().savePersistent());
            var saved=fresh.saveWithFullMetadata(REGISTRIES);assertEquals(packet,saved.getCompound("gt6modern_liquid_motor").get("legacy_packet"));
            assertEquals(saved,load(definition.legacyId(),saved).saveWithFullMetadata(REGISTRIES));
        }
    }
    @Test void foreignFutureAndMalformedCoversRemainOpaqueRatherThanErasePaidItems() {
        var fixture=owner(9147);fixture.attachments().install(AttachmentSide.NORTH,Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        var good=fixture.saveWithFullMetadata(REGISTRIES);
        for(String fault:new String[]{"schema","identity","energy","cover_list","cover_schema"}) {
            var raw=good.copy();var data=raw.getCompound("gt6modern_liquid_motor");
            switch(fault) {
                case "schema" -> data.putInt("schema",2);
                case "identity" -> data.putString("machine_id","foreign");
                case "energy" -> data.putLong("energy",-1);
                case "cover_list" -> raw.getCompound("gt6modern_energy_covers").getCompound("covers").putString("sides","paid opaque");
                case "cover_schema" -> raw.getCompound("gt6modern_energy_covers").putInt("schema_version",99);
            }
            var fresh=load(9147,raw);assertTrue(fresh.hasUnreadableState(),fault);
            assertEquals(raw,fresh.saveWithFullMetadata(REGISTRIES));
            fresh.loadWithComponents(new CompoundTag(),REGISTRIES);assertTrue(fresh.hasUnreadableState());
        }
    }
    @Test void malformedOldPaidCoverCannotBeSilentlyDiscardedDuringGenericMigration() {
        var fixture=owner(9147);var old=new CompoundTag();old.putInt("schema_version",2);
        old.putString("machine_id","gt6modern:machine/energy_converter/9147");
        old.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,StarterEnergyTypes.KINETIC_ROTATION,73,1)));
        old.putString("covers","paid old opaque cover");
        var raw=new CompoundTag();raw.putString("id","gt6modern:machine_energy_converter");raw.put("gt6modern_machine",old);
        var fresh=load(9147,raw);assertTrue(fresh.hasUnreadableState());
        assertEquals(old,fresh.saveWithFullMetadata(REGISTRIES).getCompound("gt6modern_machine"));
    }

}
