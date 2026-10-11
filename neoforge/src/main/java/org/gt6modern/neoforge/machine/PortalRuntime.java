// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalPairing;
import org.gt6modern.core.machine.portal.PortalRedstoneRelay;
import org.gt6modern.core.machine.portal.PortalSide;

/**
 * Server-side runtime for PORTAL-family catalog machines: activation, channel
 * registration and the sided relay to the paired portal's neighbour.
 *
 * <p>Legacy anchor: {@code MultiTileEntityMiniPortal} activates on a right
 * click with any diamond, registers itself in the class-static side lists and,
 * while paired, delegates every sided access ({@code getDelegateTileEntity})
 * to the target portal's neighbour on the opposite side — items, fluids and
 * GT energy "teleport" through the link without duplication (no buffer is
 * involved).</p>
 */
public final class PortalRuntime {

    private static final String CHANNEL_PREFIX = "MultiTileEntityMiniPortal";
    private static final String OVERWORLD = "minecraft:overworld";
    private static final AtomicLong NODE_IDS = new AtomicLong();

    private final String channel;
    private final Runnable changeListener;
    private boolean active;
    private boolean registered;
    private long nodeId = -1;

    public PortalRuntime(MachineCatalogEntry entry, Runnable changeListener) {
        this.channel = channelOf(entry);
        this.changeListener = changeListener;
    }

    /**
     * Channel identity from the catalog row. Legacy pairs portals of the same
     * class only, so the legacy class name minus the base prefix is the channel
     * ({@code MultiTileEntityMiniPortalTwilight} → {@code twilight}).
     */
    public static String channelOf(MachineCatalogEntry entry) {
        String legacyClass = entry.legacyClass();
        if (legacyClass.startsWith(CHANNEL_PREFIX) && legacyClass.length() > CHANNEL_PREFIX.length()) {
            return legacyClass.substring(CHANNEL_PREFIX.length()).toLowerCase(Locale.ROOT);
        }
        return "generic";
    }

    /** Legacy dimension check: world-side portals sit in the Overworld, the pair side elsewhere. */
    public static PortalSide sideOf(String dimension) {
        return OVERWORLD.equals(dimension) ? PortalSide.A : PortalSide.B;
    }

    public String channel() {
        return channel;
    }

    public boolean active() {
        return active;
    }

    /** Legacy {@code onBlockActivated2}: any diamond activates; callers consume the item. */
    public boolean activateByPlayer(boolean holdingDiamond) {
        if (active || !holdingDiamond) return false;
        active = true;
        changeListener.run();
        return true;
    }

    /** Server tick: (re-)registers the endpoint on the first tick, after activation and periodically. */
    public void tickServer(Level level, BlockPos pos, long serverTicks) {
        if (level == null || level.isClientSide) return;
        boolean shouldRegister = !registered || (active && (serverTicks == 1 || serverTicks % 100 == 5));
        if (!shouldRegister) return;
        register(level, pos);
    }

    private void register(Level level, BlockPos pos) {
        if (nodeId < 0) nodeId = NODE_IDS.incrementAndGet();
        registered = true;
        PortalRedstoneChannels.register(nodeId);
        PortalPairing pairing = PortalChannels.pairingFor(channel);
        pairing.register(endpoint(level, pos));
        if (active) changeListener.run();
    }

    private PortalEndpoint endpoint(Level level, BlockPos pos) {
        String dimension = level.dimension().location().toString();
        return new PortalEndpoint(nodeId, channel, sideOf(dimension), dimension,
                pos.getX(), pos.getY(), pos.getZ(), active);
    }

    /** Legacy {@code disableThisPortal}: unload/teardown drops the pairing. */
    public void unregister() {
        if (nodeId >= 0 && registered) {
            // Legacy disableThisPortal zeroes the paired portal's staged
            // arrays so its outputs drop on the partner's next commit instead
            // of decaying through the 20-tick debounce.
            long target = targetNodeId();
            if (target >= 0) {
                PortalRedstoneRelay partnerRelay = PortalRedstoneChannels.relay(target);
                if (partnerRelay != null) {
                    partnerRelay.stageFreshZero();
                }
            }
            PortalRedstoneChannels.unregister(nodeId);
            // Non-creating lookup: after a server-stop reset there is no pairing
            // left to unregister, and rebuilding an empty shell would be noise.
            PortalPairing pairing = PortalChannels.getExisting(channel);
            if (pairing != null) pairing.unregister(nodeId);
        }
        registered = false;
    }

    /** Whether this runtime currently holds a registry slot (lifecycle wiring). */
    boolean isRegistered() {
        return registered;
    }

    /** Test hook: mark the runtime as holding the given registry slot without a live level. */
    void registerForTest(long forcedNodeId) {
        this.nodeId = forcedNodeId;
        this.registered = true;
        PortalRedstoneChannels.register(forcedNodeId);
    }

    /**
     * Read-only identity accessor: the current registered pairing endpoint for
     * this runtime, or {@code null} when this runtime is not active/registered,
     * has no node id, or the non-creating channel lookup yields no active
     * endpoint. No registry mutation and no pair reciprocity check.
     */
    PortalEndpoint registeredEndpoint() {
        if (!active || !registered || nodeId < 0) return null;
        PortalPairing pairing = PortalChannels.getExisting(channel);
        if (pairing == null) return null;
        PortalEndpoint endpoint = pairing.endpoint(nodeId);
        return endpoint != null && endpoint.active() ? endpoint : null;
    }

    /** Stable id of the paired portal, or {@code -1} while unpaired (legacy {@code mTarget}). */
    public long targetNodeId() {
        if (!active || nodeId < 0 || !registered) return -1;
        PortalEndpoint target = PortalChannels.pairingFor(channel).targetOf(nodeId);
        return target == null ? -1 : target.nodeId();
    }

    /** This portal's redstone relay state, or {@code null} before the first registration. */
    public PortalRedstoneRelay redstoneRelay() {
        return nodeId < 0 ? null : PortalRedstoneChannels.relay(nodeId);
    }

    /**
     * Relay-out weak redstone for the given emitting face (legacy
     * {@code mRedstone[OPOS[aOppositeSide]]} with the caller-side flip applied):
     * zero unless this portal is active and registered.
     */
    public int redstoneOutput(int face) {
        PortalRedstoneRelay relay = redstoneRelay();
        return active && relay != null ? relay.redstoneOut(face) : 0;
    }

    /**
     * Relay-out comparator strength. The legacy channel is per-face, but the
     * modern analog-output API is unsided, so the strongest committed face is
     * emitted (recorded intentional difference in the slice report).
     */
    public int comparatorOutput() {
        PortalRedstoneRelay relay = redstoneRelay();
        return active && relay != null ? relay.comparatorOutMax() : 0;
    }

    /**
     * Resolves the sided relay target: the paired portal's neighbour on the
     * opposite side, accessed from side {@code side} (legacy
     * {@code getDelegateTileEntity(OPOS[aSide])}).
     */
    public RelayTarget relay(Level level, Direction side) {
        if (level == null || level.isClientSide || side == null || !active || nodeId < 0 || !registered) {
            return null;
        }
        PortalPairing pairing = PortalChannels.pairingFor(channel);
        PortalEndpoint target = pairing.targetOf(nodeId);
        if (target == null) return null;
        Level targetLevel = resolveLevel(level, target.dimension());
        if (targetLevel == null) return null;
        BlockPos neighbour = new BlockPos(target.x(), target.y(), target.z()).relative(side.getOpposite());
        return new RelayTarget(targetLevel, neighbour, side);
    }

    private static Level resolveLevel(Level level, String dimension) {
        if (level.getServer() == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        if (id == null) return null;
        return level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Sided relay resolution result. */
    public record RelayTarget(Level level, BlockPos pos, Direction side) {
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putBoolean("active", active);
        return tag;
    }

    /** Restores the persisted activation flag; missing/corrupt input fails closed to inactive. */
    public void load(CompoundTag tag) {
        if (tag == null || tag.getInt("schema_version") != 1 || !tag.contains("active")) {
            active = false;
            return;
        }
        active = tag.getBoolean("active");
    }
}
