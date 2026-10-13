// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

/** Transient vanilla menu lifecycle and source 0.1-tick lid; never persisted with contents. */
final class MaterialChestOpeners {
    private final MachineBlockEntity host;
    private final ChestLidController lid = new ChestLidController();
    private final Set<Player> viewers = Collections.newSetFromMap(new IdentityHashMap<>());
    private int visibleCount;
    private final ContainerOpenersCounter counter = new ContainerOpenersCounter() {
        @Override protected void onOpen(Level level, BlockPos pos, BlockState state) { }
        @Override protected void onClose(Level level, BlockPos pos, BlockState state) { }
        @Override protected boolean isOwnContainer(Player player) {
            return host.chestStillValid(player) && player.containerMenu instanceof ChestMenu menu
                && menu.getContainer() == host.chest();
        }
        @Override protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int after) {
            if (before != after) level.sendBlockUpdated(pos, state, state, 3);
        }
    };

    MaterialChestOpeners(MachineBlockEntity host) { this.host = host; }
    void start(Player player) {
        Level level = host.getLevel();
        if (level == null || level.isClientSide || !host.chestStillValid(player) || !viewers.add(player)) return;
        counter.incrementOpeners(player, level, host.getBlockPos(), host.getBlockState());
    }
    void stop(Player player) {
        Level level = host.getLevel();
        if (!viewers.remove(player) || level == null || level.isClientSide || host.isRemoved()) return;
        if (counter.getOpenerCount() > 0) counter.decrementOpeners(player, level, host.getBlockPos(), host.getBlockState());
    }
    void recheck() {
        Level level = host.getLevel();
        if (level == null || level.isClientSide || host.isRemoved()) return;
        viewers.removeIf(player -> !host.chestStillValid(player)
            || !(player.containerMenu instanceof ChestMenu menu) || menu.getContainer() != host.chest());
        counter.recheckOpeners(level, host.getBlockPos(), host.getBlockState());
    }
    int count() { return counter.getOpenerCount(); }
    void receive(int count) { visibleCount = Math.max(0, count); lid.shouldBeOpen(visibleCount > 0); }
    float openness(float partialTick) { return lid.getOpenness(partialTick); }
    void clientTick() {
        Level level = host.getLevel();
        if (level == null || !level.isClientSide) return;
        net.minecraft.sounds.SoundEvent sound = advanceLid();
        if (sound != null) {
            BlockPos pos = host.getBlockPos();
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                sound, SoundSource.BLOCKS, 0.5F, 0.9F + level.random.nextFloat() * 0.1F, false);
        }
    }
    net.minecraft.sounds.SoundEvent advanceLid() {
        float before = lid.getOpenness(1);
        lid.tickLid();
        float after = lid.getOpenness(1);
        boolean opening = visibleCount > 0 && after > 0.1F && before <= 0.1F;
        boolean closing = visibleCount == 0 && after < 0.5F && before >= 0.5F;
        return opening ? SoundEvents.CHEST_OPEN : closing ? SoundEvents.CHEST_CLOSE : null;
    }
}
