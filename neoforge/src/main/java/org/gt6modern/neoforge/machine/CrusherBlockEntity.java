// SPDX-License-Identifier: AGPL-3.0-or-later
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.energy.KineticEnergyBuffer;
import org.gt6modern.core.energy.KineticPhase;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingStateSnapshot;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.ProcessingRecipeManager;
import org.gt6modern.neoforge.energy.KineticEnergyCapabilityAdapter;
import org.gt6modern.neoforge.energy.KineticEnergyHandler;
import org.gt6modern.neoforge.energy.KineticEnergyNbt;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.energy.KineticPacketEnergyAdapter;

/** Server-authoritative platform owner for the first Crusher state machine. */
public final class CrusherBlockEntity extends BlockEntity implements MenuProvider {
    static final int PERSISTENCE_SCHEMA_VERSION = 3;
    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String PROCESSING = "processing";
    private static final String KINETIC_ENERGY = "kinetic_energy";
    private static final String AWAITING_PULL = "awaiting_pull";
    private static final String LAST_KU_PHASE = "last_ku_phase";

    private final ProcessingStateMachine processing = new ProcessingStateMachine();
    private final CrusherInventory inventory;
    private final CrusherStorageAdapter storage;
    private final KineticEnergyBuffer kineticEnergy = new KineticEnergyBuffer(16, 32, 64, 64);
    private final KineticEnergyHandler kineticHandler =
        new KineticEnergyCapabilityAdapter(kineticEnergy, this::setChanged);
    private final Gt6EnergyHandler nativeEnergyHandler =
        new KineticPacketEnergyAdapter(kineticEnergy, this::setChanged);
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> syncInt(processing.state().progressTicks());
                case 1 -> syncInt(processing.state().durationTicks());
                case 2 -> processing.state().phase().ordinal();
                case 3 -> syncInt(kineticEnergy.storedUnits());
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
    private boolean awaitingPull;
    private KineticPhase lastObservedKineticPhase;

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

    public KineticEnergyBuffer kineticEnergy() {
        return kineticEnergy;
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

    public KineticEnergyHandler kineticHandler(Direction side) {
        if (side == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        return side == facing.getOpposite() ? kineticHandler : null;
    }

    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (side == null) return null;
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        return side == facing.getOpposite() ? nativeEnergyHandler : null;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        CrusherBlockEntity blockEntity
    ) {
        blockEntity.tickServerShell();
        blockEntity.syncVisualState(level);
    }

    void tickServerShell() {
        observedServerTicks++;
        tickPoweredProcessing(ProcessingRecipeManager.instance().index());
    }

    void tickPoweredProcessing(RecipeIndex recipes) {
        ProcessingStateSnapshot before = processing.state();
        long energyBefore = kineticEnergy.storedUnits();
        if (before.phase() == ProcessingPhase.IDLE) {
            inventory.semanticInput()
                .flatMap(input -> recipes.find(
                    StarterRecipeMaps.CRUSHER,
                    input,
                    kineticEnergy.storedUnits()
                ))
                .ifPresent(recipe -> storage.tryStart(processing, recipe));
        }
        boolean pullAfterPush = awaitingPull
            && lastObservedKineticPhase == KineticPhase.PUSH
            && kineticEnergy.lastPhase().orElse(null) == KineticPhase.PULL;
        if (processing.state().phase() != ProcessingPhase.IDLE) {
            long required = processing.state().selectedRecipeId()
                .flatMap(recipes::findById)
                .map(ProcessingRecipe::requiredPower)
                .map(requirement -> requirement.unitsPerTick())
                .orElse(0L);
            boolean powered = required > 0 && kineticEnergy.consumeExact(required, false);
            storage.tick(processing, powered, pullAfterPush);
            awaitingPull = processing.state().phase() == ProcessingPhase.AWAITING_COMPLETION
                || processing.state().phase() == ProcessingPhase.OUTPUT_BLOCKED;
        }
        lastObservedKineticPhase = kineticEnergy.lastPhase().orElse(null);
        if (!processing.state().equals(before) || kineticEnergy.storedUnits() != energyBefore) {
            setChanged();
        }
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

    private void syncVisualState(Level level) {
        BlockState state = getBlockState();
        if (!state.hasProperty(CrusherBlock.VISUAL_STATE)) {
            return;
        }
        CrusherVisualState visualState = CrusherVisualState.from(processing.state().phase());
        if (state.getValue(CrusherBlock.VISUAL_STATE) != visualState) {
            level.setBlock(
                getBlockPos(),
                state.setValue(CrusherBlock.VISUAL_STATE, visualState),
                Block.UPDATE_CLIENTS
            );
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
        machine.put(KINETIC_ENERGY, KineticEnergyNbt.write(kineticEnergy.snapshot()));
        machine.putBoolean(AWAITING_PULL, awaitingPull);
        if (awaitingPull && lastObservedKineticPhase != null) {
            machine.putString(LAST_KU_PHASE, lastObservedKineticPhase.persistentName());
        }
        return machine;
    }

    void loadMachineData(CompoundTag machine, HolderLookup.Provider registries) {
        machine = CrusherStateMigrations.migrate(machine);
        if (!machine.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !machine.contains(PROCESSING, Tag.TAG_COMPOUND)
            || !machine.contains(KINETIC_ENERGY, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Incomplete Crusher persistent state");
        }

        ItemStackHandler restoredInventory = new ItemStackHandler(CrusherInventory.SLOT_COUNT);
        restoredInventory.deserializeNBT(registries, machine.getCompound(INVENTORY));
        ProcessingStateSnapshot restored = ProcessingSnapshotNbt.read(machine.getCompound(PROCESSING));
        var restoredKinetic = KineticEnergyNbt.read(machine.getCompound(KINETIC_ENERGY));
        // Validate on a scratch buffer so a corrupt kinetic snapshot fails here,
        // before any real field below is mutated (atomic loadMachineData).
        KineticEnergyBuffer validatedKinetic = new KineticEnergyBuffer(16, 32, 64, 64);
        validatedKinetic.restore(restoredKinetic);
        if (!machine.contains(AWAITING_PULL, Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Missing Crusher completion gate");
        }
        boolean restoredAwaitingPull = machine.getBoolean(AWAITING_PULL);
        KineticPhase restoredLastObservedPhase = machine.contains(LAST_KU_PHASE, Tag.TAG_STRING)
            ? KineticPhase.parse(machine.getString(LAST_KU_PHASE)) : null;
        boolean gatePhase = restored.phase() == ProcessingPhase.AWAITING_COMPLETION
            || restored.phase() == ProcessingPhase.OUTPUT_BLOCKED;
        if (restoredAwaitingPull != gatePhase || (gatePhase && restoredLastObservedPhase == null)
            || (!gatePhase && restoredLastObservedPhase != null)) {
            throw new IllegalArgumentException("Invalid Crusher completion gate state");
        }
        inventory.deserializeNBT(registries, machine.getCompound(INVENTORY));
        processing.restoreState(restored);
        kineticEnergy.restore(restoredKinetic);
        awaitingPull = restoredAwaitingPull;
        lastObservedKineticPhase = restoredLastObservedPhase;
    }

    private static int syncInt(long value) {
        return (int) Math.clamp(value, 0, Integer.MAX_VALUE);
    }
}
