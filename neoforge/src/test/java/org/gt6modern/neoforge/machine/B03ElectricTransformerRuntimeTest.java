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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03ElectricTransformerRuntimeTest {
    private static final String ROOT = "gt6modern_energy_converter";
    private static final String REVERSED = "transformer_reversed";
    private static final long[] V={8,32,128,512,2048,8192,32768,131072,524288,2097152};

    @Test void sourceNineTiersMappedInBothDirectionsAndEveryOrientation() {
        for (int tier=0;tier<9;tier++) for (var front : Direction.values()) {
            int id=10040+tier;
            var normal=host(id,front);
            assertTrue(normal.isElectricTransformer());
            assertEquals(V[tier+1],normal.inputRecommended());
            assertEquals(2*V[tier+1],normal.storageCapacity());
            assertEquals(V[tier+1]/2,normal.transformerMinimumInput());
            assertFalse(data(normal).getBoolean(REVERSED));
            var snapshot=normal.saveWithFullMetadata(registries());
            snapshot.getCompound(ROOT).putBoolean(REVERSED,true);
            var reverse=load(id,front,snapshot);
            assertEquals(V[tier+1],reverse.inputRecommended());
            assertEquals(2*V[tier+1],reverse.storageCapacity());
            assertEquals(V[tier]/2<=8?1:V[tier]/2,reverse.transformerMinimumInput());
            for (var side:Direction.values()) {
                assertEquals(side==front,normal.transformerAcceptsFrom(side));
                assertEquals(side!=front,normal.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                assertEquals(side!=front,reverse.transformerAcceptsFrom(side));
                assertEquals(side==front,reverse.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side));
                assertFalse(reverse.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
            }
            assertFalse(normal.transformerAcceptsFrom(null));assertFalse(reverse.transformerAcceptsFrom(null));
            assertFalse(normal.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,null));
            assertFalse(reverse.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,null));
        }
    }

    @Test void typedDirectionStrictIdentityBoundAndOldSnapshotsDefaultNormal() {
        for(int id=10040;id<=10048;id++){
            var original=host(id,Direction.UP);
            var tag=original.saveWithFullMetadata(registries());
            var raw=tag.getCompound(ROOT);
            raw.putLong("storage",5);raw.putLong("total_emitted",9);raw.putInt("mode",3);
            raw.putInt("overload_strikes",2);raw.putBoolean("stopped",true);raw.putBoolean(REVERSED,true);
            var restored=load(id,Direction.UP,tag);
            assertEquals(raw,data(restored));assertTrue(data(restored).contains(REVERSED,Tag.TAG_BYTE));
            var expected=restored.saveWithoutMetadata(registries());
            var wrongType=tag.copy();wrongType.getCompound(ROOT).putInt(REVERSED,1);
            var wrongValue=tag.copy();wrongValue.getCompound(ROOT).putByte(REVERSED,(byte)2);
            var negative=tag.copy();negative.getCompound(ROOT).putByte(REVERSED,(byte)-1);
            var foreign=tag.copy();foreign.getCompound(ROOT).putString("machine_id","gt6modern:machine/energy_converter/10064");
            for(var invalid:new CompoundTag[]{wrongType,wrongValue,negative,foreign}) {
                restored.loadAdditional(invalid,registries());
                assertEquals(expected,restored.saveWithoutMetadata(registries()));
            }
            var missing=tag.copy();missing.getCompound(ROOT).remove(REVERSED);
            var v0=tag.copy();v0.getCompound(ROOT).remove("schema_version");v0.getCompound(ROOT).remove("machine_id");
            for(var old:new CompoundTag[]{missing,v0}) {
                var migrated=load(id,Direction.UP,old);
                assertFalse(data(migrated).getBoolean(REVERSED));
                assertEquals(5,migrated.storageEnergy());assertEquals(9,migrated.totalEmittedUnits());
                assertEquals(3,data(migrated).getInt("mode"));assertTrue(data(migrated).getBoolean("stopped"));
                assertFalse(data(migrated).contains("signed_negative_input"));
            }
        }
    }

    @Test void adjacentOtherConverterFamiliesKeepGenericDirectionAndNoTransformerField(){
        for(int id:new int[]{10001,10021,10031,10064,10065,10066,10067,10068,10111,10161}){
            var other=host(id,Direction.UP);
            assertFalse(other.isElectricTransformer());assertFalse(other.transformerAcceptsFrom(Direction.UP));
            assertFalse(data(other).contains(REVERSED));
            var tag=other.saveWithFullMetadata(registries());tag.getCompound(ROOT).putBoolean(REVERSED,true);
            assertFalse(data(load(id,Direction.UP,tag)).contains(REVERSED));
        }
        var distance=host(10064,Direction.UP);
        assertFalse(distance.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,Direction.UP));
        assertTrue(distance.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,Direction.DOWN));
    }

    private static BlockState state(int id, Direction face){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        return block.defaultBlockState().setValue(BlockStateProperties.FACING,face);
    }
    private static EnergyConverterBlockEntity host(int id,Direction face){
        var state=state(id,face);
        return (EnergyConverterBlockEntity)((EnergyConverterBlock)state.getBlock()).newBlockEntity(BlockPos.ZERO,state);
    }
    private static EnergyConverterBlockEntity load(int id,Direction face,CompoundTag tag){
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,face),tag,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CompoundTag data(EnergyConverterBlockEntity host){return host.saveWithoutMetadata(registries()).getCompound(ROOT);}
}
