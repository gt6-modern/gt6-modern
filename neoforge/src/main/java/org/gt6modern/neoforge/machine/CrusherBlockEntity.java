// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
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
public final class CrusherBlockEntity extends BlockEntity implements MenuProvider {
    static final int PERSISTENCE_SCHEMA_VERSION = 1;
    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String PROCESSING = "processing";

    private final ProcessingStateMachine processing = new ProcessingStateMachine();
    private final CrusherInventory inventory;
    private final CrusherStorageAdapter storage;
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> syncInt(processing.state().progressTicks());
                case 1 -> syncInt(processing.state().durationTicks());
                case 2 -> processing.state().phase().ordinal();
                default -> throw new IndexOutOfBoundsException("Crusher data index: " + index);
            };
        }

        @Override
        public void set(int index, int value) {
            // The logical server owns processing; client data slots are read-only mirrors.
        }

        @Override
        public int getCount() {
            return CrusherMenu.DATA_COUNT;
        }
    };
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

    ContainerData menuData() {
        return menuData;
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

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.gt6modern.kinetic_crusher");
    }

    @Override
    public AbstractContainerMenu createMenu(
        int containerId,
        Inventory playerInventory,
        Player player
    ) {
        return new CrusherMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(MACHINE_DATA, saveMachineData(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) {
            loadMachineData(tag.getCompound(MACHINE_DATA), registries);
        }
    }

    CompoundTag saveMachineData(HolderLookup.Provider registries) {
        CompoundTag machine = new CompoundTag();
        machine.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        machine.put(INVENTORY, inventory.serializeNBT(registries));
        machine.put(PROCESSING, ProcessingSnapshotNbt.write(processing.state()));
        return machine;
    }

    void loadMachineData(CompoundTag machine, HolderLookup.Provider registries) {
        int schemaVersion = machine.getInt(SCHEMA_VERSION);
        if (schemaVersion != PERSISTENCE_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported Crusher persistence schema: " + schemaVersion
            );
        }
        if (!machine.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !machine.contains(PROCESSING, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Incomplete Crusher persistent state");
        }

        ProcessingStateSnapshot restored = ProcessingSnapshotNbt.read(
            machine.getCompound(PROCESSING)
        );
        inventory.deserializeNBT(registries, machine.getCompound(INVENTORY));
        processing.restoreState(restored);
    }

    private static int syncInt(long value) {
        return (int) Math.clamp(value, 0, Integer.MAX_VALUE);
    }
}
