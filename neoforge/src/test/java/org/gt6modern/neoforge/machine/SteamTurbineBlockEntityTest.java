// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.SteamTurbine;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class SteamTurbineBlockEntityTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String DATA="gt6modern_steam_turbine", COVERS="gt6modern_energy_covers";
    private static SteamTurbineBlockEntity owner(int id) {
        var block=(SteamTurbineBlock)Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return new SteamTurbineBlockEntity(BlockPos.ZERO,block.defaultBlockState());
    }
    private static SteamTurbineBlockEntity load(int id,CompoundTag tag) {
        var result=BlockEntity.loadStatic(BlockPos.ZERO,owner(id).getBlockState(),tag,REGISTRIES);
        return assertInstanceOf(SteamTurbineBlockEntity.class,result);
    }
    @Test void everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam() {
        for(int id:new int[]{1512,1515,1518,1522,1525,1527,1528,1529,1530,1531,1535,1538,1540,1545,1548}) {
            var fixture=owner(id);
            // This adapter fixture tests configured cover persistence. Native tests pay the physical item.
            fixture.attachments().install(AttachmentSide.NORTH,Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            var cover=fixture.attachments().savePersistent();
            var packet=PacketEnergyNbt.write(new PacketEnergySnapshot(1,StarterEnergyTypes.KINETIC_ROTATION,73,1));
            var old=new CompoundTag(); old.putInt("schema_version",2); old.putString("machine_id","gt6modern:machine/energy_converter/"+id);
            old.put("energy",packet.copy()); old.put("covers",cover.copy());
            var raw=new CompoundTag();raw.putString("id","gt6modern:machine_energy_converter");raw.put("gt6modern_machine",old);
            var loaded=load(id,raw);
            assertSame(Gt6BlockEntities.STEAM_TURBINE.get(),loaded.getType()); assertFalse(loaded.hasUnreadableState());
            assertEquals(0,loaded.state().steam());assertEquals(0,loaded.state().storage());assertEquals(0,loaded.state().pending());
            assertEquals(cover,loaded.attachments().savePersistent());
            var saved=loaded.saveWithFullMetadata(REGISTRIES);
            assertEquals("gt6modern:steam_turbine",saved.getString("id"));
            assertEquals("gt6modern:machine/energy_converter/"+id,saved.getCompound(COVERS).getString("machine_id"));
            assertEquals(packet,saved.getCompound(DATA).get("legacy_packet"));
            var fresh=load(id,saved);assertEquals(saved,fresh.saveWithFullMetadata(REGISTRIES));
            assertEquals(cover,fresh.attachments().savePersistent());
            assertTrue(fresh.attachments().remove(AttachmentSide.NORTH).isPresent());
            assertTrue(fresh.attachments().remove(AttachmentSide.NORTH).isEmpty(),"no replay of removed cover");
        }
    }
    @Test void sourceProducedRemainder199AndPending99AreIndependentAcrossFreshLoad() {
        var source=new SteamTurbine(48,16);source.fill(199,false);source.tick();
        var raw=owner(1512).saveWithFullMetadata(REGISTRIES); var data=raw.getCompound(DATA);
        data.putInt("remainder",source.snapshot().remainder());data.putLong("storage",source.snapshot().storage());
        data.putLong("pending",source.snapshot().pending());data.putLong("consumed_steam",199);
        var fresh=load(1512,raw);assertEquals(source.snapshot(),fresh.state());
        assertEquals(199,fresh.state().remainder());assertEquals(99,fresh.state().pending());
        var resumed=new SteamTurbine(48,16);resumed.restore(fresh.state());resumed.fill(201,false);
        assertEquals(0,resumed.tick().consumedSteam());assertEquals(2,resumed.tick().distilledWater());assertEquals(0,resumed.snapshot().remainder());
    }
    @Test void futureWrongTypedForeignAndMalformedPayloadsStayOpaqueAndCannotBecomeFreshByEmptyLoad() {
        var good=owner(1512).saveWithFullMetadata(REGISTRIES);
        for(String field:List.of("schema_version","machine_id","steam","storage","pending","remainder","mode","stopped","reversed","type","missing")) {
            var raw=good.copy();var data=raw.getCompound(DATA);
            switch(field) {
                case "schema_version"->data.putInt(field,99);case "machine_id"->data.putString(field,"foreign");
                case "steam"->data.putInt(field,385);case "storage"->data.putLong(field,-1);case "pending"->data.putLong(field,193);
                case "remainder"->data.putInt(field,200);case "mode"->data.putInt(field,16);
                case "stopped","reversed"->data.putByte(field,(byte)2);case "type"->raw.putString(DATA,"future opaque");
                default->raw.remove(DATA);
            }
            var loaded=load(1512,raw);assertTrue(loaded.hasUnreadableState(),field);
            var kept=loaded.saveWithFullMetadata(REGISTRIES);
            if(raw.contains(DATA))assertEquals(raw.get(DATA),kept.get(DATA));else assertFalse(kept.contains(DATA));
            loaded.loadWithComponents(new CompoundTag(),REGISTRIES);assertTrue(loaded.hasUnreadableState());
            var fresh=load(1512,kept);assertTrue(fresh.hasUnreadableState());
            assertEquals(kept,fresh.saveWithFullMetadata(REGISTRIES));
            fresh.loadWithComponents(good,REGISTRIES);assertFalse(fresh.hasUnreadableState());
        }
    }
    @Test void unreadableDedicatedCoverEnvelopesPreserveRawPaidDataWithoutCommittingRuntime() {
        var fixture=owner(1512);
        fixture.attachments().install(AttachmentSide.NORTH,Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        var good=fixture.saveWithFullMetadata(REGISTRIES);
        for(String corruption:List.of("envelope_type","envelope_schema","envelope_identity","covers_type",
                "component_schema","unknown_cover","bad_configuration","side_list_type","host_state_type")) {
            var raw=good.copy();var envelope=raw.getCompound(COVERS);var covers=envelope.getCompound("covers");
            switch(corruption) {
                case "envelope_type"->raw.putString(COVERS,"future paid cover data");
                case "envelope_schema"->envelope.putInt("schema_version",99);
                case "envelope_identity"->envelope.putString("machine_id","gt6modern:foreign");
                case "covers_type"->envelope.putString("covers","future paid cover data");
                default->corruptCoverComponent(covers,corruption);
            }
            // Even loading over a live prior snapshot cannot commit a partial replacement.
            var existing=load(1512,good);var before=existing.state();
            existing.loadWithComponents(raw,REGISTRIES);
            assertTrue(existing.hasUnreadableState(),corruption);assertEquals(before,existing.state());
            assertEquals(fixture.attachments().savePersistent(),existing.attachments().savePersistent());
            assertOpaqueCoverOwner(raw,corruption);
        }
    }
    @Test void unreadableLegacyCoverCompoundsAndListsRemainOpaqueAcrossMigrationAndFreshLoad() {
        var fixture=owner(1512);
        fixture.attachments().install(AttachmentSide.NORTH,Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        var cover=fixture.attachments().savePersistent();
        var old=new CompoundTag();old.putInt("schema_version",2);
        old.putString("machine_id","gt6modern:machine/energy_converter/1512");
        old.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,StarterEnergyTypes.KINETIC_ROTATION,73,1)));
        old.put("covers",cover);
        var good=new CompoundTag();good.putString("id","gt6modern:machine_energy_converter");good.put("gt6modern_machine",old);
        for(String corruption:List.of("covers_type","component_schema","unknown_cover","bad_configuration",
                "side_list_type","host_state_type","legacy_unknown","legacy_duplicate","legacy_list_type","conflicting_envelopes")) {
            var raw=good.copy();var machine=raw.getCompound("gt6modern_machine");
            switch(corruption) {
                case "covers_type"->machine.putInt("covers",73);
                case "legacy_unknown","legacy_duplicate","legacy_list_type"->{
                    var list=new ListTag();var entry=new CompoundTag();entry.putString("side","north");
                    entry.putString("id",corruption.equals("legacy_unknown")?"gt6modern:future_paid_cover":Gt6Attachments.REDSTONE_EMITTER.id().toString());
                    if(corruption.equals("legacy_list_type"))list.add(StringTag.valueOf("paid opaque data"));
                    else {list.add(entry);if(corruption.equals("legacy_duplicate"))list.add(entry.copy());}
                    machine.put("covers",list);
                }
                case "conflicting_envelopes"->raw.put(COVERS,owner(1512).saveWithFullMetadata(REGISTRIES).getCompound(COVERS));
                default->corruptCoverComponent(machine.getCompound("covers"),corruption);
            }
            assertOpaqueCoverOwner(raw,corruption);
        }
        // Source-compatible old side/id lists remain supported after strict validation.
        var legacyList=new ListTag();var entry=new CompoundTag();entry.putString("side","north");
        entry.putString("id",Gt6Attachments.REDSTONE_EMITTER.id().toString());legacyList.add(entry);
        good.getCompound("gt6modern_machine").put("covers",legacyList);
        var migrated=load(1512,good);assertFalse(migrated.hasUnreadableState());
        assertEquals(cover,migrated.attachments().savePersistent());
    }
    private static void corruptCoverComponent(CompoundTag covers,String corruption) {
        switch(corruption) {
            case "component_schema"->covers.putInt("schema_version",99);
            case "unknown_cover"->covers.getList("sides",Tag.TAG_COMPOUND).getCompound(0).putString("id","gt6modern:future_paid_cover");
            case "bad_configuration"->covers.getList("sides",Tag.TAG_COMPOUND).getCompound(0).getCompound("configuration").putString("strong","unknown");
            case "side_list_type"->{var list=new ListTag();list.add(StringTag.valueOf("paid opaque data"));covers.put("sides",list);}
            case "host_state_type"->covers.putString("host_state","future paid state");
            default->throw new AssertionError(corruption);
        }
    }
    private static void assertOpaqueCoverOwner(CompoundTag raw,String reason) {
        var loaded=load(1512,raw);assertTrue(loaded.hasUnreadableState(),reason);
        assertFalse(loaded.canInstallAttachment(AttachmentSide.NORTH));
        var before=loaded.state();loaded.setMachineOn(false);loaded.setAttachmentMode(4);assertEquals(before,loaded.state());
        var saved=loaded.saveWithFullMetadata(REGISTRIES);
        for(String key:List.of(DATA,COVERS,"gt6modern_machine"))if(raw.contains(key))assertEquals(raw.get(key),saved.get(key),reason+" / "+key);
        var fresh=load(1512,saved);assertTrue(fresh.hasUnreadableState(),reason);
        assertEquals(saved,fresh.saveWithFullMetadata(REGISTRIES),reason);
        fresh.loadWithComponents(new CompoundTag(),REGISTRIES);assertTrue(fresh.hasUnreadableState());
    }
    @Test void detachedOwnersNeverOfferConnectionsOrMutableCapabilitiesAndSidesKeepSourceOrder() {
        var owner=owner(1512);
        for(Direction side:Direction.values()) {
            assertFalse(owner.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
            assertFalse(owner.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
            assertNull(owner.fluidHandler(side));assertNull(owner.nativeEnergyHandler(side));
        }
        assertFalse(owner.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,null));assertNull(owner.fluidHandler(null));
        assertArrayEquals(new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST},SteamTurbineBlockEntity.waterSides(Direction.UP));
        assertArrayEquals(new Direction[]{Direction.DOWN,Direction.UP,Direction.WEST,Direction.EAST},SteamTurbineBlockEntity.waterSides(Direction.NORTH));
        assertArrayEquals(new Direction[]{Direction.DOWN,Direction.UP,Direction.NORTH,Direction.SOUTH},SteamTurbineBlockEntity.waterSides(Direction.WEST));
    }
}
