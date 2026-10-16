// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.EnderGarbageRules;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Nine recoverable GUI slots; automation can only insert. Destruction does not trash them. */
public final class CatalogEnderGarbageBinRuntime extends SimpleContainer {
    public static final int SLOT_COUNT = 9;
    public static final int SCHEMA_VERSION = 1;

    private final MachineBlockEntity host;
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final BooleanSupplier active;
    private final BooleanSupplier redstoneLocked;
    private final Supplier<EnderGarbageItemPool> itemPool;
    private boolean neighborUpdated;
    private boolean removedForDestruction;

    public CatalogEnderGarbageBinRuntime(MachineBlockEntity host, BooleanSupplier active) {
        super(SLOT_COUNT);
        this.host = Objects.requireNonNull(host);
        this.changed = host::setChanged;
        this.validPlayer = player -> player != null && player.isAlive()
            && (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                || !serverPlayer.hasDisconnected()) && host.canUseStorage(player);
        this.active = Objects.requireNonNull(active);
        this.redstoneLocked = () -> CatalogTransportBlockEntity.loadedSignalView(host.getLevel())
            .hasNeighborSignal(host.getBlockPos());
        this.itemPool = () -> EnderGarbageItemPool.get((ServerLevel) host.getLevel());
    }

    /** Isolated item-side test/persistence staging seam; live world runtimes use the host constructor. */
    CatalogEnderGarbageBinRuntime(Runnable changed, Predicate<Player> validPlayer,
            BooleanSupplier active, BooleanSupplier redstoneLocked, Supplier<EnderGarbageItemPool> itemPool) {
        super(SLOT_COUNT);
        this.host = null;
        this.changed = Objects.requireNonNull(changed);
        this.validPlayer = Objects.requireNonNull(validPlayer);
        this.active = Objects.requireNonNull(active);
        this.redstoneLocked = Objects.requireNonNull(redstoneLocked);
        this.itemPool = Objects.requireNonNull(itemPool);
    }

    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && entry.legacyId() == 32709;
    }

    public boolean isLiveServerHost() {
        if (removedForDestruction || !active.getAsBoolean()) return false;
        if (host == null) return true; // Isolated item-side test seam only.
        if (!handles(host.entry()) || !(host.getLevel() instanceof ServerLevel level)
                || !HopperWorldRuntime.current(host, level)) return false;
        var chunk = HopperWorldRuntime.loadedChunk(level, host.getBlockPos());
        return chunk.getBlockState(host.getBlockPos()).getBlock() instanceof MachineBlock block
            && handles(block.entry());
    }

    public void neighborChanged() {
        neighborUpdated = true;
    }

    /** Called once per natural server tick, using the host's age rather than wall time. */
    public int tick(long timer) {
        boolean updated = neighborUpdated;
        neighborUpdated = false;
        if (!isLiveServerHost()
                || !EnderGarbageRules.shouldTrash(timer, updated, redstoneLocked.getAsBoolean())
                || isEmpty()) return 0;
        EnderGarbageItemPool pool = itemPool.get();
        int cleared = 0;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = getItems().get(slot);
            if (stack.isEmpty()) continue;
            pool.deposit(stack, stack.getCount());
            cleared += stack.getCount();
            // Source GarbageGT.trash(array) clears even blacklist/full-pool rejection.
            getItems().set(slot, ItemStack.EMPTY);
        }
        if (cleared > 0) setChanged();
        return cleared;
    }

    /** Ordinary canDrop=false removal deliberately destroys pending items without recovery. */
    public void removeWithoutRecovery() {
        if (removedForDestruction) return;
        removedForDestruction = true;
        boolean hadContents = !isEmpty();
        getItems().clear();
        if (hadContents) setChanged();
    }

    public void onExploded() {
        if (host != null && isLiveServerHost()) onExploded(() -> host.getLevel().random.nextInt(3));
    }

    /** Deterministic dice seam covers the source 2/3-per-slot recovery rule. */
    void onExploded(java.util.function.IntSupplier nextThird) {
        if (!isLiveServerHost()) return;
        EnderGarbageItemPool pool = null;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            int roll = nextThird.getAsInt();
            ItemStack stack = getItems().get(slot);
            if (roll != 0 && !stack.isEmpty()) {
                if (pool == null) pool = itemPool.get();
                pool.deposit(stack, stack.getCount());
            }
        }
        removeWithoutRecovery();
    }

    public IItemHandler itemHandler() { return items; }
    public IItemHandler itemHandler(Direction side) { return items; }
    public IFluidHandler fluidHandler() { return fluids; }

    public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        if (side != Direction.UP || !fluidInputAllowed()) return null;
        ServerLevel openedLevel = (ServerLevel) host.getLevel();
        return EnderGarbageFluidPool.openFunnel(openedLevel,
            () -> host.getLevel() == openedLevel && fluidInputAllowed());
    }

    private boolean fluidInputAllowed() {
        return host != null && isLiveServerHost() && !redstoneLocked.getAsBoolean();
    }

    @Override
    public boolean stillValid(Player player) {
        return isLiveServerHost() && validPlayer.test(player);
    }

    public EnderGarbageBinMenu createMenu(int id, Inventory inventory) {
        return new EnderGarbageBinMenu(id, inventory, this);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        Objects.requireNonNull(stack);
        if (!validSlot(slot)) throw new IndexOutOfBoundsException("slot " + slot);
        if (!stack.isEmpty() && stack.getCount() > Math.min(getMaxStackSize(), stack.getMaxStackSize())) {
            throw new IllegalArgumentException("Oversized Ender Garbage Bin stack");
        }
        getItems().set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return validSlot(slot) && !stack.isEmpty();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        changed.run();
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag result = new CompoundTag();
        result.putInt("version", SCHEMA_VERSION);
        ListTag items = new ListTag();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = getItems().get(slot);
            if (stack.isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("slot", slot);
            entry.put("item", stack.save(registries));
            items.add(entry);
        }
        result.put("items", items);
        return result;
    }

    /** Parses before replacing any slot; loading is not a garbage-deposit operation. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("version", Tag.TAG_INT) || tag.getInt("version") != SCHEMA_VERSION
                || !(tag.get("items") instanceof ListTag items)
                || (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Invalid Ender Garbage Bin schema");
        }
        NonNullList<ItemStack> restored = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int index = 0; index < items.size(); index++) {
            CompoundTag entry = items.getCompound(index);
            if (!entry.contains("slot", Tag.TAG_INT) || !validSlot(entry.getInt("slot"))
                    || !entry.contains("item", Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Invalid Ender Garbage Bin slot");
            }
            int slot = entry.getInt("slot");
            ItemStack stack = ItemStack.parse(registries, entry.getCompound("item"))
                .orElseThrow(() -> new IllegalArgumentException("Invalid Ender Garbage Bin item"));
            if (!restored.get(slot).isEmpty() || stack.isEmpty()
                    || stack.getCount() > Math.min(64, stack.getMaxStackSize())) {
                throw new IllegalArgumentException("Duplicate or oversized Ender Garbage Bin item");
            }
            restored.set(slot, stack);
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) getItems().set(slot, restored.get(slot));
        neighborUpdated = false;
    }

    private static boolean validSlot(int slot) { return slot >= 0 && slot < SLOT_COUNT; }

    private final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return SLOT_COUNT; }
        @Override public ItemStack getStackInSlot(int slot) {
            return isLiveServerHost() && validSlot(slot) ? getItem(slot).copy() : ItemStack.EMPTY;
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            Objects.requireNonNull(stack);
            if (!isLiveServerHost() || !validSlot(slot) || stack.isEmpty()) return stack.copy();
            ItemStack existing = getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return stack.copy();
            int room = Math.min(64, stack.getMaxStackSize()) - existing.getCount();
            int accepted = Math.min(Math.max(0, room), stack.getCount());
            if (accepted > 0 && !simulate) setItem(slot, stack.copyWithCount(existing.getCount() + accepted));
            return accepted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return validSlot(slot) ? 64 : 0; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return isLiveServerHost() && canPlaceItem(slot, stack);
        }
    };

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? Integer.MAX_VALUE : 0; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && !stack.isEmpty() && fluidInputAllowed();
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            return fluidInputAllowed() ? EnderGarbageFluidPool.fill((ServerLevel) host.getLevel(), stack, action) : 0;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    };
}
