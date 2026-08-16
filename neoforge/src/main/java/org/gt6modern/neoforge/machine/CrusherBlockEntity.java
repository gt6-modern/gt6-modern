// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingStateSnapshot;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative platform owner for the first Crusher state machine. */
public final class CrusherBlockEntity extends BlockEntity {
    private final ProcessingStateMachine processing = new ProcessingStateMachine();
    private long observedServerTicks;

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        this(Gt6BlockEntities.KINETIC_CRUSHER.get(), pos, state);
    }

    CrusherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ProcessingStateSnapshot processingState() {
        return processing.state();
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        CrusherBlockEntity blockEntity
    ) {
        blockEntity.tickServerShell();
    }

    void tickServerShell() {
        observedServerTicks++;
    }
}
