// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.energy.RotationalAxleState;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.SteamTurbineBlockEntity;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.neoforge.machine.HandCrankBlockEntity;
import org.gt6modern.neoforge.machine.SensorPanelInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Real straight RU routing. Connection masks are configured state, never an automatic six-way graph. */
public final class CatalogAxleRuntime {
    private final CatalogTransportBlockEntity owner;
    private final RotationalAxleState state;
    private int connections;
    private int publishedRotation;

    CatalogAxleRuntime(CatalogTransportBlockEntity owner) {
        this.owner = owner;
        state = new RotationalAxleState(owner.definition().maximumPacketSize(), owner.definition().bandwidth());
        int mask = 0;
        for (Direction face : Direction.values())
            if (owner.getBlockState().getValue(TransportConnectionGeometry.property(face))) mask |= bit(face);
        // Old catalog shells could auto-connect perpendicular faces; they never carried real RU.
        connections = straight(mask) ? mask : 0;
    }

    public SensorReading reading() { return new SensorReading(state.transferredLast(), state.maximumUnits()); }
    public int rotation() { return state.rotation(); }
    public int connections() { return connections; }
    public boolean connected(Direction side) { return side != null && (connections & bit(side)) != 0; }
    public boolean allows(Direction side) {
        return connected(side) && !owner.hasUnreadableAxleState() && !owner.hasUnreadableRetrieverSnapshot()
            && owner.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection();
    }
    private boolean live() { return current(owner.getLevel(), owner.getBlockPos()) == owner && !owner.isRemoved(); }

    public Gt6EnergyHandler handler(Direction side) {
        if (side == null) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.KINETIC_ROTATION; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                if (packet == null || !energyType().equals(packet.energyType()) || !live()
                        || owner.getLevel().isClientSide || !allows(side)) return new EnergyReception(0, 0, false);
                // Pinned doEnergyInjection probes acceptance, not downstream work or overload.
                long accepted = simulate ? packet.packetCount() : route(side, packet);
                return new EnergyReception(accepted, 0, state.broken());
            }
        };
    }

    private long route(Direction entry, EnergyPacket packet) {
        List<CatalogAxleRuntime> path = new ArrayList<>();
        CatalogAxleRuntime node = this;
        long accepted = 0;
        while (node != null && node.live() && node.allows(entry) && node.state.ready()) {
            path.add(node);
            node.state.rotate(packet.signedSize(), entry.getAxisDirection() == Direction.AxisDirection.POSITIVE);
            if (node.state.spinningUp()) { accepted = packet.packetCount(); break; }
            Direction exit = entry.getOpposite();
            if (!node.allows(exit)) break;
            Level level = node.owner.getLevel();
            BlockPos pos = node.owner.getBlockPos();
            BlockPos nextPos = pos.relative(exit);
            // Entry stays fixed: every step advances on one axis, so no visited set is needed.
            // Reject integer wraparound as well, without allocating per-segment hash entries.
            if ((long) nextPos.getX() - pos.getX() != exit.getStepX()
                    || (long) nextPos.getY() - pos.getY() != exit.getStepY()
                    || (long) nextPos.getZ() - pos.getZ() != exit.getStepZ()) break;
            BlockEntity next = current(level, nextPos);
            if (next instanceof CatalogTransportBlockEntity transport) {
                node = transport.axleRuntime();
                continue;
            }
            Gt6EnergyHandler endpoint = endpoint(level, nextPos, entry);
            if (endpoint != null) {
                accepted = endpoint.receive(packet, false).acceptedPackets();
                if (accepted < 0 || accepted > packet.packetCount())
                    throw new IllegalStateException("RU endpoint returned an invalid whole-packet count");
            }
            break;
        }
        // Match source recursive unwind: an overloaded downstream axle consumes the original offer.
        for (int i = path.size() - 1; i >= 0; i--) {
            CatalogAxleRuntime axle = path.get(i);
            accepted = axle.state.account(packet.signedSize(), packet.packetCount(), accepted);
            axle.owner.setChanged();
            if (axle.state.broken()) axle.popOff();
        }
        return accepted;
    }

    public void tick() {
        if (!live() || owner.getLevel().isClientSide || owner.hasUnreadableAxleState()) return;
        state.tick();
        if (publishedRotation != state.rotation()) { publishedRotation = state.rotation(); changed(); }
    }

    private void popOff() {
        if (!live()) return;
        Level level = owner.getLevel();
        level.playSound(null, owner.getBlockPos(), net.minecraft.sounds.SoundEvents.ITEM_BREAK,
            net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        level.destroyBlock(owner.getBlockPos(), true);
    }

    /** Existing transport geometry is the projection; no global blockstate/datagen expansion. */
    public void projectConnections() {
        if (!live() || owner.getLevel().isClientSide) return;
        BlockState old = owner.getBlockState(), next = old;
        for (Direction face : Direction.values()) next = TransportConnectionGeometry.withConnection(next, face, connected(face));
        if (!next.equals(old)) owner.getLevel().setBlock(owner.getBlockPos(), next, Block.UPDATE_CLIENTS);
    }

    private void changed() {
        owner.setChanged();
        if (!live() || owner.getLevel().isClientSide) return;
        projectConnections();
        owner.getLevel().sendBlockUpdated(owner.getBlockPos(), owner.getBlockState(), owner.getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void placed(Player player, ItemStack stack) {
        if (!live() || owner.getLevel().isClientSide) return;
        // Placement geometry carries intent only. Start disconnected and commit only validated faces.
        // Saved masks are restored through load(), which does not invoke this placement callback.
        int requested = connections;
        connections = 0;
        projectConnections();
        for (Direction face : Direction.values()) if ((requested & bit(face)) != 0 && playerMayChange(player, stack, face, true))
            setConnection(face, true, true);
        for (Direction face : Direction.values()) {
            BlockEntity other = current(owner.getLevel(), owner.getBlockPos().relative(face));
            if (other instanceof CatalogTransportBlockEntity transport && transport.axleRuntime() != null
                    && transport.axleRuntime().connected(face.getOpposite())
                    && playerMayChange(player, stack, face, true)) setConnection(face, true, true);
        }
        changed();
    }

    private boolean permitsChange(Direction face) {
        if (!live() || owner.hasUnreadableAxleState() || owner.hasUnreadableRetrieverSnapshot()) return false;
        if (!owner.attachments().accessPolicy(AttachmentDirections.attachmentSide(face)).allowsConnection()) return false;
        Level level = owner.getLevel();
        BlockPos target = owner.getBlockPos().relative(face);
        var chunk = CatalogItemPipeRuntime.loadedChunk(level, target);
        if (chunk == null) return false;
        BlockEntity other = current(level, target);
        if (other instanceof CatalogTransportBlockEntity transport
                && (transport.hasUnreadableAxleState() || transport.hasUnreadableRetrieverSnapshot())) return false;
        return !(other instanceof SideAttachmentHost host)
            || host.attachments().accessPolicy(AttachmentDirections.attachmentSide(face.getOpposite())).allowsConnection();
    }

    private boolean canConnect(Direction face) {
        if (!permitsChange(face)) return false;
        Level level = owner.getLevel(); BlockPos target = owner.getBlockPos().relative(face);
        var chunk = CatalogItemPipeRuntime.loadedChunk(level, target);
        BlockEntity other = current(level, target);
        if (other instanceof CatalogTransportBlockEntity transport) return transport.axleRuntime() != null;
        if (other instanceof HandCrankBlockEntity crank)
            return crank.getBlockState().getValue(HandCrankBlock.FACING) == face.getOpposite();
        if (other instanceof EnergyConverterBlockEntity converter
                && converter.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, face.getOpposite())) return true;
        if (other instanceof org.gt6modern.neoforge.machine.LiquidMotorBlockEntity motor
                && motor.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, face.getOpposite())) return true;
        if (other instanceof SteamTurbineBlockEntity turbine
                && turbine.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, face.getOpposite())) return true;
        return chunk.getBlockState(target).isAir() || !chunk.getFluidState(target).isEmpty()
            || endpoint(level, target, face.getOpposite()) != null;
    }

    /** Permission preflight includes both endpoints of every connection that would be removed. */
    private boolean canChange(Direction face, boolean connect) {
        if (!permitsChange(face) || connect && !canConnect(face)) return false;
        if (connect) for (Direction old : Direction.values())
            if (old.getAxis() != face.getAxis() && connected(old) && !permitsChange(old)) return false;
        BlockEntity next = current(owner.getLevel(), owner.getBlockPos().relative(face));
        if (connect && next instanceof CatalogTransportBlockEntity transport && transport.axleRuntime() != null) {
            var peer = transport.axleRuntime();
            if (peer.owner.hasUnreadableAxleState()) return false;
            for (Direction old : Direction.values())
                if (old.getAxis() != face.getAxis() && peer.connected(old) && !peer.permitsChange(old)) return false;
        }
        return true;
    }

    public boolean setConnection(Direction face, boolean connect, boolean notify) {
        if (!canChange(face, connect)) return false;
        if (connect) for (Direction old : Direction.values())
            if (old.getAxis() != face.getAxis() && connected(old)) setConnection(old, false, true);
        connections = connect ? connections | bit(face) : connections & ~bit(face);
        changed();
        if (notify) {
            BlockEntity other = current(owner.getLevel(), owner.getBlockPos().relative(face));
            if (other instanceof CatalogTransportBlockEntity transport && transport.axleRuntime() != null)
                transport.axleRuntime().setConnection(face.getOpposite(), connect, false);
        }
        return true;
    }

    /** Authorize the owner, direct reciprocal peer, and every perpendicular peer being disconnected. */
    private boolean playerMayChange(Player player, ItemStack tool, Direction face, boolean connect) {
        Level level = owner.getLevel();
        if (player == null || !live() || player.level() != level || player.isSpectator() || !player.mayBuild()
                || !level.mayInteract(player, owner.getBlockPos())
                || !player.mayUseItemAt(owner.getBlockPos(), face, tool)) return false;
        // The selected face is always checked, including a currently disconnected peer.
        for (Direction changed : Direction.values()) {
            if (changed != face && (!connect || !connected(changed) || changed.getAxis() == face.getAxis())) continue;
            BlockPos neighbor = owner.getBlockPos().relative(changed);
            if (!level.mayInteract(player, neighbor) || !player.mayUseItemAt(neighbor, changed.getOpposite(), tool))
                return false;
        }
        BlockEntity neighbor = current(level, owner.getBlockPos().relative(face));
        if (connect && neighbor instanceof CatalogTransportBlockEntity transport && transport.axleRuntime() != null)
            for (Direction old : Direction.values()) {
                if (!transport.axleRuntime().connected(old) || old.getAxis() == face.getAxis()) continue;
                BlockPos affected = transport.getBlockPos().relative(old);
                if (!level.mayInteract(player, affected) || !player.mayUseItemAt(affected, old.getOpposite(), tool))
                    return false;
            }
        return true;
    }

    public ItemInteractionResult useWrench(ItemStack tool, Player player, BlockHitResult hit) {
        if (!ToolItemStateAdapter.supportsAction(tool, "wrench")) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Level level = owner.getLevel();
        if (level != null && level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!live() || player.level() != level || player.isSpectator() || !player.mayBuild()
                || !hit.getBlockPos().equals(owner.getBlockPos()) || !level.mayInteract(player, owner.getBlockPos())
                || !player.mayUseItemAt(owner.getBlockPos(), hit.getDirection(), tool)
                || player.distanceToSqr(owner.getBlockPos().getCenter()) > 64) return ItemInteractionResult.FAIL;
        Direction face = SensorPanelInteractions.wrenchTarget(hit.getDirection(),
            hit.getLocation().x - owner.getBlockPos().getX(), hit.getLocation().y - owner.getBlockPos().getY(),
            hit.getLocation().z - owner.getBlockPos().getZ());
        if (face == null || !canChange(face, !connected(face))) return ItemInteractionResult.FAIL;
        if (!playerMayChange(player, tool, face, !connected(face))) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        var paid = ToolItemStateAdapter.prepareUse(tool, "wrench", 10_000, level.random);
        if (paid.isEmpty() || paid.get().damage() > paid.get().maximumDurability()) return ItemInteractionResult.FAIL;
        if (!setConnection(face, !connected(face), true)) return ItemInteractionResult.FAIL;
        ToolItemStateAdapter.write(tool, paid.get()); player.getInventory().setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", 1); tag.putInt("legacy_id", owner.definition().legacyId());
        tag.putInt("connections", connections); tag.putInt("rotation", state.rotation());
        return tag;
    }
    public void loadLegacy() { state.restoreRotation(0); }

    public void load(CompoundTag tag) {
        validate(tag, owner.definition().legacyId());
        connections = tag.getInt("connections"); state.restoreRotation(tag.getInt("rotation"));
    }
    static void validate(CompoundTag tag, int id) {
        for (String key : new String[]{"schema", "legacy_id", "connections", "rotation"})
            if (!tag.contains(key, Tag.TAG_INT)) throw new IllegalArgumentException("Missing axle field " + key);
        if (tag.getInt("schema") != 1 || tag.getInt("legacy_id") != id || !straight(tag.getInt("connections"))
                || tag.getInt("rotation") < 0 || tag.getInt("rotation") > 2)
            throw new IllegalArgumentException("Invalid axle state");
    }
    static boolean straight(int mask) {
        return mask >= 0 && mask < 64 && ((mask & ~3) == 0 || (mask & ~12) == 0 || (mask & ~48) == 0);
    }
    private static int bit(Direction face) { return 1 << face.ordinal(); }
    private static BlockEntity current(Level level, BlockPos pos) {
        if (level == null) return null;
        var chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (chunk == null) return null;
        var entity = chunk.getBlockEntities().get(pos);
        return entity == null || entity.isRemoved() ? null : entity;
    }
    private static Gt6EnergyHandler endpoint(Level level, BlockPos pos, Direction side) {
        var chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
        if (chunk == null) return null;
        BlockEntity entity = current(level, pos);
        if (entity == null || entity instanceof TransportNodeHost) return null;
        // Finite real consumers. Generic energy shells and forwarding portals are not proof of RU work.
        boolean real = entity instanceof org.gt6modern.neoforge.machine.CustomGearboxBlockEntity
            || entity instanceof EnergyConverterBlockEntity
            || entity instanceof org.gt6modern.neoforge.machine.RotationalPumpBlockEntity
            || entity instanceof org.gt6modern.neoforge.machine.MachineBlockEntity machine
                && machine.entry().family() == org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING
                && machine.basicProcessing() != null;
        if (!real) return null;
        if (entity instanceof SideAttachmentHost host
                && !host.attachments().accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection()) return null;
        Gt6EnergyHandler handler = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            pos, chunk.getBlockState(pos), entity, side);
        return handler != null && handler.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION) ? handler : null;
    }
}
