// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.CatalogSteamEngine;
import org.gt6modern.core.machine.EnergyMachineSnapshot;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Real platform transfer adapter for the distinct catalog piston engines. */
final class CatalogSteamEngineRuntime {
    private static final String LEGACY = "legacy_steam_native_buffer";
    private static final Set<String> STATE_KEYS = Set.of("version", "legacy_id", "steam_mb", "stored_ku",
        "state", "piston", "active", "stopped", "emitted", LEGACY);
    private final MachineBlockEntity host;
    private final CatalogSteamEngine engine;
    private CompoundTag legacyNativeBuffer;

    record Restored(CatalogSteamEngine.Snapshot snapshot, CompoundTag legacyNativeBuffer) {}

    CatalogSteamEngineRuntime(MachineBlockEntity host) {
        this.host = host;
        engine = new CatalogSteamEngine(CatalogSteamEngine.Definition.from(host.entry()));
    }

    CatalogSteamEngine.Snapshot snapshot() { return engine.snapshot(); }

    boolean live() {
        Level level = host.getLevel();
        return level != null && !level.isClientSide && !host.isRemoved() && !host.hasUnreadableSurvivalSteamState()
            && level.hasChunkAt(host.getBlockPos()) && level.getBlockEntity(host.getBlockPos()) == host;
    }

    EnergyMachineSnapshot energyState() {
        var def = engine.definition();
        return new EnergyMachineSnapshot(StarterEnergyTypes.KINETIC_PUSH, StarterEnergyTypes.KINETIC_PUSH,
            engine.storedKu(), def.energyCapacity(), 0, def.efficiencyBasisPoints(), 0, 0, 0, 1);
    }

    IFluidHandler fluids(Direction side) {
        if (!live() || side != host.facing().getOpposite() || engine.stopped()) return null;
        return new IFluidHandler() {
            private boolean open() {
                return live() && !engine.stopped() && host.facing().getOpposite() == side
                    && host.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsFluidFill();
            }
            private void checkTank(int tank) {
                if (tank != 0) throw new IndexOutOfBoundsException(tank);
            }
            @Override public int getTanks() { return 1; }
            @Override public FluidStack getFluidInTank(int tank) {
                checkTank(tank);
                return engine.steamMb() == 0 ? FluidStack.EMPTY
                    : new FluidStack(Gt6Fluids.STEAM.get(), Math.toIntExact(engine.steamMb()));
            }
            @Override public int getTankCapacity(int tank) {
                checkTank(tank); return Math.toIntExact(engine.definition().steamCapacity());
            }
            @Override public boolean isFluidValid(int tank, FluidStack stack) {
                checkTank(tank); return open() && !stack.isEmpty() && stack.is(Gt6Fluids.STEAM.get())
                    && host.attachments().allowsFluidFill(AttachmentDirections.attachmentSide(side), stack);
            }
            @Override public int fill(FluidStack stack, FluidAction action) {
                if (!isFluidValid(0, stack)) return 0;
                int accepted = Math.toIntExact(engine.fillSteam(stack.getAmount(), action.simulate()));
                if (accepted > 0 && action.execute()) host.setChanged();
                return accepted;
            }
            @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
            @Override public FluidStack drain(FluidStack request, FluidAction action) { return FluidStack.EMPTY; }
        };
    }

    long tick(Level level, long localTimer) {
        if (!live()) return 0;
        var before = engine.snapshot();
        var result = engine.tick(localTimer, level.getGameTime() % 20 == 0);
        Direction front = host.facing();
        long remaining = result.condensateMb();
        // Legacy FACING_SIDES uses the four orthogonal directions in ordinal order.
        for (var side : Direction.values()) {
            if (remaining == 0) break;
            if (side.getAxis() == front.getAxis()) continue;
            var sourceSide = AttachmentDirections.attachmentSide(side);
            int offered = Math.toIntExact(remaining);
            var condensate = new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), offered);
            if (!host.attachments().accessPolicy(sourceSide).allowsConnection()
                || !host.attachments().allowsFluidDrain(sourceSide, condensate)) continue;
            var neighbor = host.getBlockPos().relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            var receiver = level.getCapability(Capabilities.FluidHandler.BLOCK, neighbor, side.getOpposite());
            if (receiver != null) {
                int taken = receiver.fill(condensate, IFluidHandler.FluidAction.EXECUTE);
                remaining -= Math.max(0, Math.min(offered, taken));
            }
        }
        // No stored condensate and no retry: the source discards the unaccepted remainder.
        boolean accepted = false;
        long offer = result.signedOfferKu();
        if (offer != 0 && host.attachments().accessPolicy(AttachmentDirections.attachmentSide(front)).allowsConnection()) {
            var neighbor = host.getBlockPos().relative(front);
            if (level.hasChunkAt(neighbor)) {
                var receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, neighbor, front.getOpposite());
                if (receiver != null && receiver.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH)) {
                    accepted = receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, offer, 1), false)
                        .acceptedPackets() > 0;
                }
            }
        }
        engine.recordDelivery(accepted);
        if (!before.equals(engine.snapshot())) host.setChanged();
        if (before.stopped() != engine.stopped()) level.invalidateCapabilities(host.getBlockPos());
        return accepted ? Math.abs(offer) : 0;
    }

    ItemInteractionResult useSoftHammer(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!ToolItemStateAdapter.supportsAction(held, "softhammer")) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Level level = host.getLevel();
        if (level == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!live() || player.isSpectator() || !player.mayBuild() || player.level() != level
            || !level.mayInteract(player, host.getBlockPos())
            || !player.mayUseItemAt(host.getBlockPos(), hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        var before = engine.snapshot();
        var original = held.copy();
        var paid = ToolItemStateAdapter.prepareUse(held, "softhammer", 10000, level.random);
        if (paid.isEmpty() || !before.equals(engine.snapshot()) || player.getItemInHand(hand) != held
            || !ItemStack.matches(original, held)) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(held, paid.orElseThrow());
        player.getInventory().setChanged();
        engine.setStopped(!engine.stopped());
        host.setChanged();
        level.invalidateCapabilities(host.getBlockPos());
        return ItemInteractionResult.SUCCESS;
    }

    CompoundTag save() {
        var snapshot = engine.snapshot();
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", snapshot.version());
        tag.putInt("legacy_id", snapshot.legacyId());
        tag.putLong("steam_mb", snapshot.steamMb());
        tag.putLong("stored_ku", snapshot.storedKu());
        tag.putInt("state", snapshot.state());
        tag.putInt("piston", snapshot.piston());
        tag.putBoolean("active", snapshot.active());
        tag.putBoolean("stopped", snapshot.stopped());
        tag.putBoolean("emitted", snapshot.emitted());
        if (legacyNativeBuffer != null) tag.put(LEGACY, legacyNativeBuffer.copy());
        return tag;
    }

    Restored readOld(CompoundTag old) {
        validateOld(old);
        return new Restored(new CatalogSteamEngine(engine.definition()).snapshot(), old.copy());
    }

    Restored read(CompoundTag tag) {
        if (!STATE_KEYS.containsAll(tag.getAllKeys())) throw new IllegalArgumentException("Unknown steam fields");
        for (String key : new String[]{"version","legacy_id","state","piston"}) require(tag, key, Tag.TAG_INT);
        for (String key : new String[]{"steam_mb","stored_ku"}) require(tag, key, Tag.TAG_LONG);
        for (String key : new String[]{"active","stopped","emitted"}) {
            require(tag, key, Tag.TAG_BYTE);
            if (tag.getByte(key) < 0 || tag.getByte(key) > 1) throw new IllegalArgumentException("Not boolean: " + key);
        }
        var snapshot = new CatalogSteamEngine.Snapshot(tag.getInt("version"), tag.getInt("legacy_id"),
            tag.getLong("steam_mb"), tag.getLong("stored_ku"), tag.getInt("state"), tag.getInt("piston"),
            tag.getBoolean("active"), tag.getBoolean("stopped"), tag.getBoolean("emitted"));
        new CatalogSteamEngine(engine.definition()).restore(snapshot);
        CompoundTag legacy = null;
        if (tag.contains(LEGACY)) {
            require(tag, LEGACY, Tag.TAG_COMPOUND);
            legacy = tag.getCompound(LEGACY).copy();
            validateOld(legacy);
        }
        return new Restored(snapshot, legacy);
    }

    private void validateOld(CompoundTag old) {
        var decoded = PacketEnergyNbt.read(old);
        if (decoded.schemaVersion() != PacketEnergySnapshot.CURRENT_SCHEMA_VERSION
            || !decoded.energyType().equals(StarterEnergyTypes.KINETIC_PUSH)
            || decoded.storedUnits() > engine.definition().energyCapacity()
            || !Set.of("schema_version","energy_type","stored_units","last_sign").equals(old.getAllKeys())) {
            throw new IllegalArgumentException("Invalid historical native steam buffer");
        }
    }

    void restore(Restored state) {
        engine.restore(state.snapshot());
        legacyNativeBuffer = state.legacyNativeBuffer() == null ? null : state.legacyNativeBuffer().copy();
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("Missing catalog steam field " + key);
    }
}
