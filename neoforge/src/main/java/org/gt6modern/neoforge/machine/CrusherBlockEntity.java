// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingStateSnapshot;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Server-authoritative platform owner for the first Crusher state machine. */
public final class CrusherBlockEntity extends BlockEntity {
    private final ItemStackRecipeAdapter stackAdapter = new ItemStackRecipeAdapter();
    private final ProcessingStateMachine processing = new ProcessingStateMachine();
    private final CrusherInventory inventory = new CrusherInventory(
        stackAdapter::toCoreInput,
        this::setChanged
    );
    private final CrusherStorageAdapter storage = new CrusherStorageAdapter(
        inventory,
        stackAdapter::toMinecraftOutput
    );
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

    public CrusherInventory inventory() {
        return inventory;
    }

    CrusherStorageAdapter storage() {
        return storage;
    }

    public IItemHandler itemHandler(Direction side) {
        if (side == Direction.UP) {
            return inventory.inputView();
        }
        if (side == Direction.DOWN) {
            return inventory.outputView();
        }
        return null;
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
