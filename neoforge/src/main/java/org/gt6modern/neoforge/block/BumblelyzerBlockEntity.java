// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleItemState;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyFamilyDefinition;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.recipe.bumble.BumblelyzerRecipeAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * Modern equivalent of the legacy Bumblelyzer (pinned legacy {@code 3703e403},
 * MTE 20541-20545, {@code MultiTileEntityBasicMachineElectric}): the bee analyzer.
 * Each run processes up to the legacy {@code NBT_PARALLEL = 64} copies, capped by the
 * tier voltage gate ({@code NBT_INPUT / 16}), available bees/plates/honey and output
 * room. The scanning branch consumes 10 mB honey and one tiny paper plate per bee over
 * 64 ticks; the pass-through branch re-publishes already-scanned bees in 1 tick. Each
 * copy draws 16 units/tick, so per-tick energy scales with the copy count while the
 * duration does not (legacy {@code mParallelDuration = false}). The pure job lifecycle lives in core
 * ({@link org.gt6modern.core.bee.BumblelyzerRuntime}); this shell owns the slots,
 * the honey tank, the EU packet buffer and persistence.
 *
 * <p>Energy gate: the voltage tier scales the accepted packet size (legacy
 * {@code NBT_INPUT} 32/128/512/2048/8192) and caps the per-run batch at
 * {@code NBT_INPUT / 16} copies, at least one; each copy draws 16 units/tick.</p>
 */
public final class BumblelyzerBlockEntity extends BlockEntity implements MenuProvider {
    static final int PERSISTENCE_SCHEMA_VERSION = 1;
    static final int SLOT_COUNT = 3;
    static final int SLOT_BEE = 0;
    static final int SLOT_PLATE = 1;
    static final int SLOT_OUTPUT = 2;
    static final int TANK_CAPACITY_MB = 1000;
    private static final long ENERGY_BUFFER_TICKS = 600;
    private static final String MACHINE_DATA = "gt6modern_bumblelyzer";
    private static final String SCHEMA_VERSION = "schema";
    private static final String INVENTORY = "inventory";
    private static final String TANK = "tank";
    private static final String BUFFER = "buffer";
    private static final String PENDING = "pending";

    private final int tier;
    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final HoneyTank tank = new HoneyTank();
    private final PacketEnergyBuffer energyBuffer;
    private final PacketEnergyCapabilityAdapter nativeEnergyHandler;
    private final BumblelyzerRecipeAdapter recipeAdapter = new BumblelyzerRecipeAdapter();
    private final org.gt6modern.core.bee.BumblelyzerRuntime runtime =
        new org.gt6modern.core.bee.BumblelyzerRuntime();
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            var plan = runtime.activePlan();
            return switch (index) {
                case 0 -> plan == null ? 0
                    : syncInt(Math.max(0, plan.durationTicks() - runtime.remainingTicks()));
                case 1 -> plan == null ? 0 : syncInt(plan.durationTicks());
                case 2 -> syncInt(energyBuffer.storedUnits());
                case 3 -> syncInt(energyBuffer.capacity());
                case 4 -> tank.getFluidInTank(0).getAmount();
                case 5 -> TANK_CAPACITY_MB;
                case 6 -> plan == null ? 0 : plan.parallelCount();
                case 7 -> runtime.idle() ? 0 : 1;
                default -> throw new IndexOutOfBoundsException("Bumblelyzer data index: " + index);
            };
        }

        @Override
        public void set(int index, int value) {
            // Server owns machine state; client data slots are read-only mirrors.
        }

        @Override
        public int getCount() {
            return BumblelyzerMenu.DATA_COUNT;
        }
    };
    private ItemStack pendingOutput = ItemStack.EMPTY;
    private BumblelyzerVisualState visualState = BumblelyzerVisualState.IDLE;

    public BumblelyzerBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.BUMBLELYZER.get(), pos, state);
        this.tier = state.getBlock() instanceof BumblelyzerBlock block
            ? block.tier() : 1;
        long maximumInput = maximumInputUnits(this.tier);
        this.energyBuffer = new PacketEnergyBuffer(
            energyFamily(), 1, maximumInput, maximumInput,
            Math.multiplyExact(maximumInput, ENERGY_BUFFER_TICKS));
        this.nativeEnergyHandler = new PacketEnergyCapabilityAdapter(energyBuffer, this::setChanged);
    }

    /** Legacy NBT_INPUT of the tier (units/tick packet gate). */
    public static long maximumInputUnits(int tier) {
        return switch (tier) {
            case 1 -> 32;
            case 2 -> 128;
            case 3 -> 512;
            case 4 -> 2048;
            default -> 8192;
        };
    }

    public long maximumInputUnits() {
        return maximumInputUnits(tier);
    }

    /** Last visual state computed by the server tick (presentation mirror, not persisted). */
    BumblelyzerVisualState visualState() {
        return visualState;
    }

    public int tier() {
        return tier;
    }

    private static Direction facing(BlockState state) {
        return state.hasProperty(HorizontalDirectionalBlock.FACING)
            ? state.getValue(HorizontalDirectionalBlock.FACING)
            : HorizontalMachineFacing.DEFAULT_FACING;
    }

    @Override
    public void setBlockState(BlockState state) {
        Direction previousFacing = facing(getBlockState());
        super.setBlockState(state);
        if (previousFacing != facing(state)) {
            invalidateCapabilities();
        }
    }

    private static EnergyFamilyDefinition energyFamily() {
        return CompleteEnergyCatalog.loadDefault()
            .require(EnergyTypeId.parse("gt6modern:electricity"));
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public PacketEnergyBuffer energyBuffer() {
        return energyBuffer;
    }

    public PacketEnergyCapabilityAdapter nativeEnergyHandler() {
        return nativeEnergyHandler;
    }

    ContainerData menuData() {
        return menuData;
    }

    private static int syncInt(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    /**
     * Sided item automation view (legacy Loader_MultiTileEntities.java:1608): inserts on
     * UP or the machine's LEFT (facing clockwise) reach the two input slots only; extracts
     * on DOWN or RIGHT (facing counter-clockwise) reach the output slot only. Other faces
     * expose no item capability; an unsided query keeps the raw inventory.
     */
    public IItemHandler itemHandler(Direction side) {
        if (side == null) return inventory;
        Direction facing = facing(getBlockState());
        if (BumblelyzerSideAccess.isItemInputSide(facing, side)) {
            return BumblelyzerSideAccess.inputView(inventory, SLOT_OUTPUT,
                BumblelyzerBlockEntity::isValidInputStack);
        }
        if (BumblelyzerSideAccess.isItemOutputSide(facing, side)) {
            return BumblelyzerSideAccess.outputView(inventory, SLOT_OUTPUT);
        }
        return null;
    }

    /**
     * Sided honey/honeydew tank view (legacy {@code NBT_TANK_SIDE_IN = SBIT_U|SBIT_D}):
     * fillable on UP/DOWN only; the input tank never drains through automation.
     */
    public IFluidHandler fluidHandler(Direction side) {
        if (side == null) return tank;
        return BumblelyzerSideAccess.isTankInputSide(side)
            ? BumblelyzerSideAccess.fillOnly(tank) : null;
    }

    /** Energy is accepted only from the machine's BACK face (legacy {@code SBIT_B}). */
    public PacketEnergyCapabilityAdapter energyHandler(Direction side) {
        if (side == null) return nativeEnergyHandler;
        return BumblelyzerSideAccess.isEnergyInputSide(facing(getBlockState()), side)
            ? nativeEnergyHandler : null;
    }

    public HoneyTank tank() {
        return tank;
    }

    /** The tiny paper plate the scanning branch consumes (legacy OP.plateTiny Paper). */
    static boolean isTinyPaperPlate(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var item = Gt6Items.catalogFormItems().get(ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "form_plate_tiny"));
        if (item == null || stack.getItem() != item.get()) return false;
        String material = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        return ("gt6modern:paper").equals(material);
    }

    /** Legacy {@code canInsertItem2} slot identity gate, mirroring the GUI placement rules. */
    static boolean isValidInputStack(int slot, ItemStack stack) {
        return slot == SLOT_BEE ? stack.getItem() instanceof BumbleBeeItem
            : slot == SLOT_PLATE && isTinyPaperPlate(stack);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState,
        BumblelyzerBlockEntity blockEntity) {
        blockEntity.tickMachine(level);
    }

    void tickMachine(Level level) {
        boolean justActive;
        if (!runtime.idle()) {
            var plan = runtime.activePlan();
            boolean powered = plan.energyPerTick() == 0
                || energyBuffer.consumeExact(plan.energyPerTick(), false);
            runtime.tick(powered);
            if (runtime.idle()) publishOutput(level);
            justActive = powered;
        } else {
            justActive = tryStartJob();
        }
        updateVisualState(level, chooseVisualState(justActive, runtime.idle(),
            energyBuffer.storedUnits(), maximumInputUnits() / 2));
    }

    private boolean tryStartJob() {
        if (!pendingOutput.isEmpty()) return false; // output blocked; never double-consume
        ItemStack bee = inventory.getStackInSlot(SLOT_BEE);
        if (bee.isEmpty()) return false;
        var analysis = recipeAdapter.analyze(bee).orElse(null);
        if (analysis == null) return false;
        int outputRoom = outputRoomFor(analysis.output());
        if (outputRoom <= 0) return false;
        BumbleItemState beeState = semanticState(bee);
        if (beeState == null) return false;
        var plan = runtime.tryStart(beeState, bee.getCount(),
            tank.getFluidInTank(0).getAmount(),
            inventory.getStackInSlot(SLOT_PLATE).getCount(),
            outputRoom, maximumInputUnits());
        if (plan.isEmpty()) return false;
        var start = plan.orElseThrow();
        // D222: legacy doWork only enters doActive/mActive when stored energy covers
        // mInputMin (NBT_INPUT / 2) and the recipe requirement. Gate the start here so
        // zero/low-energy inventories neither start a run nor lose their inputs.
        if (energyBuffer.storedUnits() < Math.max(maximumInputUnits() / 2, start.energyPerTick())) {
            return false;
        }
        // Atomic consumption ownership (core contract): inputs leave the slots
        // exactly when the job is accepted, so an aborted job cannot leak them.
        if (start.honeyMbToConsume() > 0) {
            tank.drainInternal((int) start.honeyMbToConsume());
        }
        if (start.platesToConsume() > 0) {
            inventory.extractItem(SLOT_PLATE, (int) start.platesToConsume(), false);
        }
        inventory.extractItem(SLOT_BEE, start.parallelCount(), false);
        pendingOutput = analysis.output().copyWithCount(start.parallelCount());
        runtime.begin(start);
        setChanged();
        return true;
    }

    /**
     * Legacy {@code MultiTileEntityBasicMachine} selects its overlay with
     * {@code mActive ? overlay_active : mRunning ? overlay_running : overlay}
     * (line 1014). {@code activeThisTick} is true when this tick started a run (only
     * after the legacy half-packet start gate in {@link #tryStartJob()}) or progressed
     * an active run; an unpowered active job therefore falls back to the static overlay.
     * {@code mRunning} is the idle, energized state: stored energy at least
     * {@code NBT_INPUT / 2}. D222 records the intentional difference on active runs:
     * legacy raises the per-tick energy to at least {@code NBT_INPUT / 2} by overclocking
     * (line 773), while the existing fixed-rate model keeps draining {@code 16 * copies}
     * per tick below that floor once the run has started.
     */
    static BumblelyzerVisualState chooseVisualState(boolean justActive, boolean idle,
        long storedEnergy, long minimumInput) {
        if (justActive) return BumblelyzerVisualState.ACTIVE;
        if (idle && storedEnergy >= minimumInput) return BumblelyzerVisualState.RUNNING;
        return BumblelyzerVisualState.IDLE;
    }

    /** Applies the visual state when supported; other blocks are returned unchanged. */
    static BlockState withVisualState(BlockState state, BumblelyzerVisualState next) {
        return state.hasProperty(BumblelyzerBlock.VISUAL_STATE)
            ? state.setValue(BumblelyzerBlock.VISUAL_STATE, next)
            : state;
    }

    private void updateVisualState(Level level, BumblelyzerVisualState next) {
        visualState = next;
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        if (!state.hasProperty(BumblelyzerBlock.VISUAL_STATE)
            || state.getValue(BumblelyzerBlock.VISUAL_STATE) == next) {
            return;
        }
        BlockState nextState = withVisualState(state, next);
        if (nextState != state) {
            level.setBlock(getBlockPos(), nextState, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Free output room for one resolved output stack (legacy {@code canOutput}): an
     * empty slot fits a full stack, a matching stack fits only its remaining room
     * ({@code (max - count) / outputSize}), and a different item blocks the run.
     */
    private int outputRoomFor(ItemStack output) {
        ItemStack slot = inventory.getStackInSlot(SLOT_OUTPUT);
        if (slot.isEmpty()) {
            return Math.max(1, output.getMaxStackSize() / output.getCount());
        }
        if (!ItemStack.isSameItemSameComponents(slot, output)) return 0;
        return Math.max(0, (slot.getMaxStackSize() - slot.getCount()) / output.getCount());
    }

    private void publishOutput(Level level) {
        if (pendingOutput.isEmpty()) return;
        ItemStack leftover = inventory.insertItem(SLOT_OUTPUT, pendingOutput, false);
        pendingOutput = ItemStack.EMPTY;
        // The level is absent only in unit tests, whose output slots always fit.
        if (!leftover.isEmpty() && level != null) {
            net.minecraft.world.level.block.Block.popResource(level, getBlockPos(), leftover);
        }
        setChanged();
    }

    /**
     * @return the bee's semantic state, or {@code null} when the stack is not a bee item
     *     or carries a missing/unknown species id.
     */
    private BumbleItemState semanticState(ItemStack beeStack) {
        if (!(beeStack.getItem() instanceof BumbleBeeItem beeItem)) return null;
        Integer speciesId = beeStack.get(Gt6DataComponents.BUMBLE_SPECIES.get());
        if (speciesId == null
            || !org.gt6modern.core.bee.BumbleSpeciesCatalog.exists(speciesId)) {
            return null;
        }
        Boolean scanned = beeStack.get(Gt6DataComponents.BUMBLE_SCANNED.get());
        return new BumbleItemState(speciesId, beeItem.caste(), scanned == Boolean.TRUE);
    }

    /** Break behaviour: contained items drop with the body. */
    java.util.List<ItemStack> breakContents() {
        java.util.List<ItemStack> dropped = new java.util.ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                dropped.add(stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        pendingOutput = ItemStack.EMPTY;
        setChanged();
        return dropped;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.gt6modern.bumblelyzer");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
        Player player) {
        return new BumblelyzerMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.put(INVENTORY, inventory.serializeNBT(registries));
        CompoundTag tankTag = new CompoundTag();
        FluidStack contents = tank.getFluidInTank(0);
        if (!contents.isEmpty()) {
            tankTag.put(TANK, contents.save(registries));
        }
        data.put(TANK, tankTag);
        data.put(BUFFER, PacketEnergyNbt.write(energyBuffer.snapshot()));
        CompoundTag pending = new CompoundTag();
        if (!pendingOutput.isEmpty() && runtime.activePlan() != null) {
            pending.put("output", pendingOutput.save(registries));
            pending.putLong("remaining", runtime.remainingTicks());
            pending.putLong("energy_per_tick", runtime.activePlan().energyPerTick());
        }
        data.put(PENDING, pending);
        tag.put(MACHINE_DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(MACHINE_DATA);
        int schema = data.getInt(SCHEMA_VERSION);
        if (schema < 1 || schema > PERSISTENCE_SCHEMA_VERSION
            || !data.contains(INVENTORY, Tag.TAG_COMPOUND)) {
            return; // Unknown schema: keep the default empty machine atomically.
        }
        inventory.deserializeNBT(registries, data.getCompound(INVENTORY));
        if (data.contains(TANK, Tag.TAG_COMPOUND)) {
            CompoundTag tankTag = data.getCompound(TANK);
            tank.contents = tankTag.contains(TANK, Tag.TAG_COMPOUND)
                ? FluidStack.parse(registries, tankTag.getCompound(TANK)).orElse(FluidStack.EMPTY)
                : FluidStack.EMPTY;
        }
        if (data.contains(BUFFER, Tag.TAG_COMPOUND)) {
            energyBuffer.restore(PacketEnergyNbt.read(data.getCompound(BUFFER)));
        }
        pendingOutput = ItemStack.EMPTY;
        if (data.contains(PENDING, Tag.TAG_COMPOUND)) {
            CompoundTag pending = data.getCompound(PENDING);
            ItemStack output = pending.contains("output", Tag.TAG_COMPOUND)
                ? ItemStack.parse(registries, pending.getCompound("output")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
            long remaining = pending.getLong("remaining");
            long energyPerTick = pending.getLong("energy_per_tick");
            BumbleItemState state = output.isEmpty() ? null : semanticState(output);
            if (state != null && remaining > 0 && energyPerTick > 0
                && output.getCount() <= org.gt6modern.core.bee.BumblelyzerLogic.PARALLEL_LIMIT) {
                // Exact resume: the countdown restarts at the persisted remaining
                // ticks and the resources were already consumed before the save.
                pendingOutput = output;
                runtime.begin(new org.gt6modern.core.bee.BumblelyzerRuntime.StartPlan(
                    state, output.getCount(), remaining, energyPerTick, 0, 0));
            }
        }
    }

    /** Single-slot honey/honeydew tank (legacy tank capacity 1000, input-only fluids). */
    public final class HoneyTank implements IFluidHandler {
        private FluidStack contents = FluidStack.EMPTY;

        static boolean accepts(FluidStack stack) {
            if (stack.isEmpty()) return false;
            FluidId id = Gt6Fluids.idOf(stack.getFluid()).orElse(null);
            return id != null && org.gt6modern.core.bee.BumblelyzerLogic.acceptsFluidPath(
                id.value().path());
        }

        void drainInternal(int amountMb) {
            if (contents.isEmpty()) return;
            contents = contents.copyWithAmount(contents.getAmount() - amountMb);
            if (contents.getAmount() <= 0) contents = FluidStack.EMPTY;
            setChanged();
        }

        @Override public int getTanks() {
            return 1;
        }

        @Override public FluidStack getFluidInTank(int tankIndex) {
            return contents;
        }

        @Override public int getTankCapacity(int tankIndex) {
            return TANK_CAPACITY_MB;
        }

        @Override public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return accepts(stack);
        }

        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!accepts(resource)) return 0;
            if (contents.isEmpty()) {
                int accepted = Math.min(resource.getAmount(), TANK_CAPACITY_MB);
                if (action.execute()) {
                    contents = resource.copyWithAmount(accepted);
                    setChanged();
                }
                return accepted;
            }
            if (!FluidStack.isSameFluidSameComponents(contents, resource)) return 0;
            int accepted = Math.min(resource.getAmount(), TANK_CAPACITY_MB - contents.getAmount());
            if (accepted > 0 && action.execute()) {
                contents = contents.copyWithAmount(contents.getAmount() + accepted);
                setChanged();
            }
            return accepted;
        }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            if (contents.isEmpty() || !FluidStack.isSameFluidSameComponents(contents, resource)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            if (contents.isEmpty() || maxDrain <= 0) return FluidStack.EMPTY;
            int amount = Math.min(maxDrain, contents.getAmount());
            FluidStack result = contents.copyWithAmount(amount);
            if (action.execute()) {
                drainInternal(amount);
            }
            return result;
        }
    }
}
