// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.machine.HandCrankState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server controller for the player-operated RU pulse; it never exposes a receiver capability. */
public final class HandCrankBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_hand_crank";
    private static final String MACHINE_ID = "machine_id";
    private final org.gt6modern.core.registry.NamespacedId machineId;
    private HandCrankState state = new HandCrankState();
    private HandCrankState.PlayerEffort effort = HandCrankState.PlayerEffort.DEFAULT;
    private boolean playerPulsePending;

    public HandCrankBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.HAND_CRANK.get(), pos, blockState);
        machineId = ((HandCrankBlock) blockState.getBlock()).machineId();
    }

    public boolean active() { return state.active(); }
    public long nominalRuOffer() { return HandCrankState.nominalRuOffer(state.active()); }

    void activate(Player player) {
        activate(playerEffort(player));
    }

    void activate(HandCrankState.PlayerEffort playerEffort) {
        effort = playerEffort;
        state.activate();
        playerPulsePending = true;
        stateChanged();
    }

    boolean playerPulsePending() { return playerPulsePending; }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, HandCrankBlockEntity blockEntity) {
        blockEntity.tickServer(level);
    }

    void tickServer(Level level) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        if (!playerPulsePending) {
            if (state.active()) {
                state.clearActive();
                stateChanged();
            }
            return;
        }
        playerPulsePending = false;
        var packet = state.tickPlayer(effort);
        if (packet.isEmpty()) return;
        Direction facing = getBlockState().getValue(HandCrankBlock.FACING);
        EnergyPacket emitted = packet.orElseThrow();
        BlockPos targetPos = getBlockPos().relative(facing);
        // A pending click never loads an adjacent chunk, and a stale owner cannot emit.
        var ownChunk = server.getChunkSource().getChunkNow(getBlockPos().getX() >> 4, getBlockPos().getZ() >> 4);
        var targetChunk = server.getChunkSource().getChunkNow(targetPos.getX() >> 4, targetPos.getZ() >> 4);
        if (isRemoved() || ownChunk == null || ownChunk.getBlockEntities().get(getBlockPos()) != this
                || targetChunk == null) { stateChanged(); return; }
        var targetEntity = targetChunk.getBlockEntities().get(targetPos);
        var targetState = targetChunk.getBlockState(targetPos);
        if (targetEntity != null && targetEntity.isRemoved() || targetState.hasBlockEntity() && targetEntity == null) {
            stateChanged(); return;
        }
        var target = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, targetPos, targetState, targetEntity, facing.getOpposite()
        );
        if (target != null) deliver(target, emitted);
        stateChanged();
    }

    static long deliver(Gt6EnergyHandler target, EnergyPacket packet) {
        return target.receive(packet, false).acceptedPackets();
    }

    private void stateChanged() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    static HandCrankState.PlayerEffort playerEffort(Player player) {
        return playerEffort(
            player.getEffect(MobEffects.DAMAGE_BOOST), player.getEffect(MobEffects.WEAKNESS),
            player.getEffect(MobEffects.DIG_SPEED)
        );
    }

    /** Exact legacy UT potion-offset translation; split only to test the production boundary. */
    static HandCrankState.PlayerEffort playerEffort(
        MobEffectInstance strength, MobEffectInstance weakness, MobEffectInstance haste
    ) {
        return new HandCrankState.PlayerEffort(
            strengthFactor(strength), potOneFactor(weakness), potOneFactor(haste)
        );
    }

    private static long strengthFactor(MobEffectInstance effect) {
        return effect == null ? 2L : (long) effect.getAmplifier() + 3L;
    }

    private static long potOneFactor(MobEffectInstance effect) {
        return effect == null ? 1L : (long) effect.getAmplifier() + 2L;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(DATA, saveCrankData());
    }

    CompoundTag saveCrankData() {
        CompoundTag data = new CompoundTag();
        data.putString(MACHINE_ID, machineId.toString());
        data.put("state", HandCrankNbt.write(state.active()));
        return data;
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        loadCrankData(tag.getCompound(DATA));
    }

    void loadCrankData(CompoundTag data) {
        try {
            if (!data.contains(MACHINE_ID, Tag.TAG_STRING) || !machineId.toString().equals(data.getString(MACHINE_ID))
                || !data.contains("state", Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid hand crank identity");
            state = new HandCrankState(HandCrankNbt.read(data.getCompound("state")));
            effort = HandCrankState.PlayerEffort.DEFAULT;
            playerPulsePending = false;
        } catch (IllegalArgumentException exception) {
            // Invalid payloads are fail-closed and atomic: keep the live latch unchanged.
        }
        // Player identity/effects are transient and must never survive any load attempt.
        effort = HandCrankState.PlayerEffort.DEFAULT;
        playerPulsePending = false;
    }
}
