// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingStateSnapshot;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.ProcessingRecipeManager;

/** Server-authoritative platform owner for the first Crusher state machine. */
public final class CrusherBlockEntity extends BlockEntity {
    private final ProcessingStateMachine processing = new ProcessingStateMachine();
    private final CrusherInventory inventory;
    private final CrusherStorageAdapter storage;
    private long observedServerTicks;

    /** Temporary unpowered vertical-slice harness; a real KU source replaces this in T05x. */
    static final long HARNESS_KINETIC_POWER_PER_TICK = 16;

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        this(Gt6BlockEntities.KINETIC_CRUSHER.get(), pos, state);
    }

    CrusherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, new ItemStackRecipeAdapter());
    }

    private CrusherBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state,
        ItemStackRecipeAdapter stackAdapter
    ) {
        this(type, pos, state, stackAdapter::toCoreInput, stackAdapter::toMinecraftOutput);
    }

    CrusherBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state,
        Function<ItemStack, Optional<MaterialFormStack>> inputAdapter,
        Function<MaterialFormStack, ItemStack> outputAdapter
    ) {
        super(type, pos, state);
        inventory = new CrusherInventory(inputAdapter, this::setChanged);
        storage = new CrusherStorageAdapter(inventory, outputAdapter);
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
        tickProcessing(
            ProcessingRecipeManager.instance().index(),
            HARNESS_KINETIC_POWER_PER_TICK
        );
    }

    void tickProcessing(RecipeIndex recipes, long availableKineticPowerPerTick) {
        ProcessingStateSnapshot before = processing.state();
        if (before.phase() == ProcessingPhase.IDLE) {
            inventory.semanticInput()
                .flatMap(input -> recipes.find(
                    StarterRecipeMaps.CRUSHER,
                    input,
                    availableKineticPowerPerTick
                ))
                .ifPresent(recipe -> storage.tryStart(processing, recipe));
        }
        if (processing.state().phase() != ProcessingPhase.IDLE) {
            storage.tick(processing, true);
        }
        if (!processing.state().equals(before)) {
            setChanged();
        }
    }
}
