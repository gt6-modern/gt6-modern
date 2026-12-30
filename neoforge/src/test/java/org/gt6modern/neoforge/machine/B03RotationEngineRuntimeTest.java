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
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.EnergyConverterLogic;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B03RotationEngineRuntimeTest {
    private static final String ROOT="gt6modern_energy_converter";
    private static final int[] IDS={24807,24817,24777,24787,24797,24827,24837,24847,24857,24867,24877,24887,24897};
    private static final long[] INPUTS={8,32,32,32,32,128,512,2048,8192,32768,131072,524288,2097152};

    @Test void allExactIdentitiesSixOrientationsLateralRuAndAxialKuRespectCovers() {
        for(int i=0;i<IDS.length;i++)for(var facing:Direction.values()) {
            var h=host(IDS[i],facing);
            assertSame(Gt6BlockEntities.ENERGY_CONVERTER.get(),h.getType());
            assertEquals(INPUTS[i],h.inputRecommended());
            assertEquals(2*INPUTS[i],h.storageCapacity());
            for(var side:Direction.values()) {
                boolean axial=side.getAxis()==facing.getAxis();
                assertEquals(axial,h.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,side));
                assertFalse(h.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side));
                if(axial)assertNull(h.nativeEnergyHandler(side));
                else assertEquals(StarterEnergyTypes.KINETIC_ROTATION,h.nativeEnergyHandler(side).energyType());
            }
            assertNull(h.nativeEnergyHandler(null));
            assertFalse(h.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,null));
            var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
                AttachmentInteraction.use(0,0,false)).attachment();
            h.attachments().install(h.attachmentSide(facing),shutter);
            assertFalse(h.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,facing));
            assertTrue(h.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,facing.getOpposite()));
            var lateral=ArraysSupport.firstLateral(facing);
            h.attachments().install(h.attachmentSide(lateral),shutter);
            assertNull(h.nativeEnergyHandler(lateral));
        }
        // Rotation Gearbox and an ordinary converter are not this new family branch.
        var gearbox=host(24808,Direction.EAST);
        assertTrue(gearbox.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,Direction.EAST));
        assertFalse(gearbox.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,Direction.WEST));
        assertNotNull(gearbox.nativeEnergyHandler(Direction.WEST));
        var engine=host(10011,Direction.EAST);
        assertTrue(engine.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,Direction.EAST));
        assertFalse(engine.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,Direction.WEST));
    }

    @Test void exactSourceNaturalPhaseAndSingleConservedWastePass() {
        for(long h:INPUTS) {
            long q=h/2;
            for(long timer=0;timer<=96;timer++) {
                long front=EnergyConverterBlockEntity.rotationFrontSignedOutput(q,timer);
                assertEquals(timer%32<16?-q:q,front);
                assertEquals(h,Math.abs(front)+Math.abs(-front));
            }
            var logic=new EnergyConverterLogic(h,q,q/2,q*2,1,false,true);
            var actual=logic.convert(h,0,17);
            assertTrue(actual.canEmit());assertEquals(q,actual.outputUnits());assertEquals(0,actual.storageEnergy());
            var capped=logic.convert(2*h,8,18);
            assertEquals(q,capped.outputUnits());assertEquals(h,capped.storageEnergy());
            var next=logic.convert(capped.storageEnergy(),8,19);
            assertEquals(q,next.outputUnits());assertEquals(0,next.storageEnergy());
        }
    }

    @Test void typedExistingCurrentStateDoesNotPersistLocalRotationPhase() {
        var original=host(24817,Direction.EAST);
        var tag=original.saveWithFullMetadata(registries());var root=tag.getCompound(ROOT);
        // Parser-only unit fixture; actual native boundary separately saves a real paid buffer.
        root.putLong("storage",32);root.putInt("mode",8);root.putBoolean("stopped",true);
        root.putInt("overload_strikes",3);root.putLong("total_emitted",16);
        var restored=load(24817,Direction.EAST,tag);var saved=restored.saveWithFullMetadata(registries()).getCompound(ROOT);
        assertEquals(32,restored.storageEnergy());assertEquals(16,restored.totalEmittedUnits());
        assertEquals(8,saved.getInt("mode"));assertTrue(saved.getBoolean("stopped"));assertEquals(3,saved.getInt("overload_strikes"));
        assertEquals(root.getAllKeys(),saved.getAllKeys());assertFalse(saved.contains("rotation_timer"));
        assertEquals(0,load(24777,Direction.EAST,tag).storageEnergy());
        var malformed=tag.copy();malformed.getCompound(ROOT).putString("storage","wrong type");
        assertEquals(0,load(24817,Direction.EAST,malformed).storageEnergy());
    }

    private static final class ArraysSupport {
        static Direction firstLateral(Direction front) {
            for(var side:Direction.values())if(side.getAxis()!=front.getAxis())return side;
            throw new AssertionError();
        }
    }
    private static BlockState state(int id,Direction facing) {
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get();
        assertInstanceOf(EnergyConverterBlock.class,block);return block.defaultBlockState().setValue(BlockStateProperties.FACING,facing);
    }
    private static EnergyConverterBlockEntity host(int id,Direction facing) {
        var s=state(id,facing);return (EnergyConverterBlockEntity)((EnergyConverterBlock)s.getBlock()).newBlockEntity(BlockPos.ZERO,s);
    }
    private static EnergyConverterBlockEntity load(int id,Direction facing,CompoundTag tag) {
        return assertInstanceOf(EnergyConverterBlockEntity.class,BlockEntity.loadStatic(BlockPos.ZERO,state(id,facing),tag,registries()));
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}
