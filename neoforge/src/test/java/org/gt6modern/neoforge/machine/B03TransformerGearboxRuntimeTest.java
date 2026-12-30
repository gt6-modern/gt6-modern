// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.EnergyConverterLogic;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03TransformerGearboxRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter", DIRECTION="gearbox_reversed";
    private static final int[] IDS={24808,24818,24778,24788,24798,24828,24838,24848,24858,24868,24878,24888,24898};
    private static final long[] INPUTS={8,32,32,32,32,128,512,2048,8192,32768,131072,524288,2097152};

    @Test void exactIdentityDirectionAndTypedRetentionInEveryOrientation(){
        for(int i=0;i<IDS.length;i++)for(Direction front:Direction.values()){
            var original=host(IDS[i],front);
            assertEquals(INPUTS[i],original.inputRecommended());
            assertEquals(2*INPUTS[i],original.storageCapacity());
            assertFaces(original,front,false);
            // Parser-only unit fixture; the dedicated boundary test saves real paid storage.
            var tag=original.saveWithFullMetadata(registries());
            var root=tag.getCompound(ROOT);
            assertTrue(root.contains(DIRECTION));
            root.putBoolean(DIRECTION,true);root.putLong("storage",INPUTS[i]);root.putLong("total_emitted",1);
            var reversed=load(IDS[i],front,tag);
            assertFaces(reversed,front,true);
            assertEquals(INPUTS[i],reversed.storageEnergy());
            assertEquals(1,reversed.totalEmittedUnits());
            assertEquals(root,reversed.saveWithFullMetadata(registries()).getCompound(ROOT));
            var old=tag.copy();old.getCompound(ROOT).remove(DIRECTION);
            var normal=load(IDS[i],front,old);assertFaces(normal,front,false);
            assertEquals(INPUTS[i],normal.storageEnergy());
            var v0=tag.copy();v0.getCompound(ROOT).remove("schema_version");v0.getCompound(ROOT).remove("machine_id");
            assertFaces(load(IDS[i],front,v0),front,false);
            var malformed=tag.copy();malformed.getCompound(ROOT).putString(DIRECTION,"wrong");
            assertEquals(0,load(IDS[i],front,malformed).storageEnergy());
            var invalid=tag.copy();invalid.getCompound(ROOT).putByte(DIRECTION,(byte)2);
            assertEquals(0,load(IDS[i],front,invalid).storageEnergy());
        }
        var other=host(10040,Direction.NORTH);
        assertFalse(other.saveWithFullMetadata(registries()).getCompound(ROOT).contains(DIRECTION));
    }
    @Test void sourceConversionQuantumMinimumAndWaste(){
        for(long h:INPUTS){
            long q=h/4;
            var normal=new EnergyConverterLogic(h,q,q/2,q*2,4,false,true);
            var reverse=new EnergyConverterLogic(h,h,h*3/4,h*2,1,false,true);
            var n=normal.convert(h,0,20);var r=reverse.convert(4*q,0,20);
            assertTrue(n.canEmit());assertTrue(r.canEmit());
            assertEquals(q,n.outputUnits());assertEquals(h,r.outputUnits());
            assertEquals(h,n.outputUnits()*normal.multiplier());
            assertEquals(h,r.outputUnits()*reverse.multiplier());
            assertEquals(0,n.storageEnergy());assertEquals(0,r.storageEnergy());
            var tooLittle=reverse.convert(q,0,21);
            assertFalse(tooLittle.canEmit());assertEquals(0,tooLittle.storageEnergy());
        }
    }
    private static void assertFaces(EnergyConverterBlockEntity h,Direction front,boolean reverse){
        Direction input=reverse?front.getOpposite():front, output=input.getOpposite();
        for(var side:Direction.values()){
            assertEquals(side==output,h.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
            if(side==input)assertEquals(StarterEnergyTypes.KINETIC_ROTATION,h.nativeEnergyHandler(side).energyType());
            else assertNull(h.nativeEnergyHandler(side));
        }
        assertNull(h.nativeEnergyHandler(null));
    }
    private static BlockState state(int id,Direction facing){
        var b=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return b.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing){
        var s=state(id,facing);return (EnergyConverterBlockEntity)((EnergyConverterBlock)s.getBlock()).newBlockEntity(BlockPos.ZERO,s);
    }
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),tag,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}
