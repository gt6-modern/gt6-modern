// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.HandCrankState;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class HandCrankBlockEntityTest {
    @Test
    void captureReceiverGetsTheExactNativeRuPacket() {
        EnergyPacket offered = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1);
        AtomicReference<EnergyPacket> captured = new AtomicReference<>();
        Gt6EnergyHandler receiver = new Gt6EnergyHandler() {
            @Override public org.gt6modern.core.energy.EnergyTypeId energyType() {
                return StarterEnergyTypes.KINETIC_ROTATION;
            }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                assertFalse(simulate);
                captured.set(packet);
                return new EnergyReception(1, 0, false);
            }
        };
        assertEquals(1, HandCrankBlockEntity.deliver(receiver, offered));
        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, captured.get().energyType());
        assertEquals(-16, captured.get().signedSize());
        assertEquals(1, captured.get().packetCount());
    }

    @Test
    void productionPotionOffsetSeamUsesActualMobEffectAmplifiers() {
        assertEquals(new HandCrankState.PlayerEffort(2, 1, 1), HandCrankBlockEntity.playerEffort(null, null, null));
        assertEquals(new HandCrankState.PlayerEffort(3, 1, 1), HandCrankBlockEntity.playerEffort(
            new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, 0), null, null
        ));
        assertEquals(new HandCrankState.PlayerEffort(2, 2, 1), HandCrankBlockEntity.playerEffort(
            null, new MobEffectInstance(MobEffects.WEAKNESS, 20, 0), null
        ));
        assertEquals(new HandCrankState.PlayerEffort(2, 1, 2), HandCrankBlockEntity.playerEffort(
            null, null, new MobEffectInstance(MobEffects.DIG_SPEED, 20, 0)
        ));
    }

    @Test
    void malformedMachineBoundPayloadIsAtomic() {
        var state = Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse(
            "gt6modern:machine/placeable/32111"
        )).get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.NORTH);
        HandCrankBlockEntity entity = new HandCrankBlockEntity(BlockPos.ZERO, state);
        var valid = entity.saveCrankData();
        valid.put("state", HandCrankNbt.write(true));
        entity.loadCrankData(valid);
        assertTrue(entity.active());
        for (var malformed : java.util.List.of(new net.minecraft.nbt.CompoundTag(), wrongMachine(valid), wrongSchema(valid), wrongType(valid))) {
            entity.activate(new HandCrankState.PlayerEffort(3, 1, 2));
            assertTrue(entity.active());
            assertTrue(entity.playerPulsePending());
            entity.loadCrankData(malformed);
            assertTrue(entity.active(), "invalid payload must not reset existing active latch");
            assertFalse(entity.playerPulsePending(), "invalid load must clear transient pulse authority");
        }
    }

    private static net.minecraft.nbt.CompoundTag wrongMachine(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.putString("machine_id", "gt6modern:machine/placeable/0"); return tag;
    }
    private static net.minecraft.nbt.CompoundTag wrongSchema(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.getCompound("state").putInt("schema_version", 2); return tag;
    }
    private static net.minecraft.nbt.CompoundTag wrongType(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.getCompound("state").putString("active", "true"); return tag;
    }
}
