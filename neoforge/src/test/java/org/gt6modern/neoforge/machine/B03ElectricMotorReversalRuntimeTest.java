// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03ElectricMotorReversalRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final String REVERSED="motor_reversed";

    @Test void signedSourceFactorCombinesWithActualInputSignAtAllFiveRates(){
        long[] outputs={16,64,256,1024,4096};
        for(long out:outputs){
            assertEquals(out,EnergyConverterBlockEntity.motorSignedOutput(out,false,false));
            assertEquals(-out,EnergyConverterBlockEntity.motorSignedOutput(out,true,false));
            assertEquals(-out,EnergyConverterBlockEntity.motorSignedOutput(out,false,true));
            assertEquals(out,EnergyConverterBlockEntity.motorSignedOutput(out,true,true));
        }
        for(int id=10021;id<=10025;id++)for(var face:Direction.values()){
            var motor=host(id,face);
            assertTrue(save(motor).contains(REVERSED,Tag.TAG_BYTE));assertFalse(save(motor).getBoolean(REVERSED));
            for(var side:Direction.values()){
                assertEquals(side==face,motor.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
                assertNotNull(motor.nativeEnergyHandler(side));
            }
        }
        for(int id:new int[]{10001,10011,10031,10041,10111,10161}){
            var adjacent=host(id,Direction.UP);
            assertFalse(save(adjacent).contains(REVERSED),"non-Motor gained reversal field "+id);
            var saved=adjacent.saveWithFullMetadata(registries());saved.getCompound(ROOT).putBoolean(REVERSED,true);
            assertFalse(save(load(id,Direction.UP,saved)).contains(REVERSED),"non-Motor restored reversal field "+id);
        }
        var dynamo=host(10111,Direction.UP);
        assertNull(dynamo.nativeEnergyHandler(Direction.WEST));assertNotNull(dynamo.nativeEnergyHandler(Direction.DOWN));
    }

    @Test void typedReversalPreservesAllExistingPaidAndCoverStateAndOldSnapshotsDefaultFalse(){
        var original=host(10021,Direction.UP);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.WEST,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        original.attachments().install(AttachmentSide.WEST,shutter);
        var tag=original.saveWithFullMetadata(registries());var raw=tag.getCompound(ROOT);
        raw.putLong("storage",32);raw.putInt("mode",8);raw.putBoolean("stopped",true);raw.putInt("overload_strikes",3);
        raw.putLong("total_emitted",48);
        for(boolean reversed:new boolean[]{true,false}){
            raw.putBoolean(REVERSED,reversed);var restored=load(10021,Direction.UP,tag);
            assertEquals(raw,save(restored));assertEquals(reversed,save(restored).getBoolean(REVERSED));
            assertEquals(32,restored.storageEnergy());assertEquals(48,restored.totalEmittedUnits());
            assertEquals(shutter,restored.attachments().attachment(AttachmentSide.WEST).orElseThrow());
            assertFalse(save(restored).contains("signed_negative_input"));
        }
        var old=tag.copy();old.getCompound(ROOT).remove(REVERSED);
        var restored=load(10021,Direction.UP,old);assertFalse(save(restored).getBoolean(REVERSED));
        assertEquals(32,restored.storageEnergy());assertEquals(48,restored.totalEmittedUnits());
        assertEquals(shutter,restored.attachments().attachment(AttachmentSide.WEST).orElseThrow());
        var v0=tag.copy();var v0Raw=v0.getCompound(ROOT);
        v0Raw.remove("schema_version");v0Raw.remove("machine_id");v0Raw.putBoolean(REVERSED,true);
        var migrated=load(10021,Direction.UP,v0);assertFalse(save(migrated).getBoolean(REVERSED));
        assertEquals(32,migrated.storageEnergy());assertEquals(48,migrated.totalEmittedUnits());
        var legacy=new CompoundTag();legacy.putString("id","gt6modern:machine_energy_converter");
        legacy.putInt("x",0);legacy.putInt("y",0);legacy.putInt("z",0);
        var legacyPayload=new CompoundTag();legacyPayload.putInt("schema_version",1);
        legacyPayload.putString("machine_id","gt6modern:machine/energy_converter/10021");
        legacyPayload.put("energy",PacketEnergyNbt.write(new PacketEnergySnapshot(1,StarterEnergyTypes.ELECTRICITY,32,-1)));
        legacyPayload.putBoolean(REVERSED,true);legacy.put("gt6modern_machine",legacyPayload);
        var legacyRestored=load(10021,Direction.UP,legacy);
        assertEquals(32,legacyRestored.storageEnergy());assertFalse(save(legacyRestored).getBoolean(REVERSED));
        assertFalse(save(legacyRestored).contains("signed_negative_input"));
    }

    @Test void invalidTypedDirectionAndForeignStateCannotReplaceAlreadyPaidDirectionOrCovers(){
        var original=host(10021,Direction.UP);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.WEST,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        original.attachments().install(AttachmentSide.WEST,shutter);
        var valid=original.saveWithFullMetadata(registries());var raw=valid.getCompound(ROOT);
        raw.putBoolean(REVERSED,true);raw.putLong("storage",32);raw.putLong("total_emitted",48);
        var restored=load(10021,Direction.UP,valid);var expected=restored.saveWithoutMetadata(registries());
        var foreign=valid.copy();foreign.getCompound(ROOT).putString("machine_id","gt6modern:machine/energy_converter/10022");
        foreign.getCompound(ROOT).putBoolean(REVERSED,false);
        var wrongType=valid.copy();wrongType.getCompound(ROOT).putInt(REVERSED,1);
        var wrongValue=valid.copy();wrongValue.getCompound(ROOT).putByte(REVERSED,(byte)2);
        var negative=valid.copy();negative.getCompound(ROOT).putByte(REVERSED,(byte)-1);
        for(var invalid:new CompoundTag[]{foreign,wrongType,wrongValue,negative}){
            restored.loadAdditional(invalid,registries());assertEquals(expected,restored.saveWithoutMetadata(registries()));
            assertEquals(shutter,restored.attachments().attachment(AttachmentSide.WEST).orElseThrow());
        }
    }

    @Test void wrongAndDetachedHeldToolsCannotMutatePaidStateOrCharge(){
        var original=host(10021,Direction.UP);var tag=original.saveWithFullMetadata(registries());
        tag.getCompound(ROOT).putBoolean(REVERSED,true);tag.getCompound(ROOT).putLong("storage",32);
        var motor=load(10021,Direction.UP,tag);var before=motor.saveWithoutMetadata(registries());
        for(String kind:new String[]{"saw","monkey_wrench","magnifying_glass"}){
            var held=tool(kind);var toolBefore=held.copy();
            var outcome=motor.useMotorTool(held,null,InteractionHand.MAIN_HAND,null);
            assertEquals(kind.equals("saw")?ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION:ItemInteractionResult.FAIL,outcome);
            assertTrue(ItemStack.matches(toolBefore,held));assertEquals(before,motor.saveWithoutMetadata(registries()));
        }
        var dynamo=host(10111,Direction.UP);var monkey=tool("monkey_wrench");var copy=monkey.copy();
        assertEquals(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,dynamo.useMotorTool(monkey,null,InteractionHand.MAIN_HAND,null));
        assertTrue(ItemStack.matches(copy,monkey));
    }

    private static ItemStack tool(String kind){
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+kind));var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,0,0,0,0,"default"));
        return stack;
    }
    private static BlockState state(int id,Direction face){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,face);
    }
    private static EnergyConverterBlockEntity host(int id,Direction face){var state=state(id,face);
        return (EnergyConverterBlockEntity)((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state);}
    private static EnergyConverterBlockEntity load(int id,Direction face,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,face),tag,registries()));}
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag save(EnergyConverterBlockEntity host){return host.saveWithoutMetadata(registries()).getCompound(ROOT);}
}
