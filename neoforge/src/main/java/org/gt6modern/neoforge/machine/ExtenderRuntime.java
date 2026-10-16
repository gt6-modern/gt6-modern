// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.ExtenderRedstoneState;

/**
 * B04 Extender/Bridge inventory, fluid, and universal signal runtime.
 *
 * <p>Independent of the sensor panel runtime. The reviewed
 * {@link ExtenderTargetResolver} is reused verbatim.</p>
 *
 * <p>Exact profiles matched on both {@link MachineCatalogEntry#legacyId()} and
 * {@link MachineCatalogEntry#legacyClass()}:</p>
 *
 * <ul>
 *   <li>{@code 30000} inventory extender (legacy class {@code MultiTileEntityExtender})</li>
 *   <li>{@code 30001} fluid extender ({@code MultiTileEntityExtender})</li>
 *   <li>{@code 30002} inventory+fluid extender ({@code MultiTileEntityExtender})</li>
 *   <li>{@code 30255} universal extender ({@code MultiTileEntityExtenderController})</li>
 *   <li>{@code 30500} inventory bridge ({@code MultiTileEntityBridge})</li>
 *   <li>{@code 30501} fluid bridge ({@code MultiTileEntityBridge})</li>
 *   <li>{@code 30502} inventory+fluid bridge ({@code MultiTileEntityBridge})</li>
 *   <li>{@code 30755} universal bridge ({@code MultiTileEntityBridgeController})</li>
 * </ul>
 *
 * <p>Filter ids {@code 30256..30259} belong to another worker and are not accepted.
 * There is no fallback profile.</p>
 *
 * <p>Every returned {@link IItemHandler}/{@link IFluidHandler} is a stable per-side
 * facade created once per constructor call, resolving the endpoint afresh on every
 * operation. Replacing/unloading the endpoint or invalidating the host therefore
 * rejects stale access. No fake stored inventory, no unbounded chain.</p>
 *
 * <p>Universal redstone/comparator uses the pinned sided contracts. Other universal
 * control channels remain separate from this signal implementation.</p>
 */
public final class ExtenderRuntime {

    /** Versioned schema for {@link #save()} / {@link #load(CompoundTag)}. */
    public static final int SCHEMA_VERSION = 1;

    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_FRONT = "front";
    private static final String TAG_SECOND = "second";

    private final MachineBlockEntity host;
    private final MachineCatalogEntry entry;
    private final Profile profile;

    /**
     * Stable per-side facades. Index: null side = 6, otherwise {@link Direction#ordinal()}.
     * Created once; each operation resolves the endpoint afresh.
     */
    private final IItemHandler[] itemFacades;
    private final IFluidHandler[] fluidFacades;

    private Direction front;
    private Direction second;
    private ExtenderRedstoneState signals = ExtenderRedstoneState.ZERO;
    private final int[] previousBridgeWeak = new int[6];
    private final int[] previousBridgeComparator = new int[6];
    private boolean queryingWeak;
    private boolean queryingComparator;

    public ExtenderRuntime(MachineBlockEntity host, MachineCatalogEntry entry) {
        this.host = Objects.requireNonNull(host, "host");
        this.entry = Objects.requireNonNull(entry, "entry");
        this.profile = Profile.of(entry);
        if (profile == null) {
            throw new IllegalArgumentException(
                "Not an extender/bridge profile: " + entry.legacyId() + "/" + entry.legacyClass());
        }
        this.front = resolveInitialFront();
        this.second = front.getOpposite();
        this.itemFacades = buildItemFacades();
        this.fluidFacades = buildFluidFacades();
    }

    /**
     * True when {@code entry} matches one of the exact B04 extender/bridge profiles
     * by both legacy id and legacy class.
     */
    public static boolean supports(MachineCatalogEntry entry) {
        return entry != null && Profile.of(entry) != null;
    }

    private Direction resolveInitialFront() {
        BlockState state = host.getBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            return state.getValue(HorizontalDirectionalBlock.FACING);
        }
        return Direction.NORTH;
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    public Profile profile() {
        return profile;
    }

    public boolean isBridge() {
        return profile.bridge;
    }

    public boolean supportsControl() {
        return profile.control;
    }

    public boolean supportsRedstone() {
        return profile.redstone;
    }

    /** Query direction is consumer-to-source, matching Block.getSignal. */
    public int weakSignal(Direction queryDirection) {
        if (!profile.redstone || queryDirection == null || !ExtenderSignalAccess.current(host)) return 0;
        if (!profile.bridge) return signals.weakOutput(queryDirection.getOpposite() == front);
        if (queryingWeak) return 0;
        queryingWeak = true;
        try {
            // Pinned Bridge.isProvidingWeakPower2(OPOS[query]); do not reuse the
            // comparator convention here: that entry point takes a physical face.
            return ExtenderSignalAccess.redstoneIncoming(host, queryDirection.getOpposite());
        } finally {
            queryingWeak = false;
        }
    }

    /** Physical face on this block, matching legacy getComparatorInputOverride. */
    public int comparatorOn(Direction physicalFace) {
        if (!profile.redstone || physicalFace == null || !ExtenderSignalAccess.current(host)) return 0;
        if (!profile.bridge) return signals.comparatorInput();
        if (queryingComparator) return 0;
        queryingComparator = true;
        try {
            return ExtenderSignalAccess.comparatorIncoming(host, physicalFace.getOpposite());
        } finally {
            queryingComparator = false;
        }
    }

    /** A bridge has no single unsided analog value; actual consumers use comparatorOn. */
    public int unsidedComparator() {
        return profile.bridge ? 0 : comparatorOn(front);
    }

    /** Server-tick cache for extenders; bridge output remains query-time, never cached. */
    public void tickSignals() {
        if (!profile.redstone || !ExtenderSignalAccess.current(host)) return;
        boolean changed = false;
        if (profile.bridge) {
            for (Direction face : Direction.values()) {
                int weak = weakSignal(face.getOpposite());
                int comparator = comparatorOn(face);
                int side = face.ordinal();
                changed |= weak != previousBridgeWeak[side] || comparator != previousBridgeComparator[side];
                previousBridgeWeak[side] = weak;
                previousBridgeComparator[side] = comparator;
            }
        } else {
            int incoming = ExtenderSignalAccess.redstoneIncoming(host, front);
            int comparator = ExtenderSignalAccess.comparatorIncoming(host, front);
            int other = 0;
            for (Direction side : Direction.values()) {
                if (side != front) other = Math.max(other, ExtenderSignalAccess.redstoneIncoming(host, side));
            }
            var next = new ExtenderRedstoneState(incoming, other, comparator);
            changed = !next.equals(signals);
            signals = next;
        }
        if (changed && host.getLevel() instanceof ServerLevel level) {
            level.updateNeighborsAt(host.getBlockPos(), host.getBlockState().getBlock());
            level.updateNeighbourForOutputSignal(host.getBlockPos(), host.getBlockState().getBlock());
        }
    }

    public Direction front() {
        return front;
    }

    public Direction second() {
        return second;
    }

    /**
     * Sets the front facing. The second facing is preserved; unlike the sensor panel
     * this legacy double-facing block allows front and second to be equal and does not
     * force a reset.
     *
     * @return true when the facing changed
     */
    public boolean setFront(Direction newFront) {
        Objects.requireNonNull(newFront, "front");
        if (newFront == front) {
            return false;
        }
        this.front = newFront;
        onFacingsChanged();
        return true;
    }

    /**
     * Sets the second facing explicitly. Any non-null value that differs from the
     * current second is accepted; equality with the front facing is permitted.
     *
     * @return true when the facing changed
     */
    public boolean setSecond(Direction newSecond) {
        Objects.requireNonNull(newSecond, "second");
        if (newSecond == second) {
            return false;
        }
        this.second = newSecond;
        onFacingsChanged();
        return true;
    }

    /**
     * Notifies the host that the relay facings changed: marks the BE dirty and, on the
     * server, invalidates the block capabilities and re-sends the block/neighbors so
     * observers refresh. Never invoked by {@link #load(CompoundTag)}; client sync uses
     * the silent atomic load path instead.
     */
    private void onFacingsChanged() {
        host.setChanged();
        if (host.getLevel() instanceof ServerLevel level) {
            BlockPos pos = host.getBlockPos();
            level.invalidateCapabilities(pos);
            level.sendBlockUpdated(pos, host.getBlockState(), host.getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(pos, host.getBlockState().getBlock());
        }
    }

    /**
     * Inventory handler relayed through the extender/bridge, or {@code null} when this
     * profile has no inventory half.
     *
     * <p>For a bridge a null access returns {@code null}. For a legacy extender a null
     * access is forwarded unchanged to the resolver, which maps it to the front side;
     * this keeps the facade from freezing an obsolete front across rotation.</p>
     */
    public IItemHandler items(Direction access) {
        if (!profile.inventory) {
            return null;
        }
        if (profile.bridge && access == null) {
            return null;
        }
        return itemFacades[index(access)];
    }

    /**
     * Fluid handler relayed through the extender/bridge, or {@code null} when this
     * profile has no fluid half.
     *
     * <p>For a bridge a null access returns {@code null}. For a legacy extender a null
     * access is forwarded unchanged to the resolver, which maps it to the front side.</p>
     */
    public IFluidHandler fluids(Direction access) {
        if (!profile.fluid) {
            return null;
        }
        if (profile.bridge && access == null) {
            return null;
        }
        return fluidFacades[index(access)];
    }

    private static int index(Direction access) {
        return access == null ? 6 : access.ordinal();
    }

    private IItemHandler[] buildItemFacades() {
        IItemHandler[] handlers = new IItemHandler[7];
        if (profile.inventory) {
            for (int i = 0; i < 6; i++) {
                handlers[i] = new RelayedItemHandler(Direction.values()[i]);
            }
            handlers[6] = new RelayedItemHandler(null);
        }
        return handlers;
    }

    private IFluidHandler[] buildFluidFacades() {
        IFluidHandler[] handlers = new IFluidHandler[7];
        if (profile.fluid) {
            for (int i = 0; i < 6; i++) {
                handlers[i] = new RelayedFluidHandler(Direction.values()[i]);
            }
            handlers[6] = new RelayedFluidHandler(null);
        }
        return handlers;
    }

    private IItemHandler resolveItems(Direction access) {
        return profile.bridge
            ? ExtenderTargetResolver.bridgeItems(host, access)
            : ExtenderTargetResolver.items(host, front, second, access);
    }

    private IFluidHandler resolveFluids(Direction access) {
        return profile.bridge
            ? ExtenderTargetResolver.bridgeFluids(host, access)
            : ExtenderTargetResolver.fluids(host, front, second, access);
    }

    /**
     * Saves the versioned double-facing state. Schema 1 stores both facings by name.
     */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_SCHEMA, SCHEMA_VERSION);
        tag.putString(TAG_FRONT, front.getName());
        tag.putString(TAG_SECOND, second.getName());
        return tag;
    }

    /**
     * Loads versioned double-facing state. A malformed or unsupported payload throws
     * {@link IllegalArgumentException} and leaves this runtime unchanged (the whole
     * payload is validated into locals before any mutation). Equal facings are valid.
     */
    public void load(CompoundTag tag) {
        Objects.requireNonNull(tag, "tag");
        if (!tag.contains(TAG_SCHEMA, CompoundTag.TAG_INT)) {
            throw new IllegalArgumentException("Missing schema_version");
        }
        if (tag.getInt(TAG_SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported schema_version: " + tag.getInt(TAG_SCHEMA));
        }
        if (!tag.contains(TAG_FRONT, CompoundTag.TAG_STRING)) {
            throw new IllegalArgumentException("Missing front");
        }
        if (!tag.contains(TAG_SECOND, CompoundTag.TAG_STRING)) {
            throw new IllegalArgumentException("Missing second");
        }
        Direction parsedFront = Direction.byName(tag.getString(TAG_FRONT));
        if (parsedFront == null) {
            throw new IllegalArgumentException("Invalid front: " + tag.getString(TAG_FRONT));
        }
        Direction parsedSecond = Direction.byName(tag.getString(TAG_SECOND));
        if (parsedSecond == null) {
            throw new IllegalArgumentException("Invalid second: " + tag.getString(TAG_SECOND));
        }
        // Commit only after the whole payload validated.
        this.front = parsedFront;
        this.second = parsedSecond;
    }

    /** Stable per-side item facade; endpoint resolved afresh per operation. */
    private final class RelayedItemHandler implements IItemHandler {
        private final Direction access;

        RelayedItemHandler(Direction access) {
            this.access = access;
        }

        private IItemHandler endpoint() {
            return resolveItems(access);
        }

        @Override
        public int getSlots() {
            IItemHandler target = endpoint();
            return target == null ? 0 : target.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            IItemHandler target = endpoint();
            if (target == null || slot < 0 || slot >= target.getSlots()) {
                return ItemStack.EMPTY;
            }
            return target.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler target = endpoint();
            if (target == null || slot < 0 || slot >= target.getSlots()) {
                return stack;
            }
            return target.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler target = endpoint();
            if (target == null || slot < 0 || slot >= target.getSlots() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            return target.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            IItemHandler target = endpoint();
            if (target == null || slot < 0 || slot >= target.getSlots()) {
                return 0;
            }
            return target.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler target = endpoint();
            if (target == null || slot < 0 || slot >= target.getSlots()) {
                return false;
            }
            return target.isItemValid(slot, stack);
        }
    }

    /** Stable per-side fluid facade; endpoint resolved afresh per operation. */
    private final class RelayedFluidHandler implements IFluidHandler {
        private final Direction access;

        RelayedFluidHandler(Direction access) {
            this.access = access;
        }

        private IFluidHandler endpoint() {
            return resolveFluids(access);
        }

        @Override
        public int getTanks() {
            IFluidHandler target = endpoint();
            return target == null ? 0 : target.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            IFluidHandler target = endpoint();
            if (target == null || tank < 0 || tank >= target.getTanks()) {
                return FluidStack.EMPTY;
            }
            return target.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            IFluidHandler target = endpoint();
            if (target == null || tank < 0 || tank >= target.getTanks()) {
                return 0;
            }
            return target.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            IFluidHandler target = endpoint();
            if (target == null || tank < 0 || tank >= target.getTanks()) {
                return false;
            }
            return target.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            IFluidHandler target = endpoint();
            if (target == null) {
                return 0;
            }
            return target.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            IFluidHandler target = endpoint();
            if (target == null) {
                return FluidStack.EMPTY;
            }
            return target.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            IFluidHandler target = endpoint();
            if (target == null || maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            return target.drain(maxDrain, action);
        }
    }

    /** Exact profile matched on legacy id and legacy class. No fallback. */
    public enum Profile {
        EXTENDER_INVENTORY(30000, "MultiTileEntityExtender", true, false, false, false, false),
        EXTENDER_FLUID(30001, "MultiTileEntityExtender", false, true, false, false, false),
        EXTENDER_BOTH(30002, "MultiTileEntityExtender", true, true, false, false, false),
        EXTENDER_UNIVERSAL(30255, "MultiTileEntityExtenderController", true, true, false, true, true),
        BRIDGE_INVENTORY(30500, "MultiTileEntityBridge", true, false, true, false, false),
        BRIDGE_FLUID(30501, "MultiTileEntityBridge", false, true, true, false, false),
        BRIDGE_BOTH(30502, "MultiTileEntityBridge", true, true, true, false, false),
        BRIDGE_UNIVERSAL(30755, "MultiTileEntityBridgeController", true, true, true, true, true);

        private final int legacyId;
        private final String legacyClass;
        public final boolean inventory;
        public final boolean fluid;
        public final boolean bridge;
        public final boolean control;
        public final boolean redstone;

        Profile(int legacyId, String legacyClass, boolean inventory, boolean fluid,
                boolean bridge, boolean control, boolean redstone) {
            this.legacyId = legacyId;
            this.legacyClass = legacyClass;
            this.inventory = inventory;
            this.fluid = fluid;
            this.bridge = bridge;
            this.control = control;
            this.redstone = redstone;
        }

        public int legacyId() {
            return legacyId;
        }

        public String legacyClass() {
            return legacyClass;
        }

        /** Exact-match lookup by primitive legacy id and class, mirroring {@link #of}. */
        public static Profile lookup(int legacyId, String legacyClass) {
            if (legacyClass == null) {
                return null;
            }
            for (Profile profile : values()) {
                if (profile.legacyId == legacyId && profile.legacyClass.equals(legacyClass)) {
                    return profile;
                }
            }
            return null;
        }

        static Profile of(MachineCatalogEntry entry) {
            if (entry == null) {
                return null;
            }
            return lookup(entry.legacyId(), entry.legacyClass());
        }
    }
}
