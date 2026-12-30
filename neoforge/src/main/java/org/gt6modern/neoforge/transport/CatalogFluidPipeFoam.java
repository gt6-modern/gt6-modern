// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.transport.ConstructionFoamState;
import org.gt6modern.core.transport.TransportKind;

/** Separate coating envelope: malformed foam never replaces or clears the pipe's fluid payload. */
public final class CatalogFluidPipeFoam {
    public static final String KEY = "gt6modern_fluid_pipe_foam";
    private final CatalogTransportBlockEntity host;
    private ConstructionFoamState state = ConstructionFoamState.BARE;
    private Tag unreadable;
    private long lastTick = Long.MIN_VALUE;
    private long loadedTicks;

    CatalogFluidPipeFoam(CatalogTransportBlockEntity host) { this.host = host; }
    public ConstructionFoamState state() { return state; }
    public boolean readable() { return unreadable == null; }
    public boolean allows(Player player) { return readable() && state.allows(player == null ? null : player.getUUID()); }

    private boolean mutable() {
        return readable() && host.getLevel() != null && !host.getLevel().isClientSide && !host.isRemoved()
            && host.getLevel().getBlockEntity(host.getBlockPos()) == host;
    }

    public boolean apply(int color, boolean owned, Player player) {
        return mutable() && change(state.apply(host.definition().diameterPixels(), color, owned,
            player == null ? null : player.getUUID()));
    }
    public boolean dry() { return mutable() && change(state.dry()); }
    public boolean remove(Player player) {
        return mutable() && change(state.remove(player == null ? null : player.getUUID()));
    }
    public void tick() {
        var level = host.getLevel();
        if (level != null) tick(level.getGameTime(), bound -> level.random.nextInt(bound));
    }
    /** Narrow clock/RNG seam; production uses the host level's game time and random source. */
    void tick(long time, java.util.function.IntUnaryOperator random) {
        if (!mutable()) return;
        if (time == lastTick) return;
        lastTick = time;
        if (loadedTicks < 100) loadedTicks++;
        if (state.foamed() && !state.dried() && loadedTicks >= 100)
            change(state.tick(loadedTicks, random.applyAsInt(5900)));
    }
    private boolean change(ConstructionFoamState next) {
        if (state.equals(next)) return false;
        boolean supportChanged = state.dried() != next.dried();
        state = next; notifyChange(supportChanged); return true;
    }
    private void notifyChange(boolean supportChanged) {
        host.setChanged();
        var level = host.getLevel();
        if (level != null) {
            host.requestModelDataUpdate();
            level.getChunkSource().getLightEngine().checkBlock(host.getBlockPos());
            level.sendBlockUpdated(host.getBlockPos(), host.getBlockState(), host.getBlockState(), Block.UPDATE_CLIENTS);
            if (supportChanged && !level.isClientSide) {
                host.getBlockState().updateNeighbourShapes(level, host.getBlockPos(), Block.UPDATE_ALL);
                level.updateNeighborsAt(host.getBlockPos(), host.getBlockState().getBlock());
            }
        }
    }

    public Tag save() { return unreadable == null ? encode(state, true) : unreadable.copy(); }
    public void load(Tag tag) {
        if (tag == null) { state = ConstructionFoamState.BARE; unreadable = null; return; }
        try {
            ConstructionFoamState decoded = decode(tag);
            if (decoded.foamed() && host.definition().diameterPixels() >= 16)
                throw new IllegalArgumentException("Full-diameter pipe cannot carry foam");
            state = decoded; unreadable = null;
        } catch (IllegalArgumentException invalid) {
            unreadable = tag.copy(); // Only this envelope is opaque; never touch fluid storage.
        }
    }
    public void place(ItemStack stack, Player player) {
        if (!mutable()) return;
        boolean wasDry = state.dried();
        load(itemTag(stack));
        if (readable()) state = state.placedBy(player == null ? null : player.getUUID());
        notifyChange(wasDry != state.dried());
    }
    public void writeItem(ItemStack stack) {
        CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (unreadable != null) custom.put(KEY, unreadable.copy());
        else if (state.foamed()) custom.put(KEY, encode(state, false));
        else custom.remove(KEY);
        if (custom.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
    }
    public static ConstructionFoamState itemState(ItemStack stack) {
        Tag tag = itemTag(stack);
        if (tag == null) return ConstructionFoamState.BARE;
        try { return decode(tag); } catch (IllegalArgumentException invalid) { return ConstructionFoamState.BARE; }
    }
    public static boolean validItem(ItemStack stack, org.gt6modern.core.transport.TransportCatalogEntry definition) {
        Tag tag = itemTag(stack);
        if (tag == null) return true;
        try {
            var decoded = decode(tag);
            return definition.kind() == TransportKind.FLUID_PIPE && (!decoded.foamed() || definition.diameterPixels() < 16);
        } catch (IllegalArgumentException invalid) { return false; }
    }
    private static Tag itemTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().get(KEY);
    }
    public static CompoundTag encode(ConstructionFoamState state, boolean includeOwner) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", 1); tag.putBoolean("foamed", state.foamed()); tag.putBoolean("dried", state.dried());
        tag.putBoolean("owned", state.owned()); tag.putInt("color", state.color());
        if (includeOwner && state.owner() != null) tag.putUUID("owner", state.owner());
        return tag;
    }
    public static ConstructionFoamState decode(Tag raw) {
        if (!(raw instanceof CompoundTag tag) || !tag.contains("schema", Tag.TAG_INT) || tag.getInt("schema") != 1
                || !tag.contains("color", Tag.TAG_INT)) throw new IllegalArgumentException("Unsupported foam envelope");
        for (String key : new String[]{"foamed", "dried", "owned"})
            if (!tag.contains(key, Tag.TAG_BYTE) || tag.getByte(key) < 0 || tag.getByte(key) > 1)
                throw new IllegalArgumentException("Invalid foam flag");
        if (tag.contains("owner") && !tag.hasUUID("owner")) throw new IllegalArgumentException("Invalid foam owner");
        return new ConstructionFoamState(tag.getBoolean("foamed"), tag.getBoolean("dried"), tag.getBoolean("owned"),
            tag.getInt("color"), tag.hasUUID("owner") ? tag.getUUID("owner") : null);
    }
}
