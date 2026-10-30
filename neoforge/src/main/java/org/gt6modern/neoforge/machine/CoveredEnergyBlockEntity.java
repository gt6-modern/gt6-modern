// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;

/**
 * P12-E02 S2: shared cover-hosting base for the two dedicated energy endpoints (battery box
 * and packet converter). Owns the six-side {@link SideAttachmentComponent}, the versioned
 * {@code gt6modern_energy_covers} envelope and the generic host-state refresh, so each endpoint
 * keeps its existing energy/inventory semantics untouched.
 */
public abstract class CoveredEnergyBlockEntity extends BlockEntity implements SideAttachmentHost {
    private static final String COVERS_ENVELOPE = "gt6modern_energy_covers";
    private static final String MACHINE_ID = "machine_id";
    private static final String COVERS = "covers";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final int COVERS_SCHEMA_VERSION = 1;
    private static final Logger COVER_LOGGER = LoggerFactory.getLogger("gt6modern.energy_covers");

    protected final SideAttachmentComponent attachments;
    // True while a subtype load (including super's cover deserialization) is committing:
    // an unvalidated payload must never transiently apply a machine switch command.
    protected boolean suppressMachineControlLoad;

    protected CoveredEnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.attachments = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::coverChanged);
    }

    @Override
    public final SideAttachmentComponent attachments() {
        return attachments;
    }

    /** True while at least one face carries a cover. */
    protected final boolean hasCovers() {
        for (AttachmentSide candidate : AttachmentSide.values()) {
            if (attachments.attachment(candidate).isPresent()) return true;
        }
        return false;
    }

    /** Only the battery box host carries an inventory, so only it advertises ITEM. */
    @Override
    public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        if (requirement == AttachmentHostRequirement.ITEM) {
            return supportsItemAttachment();
        }
        return SideAttachmentHost.super.supportsAttachment(requirement);
    }

    protected boolean supportsItemAttachment() {
        return false;
    }

    /** A cover change dirties the shell, drops cached capabilities, pushes visuals and notifies. */
    private void coverChanged() {
        setChanged();
        if (level == null || level.isClientSide) return;
        // Cover install/removal/tool-change is an attachment mutation: an added or removed
        // Redstone Machine Switch must apply its command (or the forced-ON removal) now,
        // before the next pre-tick refresh would pick it up.
        refreshMachineControl();
        level.invalidateCapabilities(getBlockPos());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(getBlockPos(), state.getBlock());
    }

    /**
     * These two dedicated energy hosts (battery box, packet converter) are the only
     * machine types in this batch commanded by an installed Redstone Machine Switch, so
     * the shared base advertises control and each subtype forwards the command to its own
     * existing private stopped field.
     */
    @Override
    public boolean supportsMachineControl() {
        return true;
    }

    /**
     * Applies a switch on/off command to the endpoint's existing stopped field. Subtypes
     * override and only dirty when the value actually changes.
     */
    @Override
    public abstract void setMachineOn(boolean on);

    /**
     * Server-only machine-control refresh: re-derives the on/off request from installed
     * switches using each face's incoming redstone signal and forwards it to the endpoint.
     * Installed attachments are consulted in stable side order by the component; the
     * physical side direction comes from the attachment side mapping. Suppressed while a
     * subtype load is still committing so an unvalidated payload cannot mutate stopped.
     */
    public final void refreshMachineControl() {
        if (suppressMachineControlLoad) return;
        if (level == null || level.isClientSide) return;
        var signalView = org.gt6modern.neoforge.attachment.ConveyorCoverHosts.signalView(level, this);
        attachments.refreshMachineControl(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return signalView.getSignal(worldPosition.relative(direction), direction);
        }, this::setMachineOn);
    }

    /** Connection policy probe; a null direction is the context-free probe and is always allowed. */
    protected final boolean connectionAllowed(Direction direction) {
        if (direction == null) {
            return true;
        }
        return attachments.accessPolicy(AttachmentDirections.attachmentSide(direction)).allowsConnection();
    }

    protected final AttachmentSide attachmentSide(Direction direction) {
        return AttachmentDirections.attachmentSide(direction);
    }

    /** Wraps a raw item view behind the present-cover policy gate; no-cover keeps the raw view. */
    protected final IItemHandler gatedItemHandler(Direction side, IItemHandler raw) {
        if (side == null) return raw;
        AttachmentSide attachmentSide = attachmentSide(side);
        if (attachments.attachment(attachmentSide).isEmpty()) return raw;
        AttachmentAccessPolicy policy = attachments.accessPolicy(attachmentSide);
        if (!policy.allowsItemInsert() && !policy.allowsItemExtract()) return null;
        return new PolicyGatedItemHandler(raw, attachments, attachmentSide);
    }

    /** Re-derives the cover host state every tick from the current neighbour signals. */
    protected final void refreshAttachmentHostState(Level level, BlockPos pos) {
        var signalView = org.gt6modern.neoforge.attachment.ConveyorCoverHosts.signalView(level, this);
        ToIntFunction<AttachmentSide> signals = side -> {
            Direction direction = AttachmentDirections.direction(side);
            return signalView.getSignal(pos.relative(direction), direction);
        };
        attachments.refreshHostState(signals);
    }

    /** Stable catalog identity reported by the host blocks. These hosts always carry an entry. */
    private String coverMachineId() {
        Block block = getBlockState().getBlock();
        if (block instanceof BatteryBoxBlock box) {
            MachineCatalogEntry entry = box.entry();
            return entry.id().toString();
        }
        if (block instanceof EnergyConverterBlock converter) {
            MachineCatalogEntry entry = converter.entry();
            return entry.id().toString();
        }
        if (block instanceof HotFluidGeneratorBlock hot) return hot.entry().id().toString();
        if (block instanceof LiquidMotorBlock motor) return motor.entry().id().toString();
        if (block instanceof SteamTurbineBlock turbine) {
            return turbine.entry().id().toString();
        }
        if (block instanceof CustomGearboxBlock gearbox) {
            return gearbox.entry().id().toString();
        }
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag envelope = new CompoundTag();
        envelope.putInt(SCHEMA_VERSION, COVERS_SCHEMA_VERSION);
        envelope.putString(MACHINE_ID, coverMachineId());
        envelope.put(COVERS, attachments.savePersistent());
        tag.put(COVERS_ENVELOPE, envelope);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(COVERS_ENVELOPE)) {
            return;
        }
        if (!tag.contains(COVERS_ENVELOPE, Tag.TAG_COMPOUND)) {
            COVER_LOGGER.warn("Ignoring wrong-typed energy cover envelope for {}",
                coverMachineId());
            return;
        }
        readCovers(tag.getCompound(COVERS_ENVELOPE));
    }

    private void readCovers(CompoundTag envelope) {
        try {
            if (!envelope.contains(SCHEMA_VERSION, Tag.TAG_INT)
                || envelope.getInt(SCHEMA_VERSION) != COVERS_SCHEMA_VERSION
                || !envelope.contains(MACHINE_ID, Tag.TAG_STRING)
                || !envelope.contains(COVERS, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Incomplete energy cover envelope");
            }
            String id = coverMachineId();
            if (id == null || !id.equals(envelope.getString(MACHINE_ID))) {
                throw new IllegalArgumentException("Energy cover envelope machine id mismatch");
            }
            SideAttachmentComponent staged =
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            staged.loadPersistent(envelope.getCompound(COVERS));
            commitStagedCovers(staged);
        } catch (Exception exception) {
            COVER_LOGGER.warn("Skipping corrupt energy cover payload for {}: {}",
                coverMachineId(), exception.getMessage());
        }
    }

    /**
     * Replaces the whole live cover set atomically from a fully staged component. The staged
     * component re-serializes through the same codec, so the host-state carried by a save is
     * preserved, and the whole swap produces exactly one change notification.
     */
    private void commitStagedCovers(SideAttachmentComponent staged) {
        attachments.loadPersistent(staged.savePersistent());
        coverChanged();
    }

    /**
     * Legacy cover payload migration, callable by endpoint persistence after machine identity
     * and schema validation. Accepts the complete configured compound payload as well as the
     * legacy side+id list; a wrong-typed payload is rejected rather than silently emptied.
     */
    protected final void loadLegacyCovers(CompoundTag machine) {
        if (machine.contains(COVERS, Tag.TAG_COMPOUND)) {
            SideAttachmentComponent staged =
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            try {
                staged.loadPersistent(machine.getCompound(COVERS));
            } catch (Exception exception) {
                COVER_LOGGER.warn("Skipping corrupt energy cover payload for {}: {}",
                    coverMachineId(), exception.getMessage());
                return;
            }
            commitStagedCovers(staged);
            return;
        }
        if (!machine.contains(COVERS, Tag.TAG_LIST)) {
            if (machine.contains(COVERS)) {
                COVER_LOGGER.warn("Skipping malformed energy cover payload for {}",
                    coverMachineId());
            }
            return;
        }

        Map<AttachmentSide, AttachmentId> identities = new EnumMap<>(AttachmentSide.class);
        try {
            ListTag coverList = (ListTag) machine.get(COVERS);
            if (coverList == null) {
                throw new IllegalArgumentException("Null legacy cover list");
            }
            if (!coverList.isEmpty() && coverList.getElementType() != Tag.TAG_COMPOUND) {
                throw new IllegalArgumentException("Legacy cover list carries non-compound entries");
            }
            for (int i = 0; i < coverList.size(); i++) {
                CompoundTag coverEntry = coverList.getCompound(i);
                if (!coverEntry.contains("side", Tag.TAG_STRING)
                    || !coverEntry.contains("id", Tag.TAG_STRING)) {
                    throw new IllegalArgumentException("Malformed legacy cover entry " + i);
                }
                AttachmentSide side = AttachmentSide.parse(coverEntry.getString("side"));
                AttachmentId attachmentId = AttachmentId.parse(coverEntry.getString("id"));
                if (identities.put(side, attachmentId) != null) {
                    throw new IllegalArgumentException("Duplicate legacy cover side " + side);
                }
            }
        } catch (Exception exception) {
            COVER_LOGGER.warn("Skipping legacy energy cover payload for {}: {}",
                coverMachineId(), exception.getMessage());
            return;
        }

        SideAttachmentComponent staged =
            new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        try {
            for (Map.Entry<AttachmentSide, AttachmentId> entry : identities.entrySet()) {
                staged.install(entry.getKey(),
                    Gt6Attachments.REGISTRY.require(entry.getValue()).defaultAttachment());
            }
        } catch (Exception exception) {
            COVER_LOGGER.warn("Skipping legacy energy cover payload for {}: {}",
                coverMachineId(), exception.getMessage());
            return;
        }
        commitStagedCovers(staged);
        if (!identities.isEmpty()) {
            COVER_LOGGER.warn("Upgraded legacy side+id cover payload for {}; the old format did "
                + "not persist cover configuration", coverMachineId());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("gt6modern_cover_visuals", attachments.createVisualUpdateTag());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.contains("gt6modern_cover_visuals", Tag.TAG_COMPOUND)) {
            try {
                attachments.applyVisualUpdateTag(tag.getCompound("gt6modern_cover_visuals"));
            } catch (IllegalArgumentException exception) {
                COVER_LOGGER.warn("Ignoring malformed energy cover visuals: {}", exception.getMessage());
            }
        }
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection,
            ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        if (!packet.getTag().isEmpty()) handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * NeoForge post-load hook: after the whole BE (base covers + subtype payload) has
     * been deserialized, reapply an installed Redstone Machine Switch exactly once on
     * the server. Invalid/absent payloads leave the persisted stopped flag untouched.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide) return;
        refreshMachineControl();
    }
}
