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
            PortalChannels.pairingFor(channel).unregister(nodeId);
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
    }

    /** Stable id of the paired portal, or {@code -1} while unpaired (legacy {@code mTarget}). */
    public long targetNodeId() {
        if (!active || nodeId < 0 || !registered) return -1;
        PortalEndpoint target = PortalChannels.pairingFor(channel).targetOf(nodeId);
        return target == null ? -1 : target.nodeId();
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
