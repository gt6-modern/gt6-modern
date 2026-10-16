// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.control.AdvancedButtonState;

/** Passive button owner. It never participates in generic machine tick/energy/cover behavior. */
public final class AdvancedButtonRuntime {
    private final MachineBlockEntity host;
    private AdvancedButtonState state = new AdvancedButtonState();
    private Tag unreadable;
    private boolean inputDirty = true;
    public AdvancedButtonRuntime(MachineBlockEntity host) { this.host = host; }
    public static boolean handles(MachineCatalogEntry e) {
        return e != null && e.legacyId() == 32711 && e.legacyClass().equals("MultiTileEntityButtonAdvanced");
    }
    public AdvancedButtonState.Snapshot snapshot() { return state.snapshot(); }
    public boolean unreadable() { return unreadable != null; }
    public boolean live() {
        if (unreadable() || host.advancedButtonUnloaded() || host.isRemoved() || !(host.getLevel() instanceof ServerLevel level)) return false;
        var p = host.getBlockPos(); var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(p) == host;
    }
    public boolean canUse(Player p) {
        return live() && p != null && p.level() == host.getLevel() && !p.isSpectator() && p.mayBuild()
            && p.distanceToSqr(host.getBlockPos().getCenter()) <= 64
            && host.getLevel().mayInteract(p, host.getBlockPos());
    }
    public Direction facing() {
        return host.getBlockState().hasProperty(AdvancedButtonBlock.BUTTON_FACING)
            ? host.getBlockState().getValue(AdvancedButtonBlock.BUTTON_FACING) : Direction.NORTH;
    }
    public int weakSignal() { return unreadable() || host.getLevel() instanceof ServerLevel && !live() ? 0 : state.weakSignal(); }
    /** Raw Minecraft query direction, deliberately NOT physical-side converted. */
    public int strongSignal(Direction query) { return unreadable() || host.getLevel() instanceof ServerLevel && !live() ? 0 : state.strongSignal(query == facing()); }
    public void neighborChanged() { inputDirty = true; }
    public void tick() {
        if (!live()) return;
        int before = state.weakSignal(); boolean glow = state.glowing();
        boolean incoming = false;
        if (inputDirty && state.lampMode()) {
            var level = (ServerLevel) host.getLevel();
            var view = org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(level);
            for (Direction side : Direction.values()) {
                if (view.getSignal(host.getBlockPos().relative(side), side) > 0) { incoming = true; break; }
            }
        }
        var result = state.tick(inputDirty, incoming); inputDirty = false;
        if (result.changed()) host.setChanged();
        notifyChanges(before, glow);
        if (result.playReleaseSound()) clickSound();
    }
    public boolean press() {
        if (!live() || !state.activate(false)) return false;
        host.setChanged(); notifyAllChanges(); clickSound(); return true;
    }
    /** Source return contract: true even when lamp mode ignores the activation. */
    public boolean remoteActivate() {
        if (live() && state.activate(true)) { host.setChanged(); notifyAllChanges(); }
        return true;
    }
    public boolean tool(String action, boolean sneak) {
        if (!live()) return false;
        int old = state.weakSignal(); boolean glow = state.glowing();
        switch (action) {
            case "screwdriver" -> state.screwdriver(sneak);
            case "cutter" -> state.cutter(sneak);
            case "softhammer" -> state.softHammer(sneak);
            case "monkeywrench" -> state.monkeyWrench(sneak);
            case "chisel" -> state.chisel(sneak);
            default -> { return false; }
        }
        host.setChanged(); inputDirty = true; notifyChanges(old, glow);
        sync(); return true;
    }
    private void notifyChanges(int oldSignal, boolean oldGlow) {
        if (oldSignal != state.weakSignal()) neighbors();
        if (oldGlow != state.glowing()) sync();
    }
    private void notifyAllChanges() { neighbors(); sync(); }
    private void neighbors() {
        var level = host.getLevel(); var pos = host.getBlockPos(); var block = host.getBlockState().getBlock();
        level.updateNeighborsAt(pos, block);
        level.updateNeighborsAt(pos.relative(facing().getOpposite()), block);
        level.updateNeighbourForOutputSignal(pos, block);
    }
    private void sync() {
        host.getLevel().sendBlockUpdated(host.getBlockPos(), host.getBlockState(), host.getBlockState(), 2);
    }
    private void clickSound() {
        host.getLevel().playSound(null, host.getBlockPos(), SoundEvents.STONE_BUTTON_CLICK_ON,
            SoundSource.BLOCKS, 1, state.snapshot().active() ? 1.5F : 1.3F);
    }
    public Tag save() {
        if (unreadable != null) return unreadable.copy();
        CompoundTag data = new CompoundTag();
        data.putInt("schema_version", 1); data.putString("machine_id", host.entry().id().toString());
        data.put("advanced_button", AdvancedButtonCodec.save(state.snapshot(), facing()));
        return data;
    }
    public void load(Tag raw) {
        // Empty root on a newly placed BE is the only no-payload default path.
        if (raw == null) { if (unreadable == null) { state = new AdvancedButtonState(); inputDirty = true; } return; }
        if (raw instanceof CompoundTag root && root.getAllKeys().equals(java.util.Set.of("schema_version", "machine_id", "advanced_button"))
            && root.contains("schema_version", Tag.TAG_INT) && root.getInt("schema_version") == 1
            && root.getString("machine_id").equals(host.entry().id().toString())
            && root.contains("advanced_button", Tag.TAG_COMPOUND)) {
            var decoded = AdvancedButtonCodec.load(root.getCompound("advanced_button"));
            if (decoded.isPresent()) {
                state = decoded.get().state(); unreadable = null; inputDirty = true; return;
            }
        }
        unreadable = raw.copy();
    }
    public CompoundTag visual() {
        CompoundTag tag = new CompoundTag(); tag.putBoolean("unreadable", unreadable());
        if (!unreadable()) tag.put("state", AdvancedButtonCodec.save(state.snapshot(), facing()));
        return tag;
    }
    public void loadVisual(CompoundTag tag) {
        if (host.getLevel() == null || !host.getLevel().isClientSide) return;
        if (tag.getBoolean("unreadable")) { unreadable = new CompoundTag(); host.requestModelDataUpdate(); return; }
        AdvancedButtonCodec.load(tag.getCompound("state")).ifPresent(s -> { state = s.state(); unreadable = null; host.requestModelDataUpdate(); });
    }
    /** Item carries the whole opaque envelope, or just normal settings (never a pressed timer). */
    public Tag portable() {
        if (unreadable != null) return unreadable.copy();
        CompoundTag data = new CompoundTag(); data.putInt("schema_version", 1);
        data.putString("machine_id", host.entry().id().toString());
        data.put("advanced_button", AdvancedButtonCodec.save(state.itemSnapshot(), facing()));
        return data;
    }
}
