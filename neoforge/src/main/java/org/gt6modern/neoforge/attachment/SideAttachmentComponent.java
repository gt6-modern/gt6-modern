// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.SideAttachmentSet;
import org.gt6modern.core.attachment.SideAttachmentVisualSnapshot;

/** BlockEntity-owned adapter for complete saves and minimal visual update tags. */
public final class SideAttachmentComponent {
    private static final int HOST_STATE_SCHEMA_VERSION = 1;
    private static final String HOST_STATE = "host_state";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String SOURCE_REVISION = "source_revision";
    private static final String STOPPED = "stopped";

    private final AttachmentRegistry registry;
    private final Runnable changed;
    private final SideAttachmentSet attachments = new SideAttachmentSet();
    private SideAttachmentVisualSnapshot receivedVisuals =
        SideAttachmentVisualSnapshot.current(0, Map.of());
    private AttachmentHostState hostState = AttachmentHostState.RUNNING;
    private AttachmentHostState receivedHostState = AttachmentHostState.RUNNING;
    private long hostStateRevision;
    private long receivedHostStateRevision = -1;
    // Transient presence tracking for a Redstone Machine Switch machine-on request. Not
    // persisted and not part of the save/visual format. Reset on successful load so a
    // saved manual stop is never overwritten by a load that installs no controller.
    private boolean machineControlPresent;
    // Transient one-shot force-ON armed by removing an actual Redstone Machine Switch.
    // Legacy AbstractCoverAttachmentController.onCoverRemove forces the host ON on removal
    // of ANY controller, even while another controller remains; the surviving controllers
    // only reapply on the next pre-tick refresh. Consumed exactly once by the next refresh
    // so duplicate absent removals and non-controller removals never arm it. Not persisted.
    private boolean machineControlRemovalPending;

    public SideAttachmentComponent(AttachmentRegistry registry, Runnable changed) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    public Optional<SideAttachment> attachment(AttachmentSide side) {
        return attachments.attachment(side);
    }

    public AttachmentAccessPolicy accessPolicy(AttachmentSide side) {
        return attachments.accessPolicy(side, registry, hostState);
    }

    public boolean allowsItemInsert(AttachmentSide side, ItemStack stack) {
        return !stack.isEmpty() && attachments.allowsItemInsert(
            side,
            AttachmentResourceIds.item(stack),
            registry,
            hostState
        );
    }

    public boolean allowsItemExtract(AttachmentSide side, ItemStack stack) {
        return !stack.isEmpty() && attachments.allowsItemExtract(
            side,
            AttachmentResourceIds.item(stack),
            registry,
            hostState
        );
    }

    public boolean allowsFluidFill(AttachmentSide side, FluidStack stack) {
        return !stack.isEmpty() && attachments.allowsFluidFill(
            side,
            AttachmentResourceIds.fluid(stack),
            registry,
            hostState
        );
    }

    public boolean allowsFluidDrain(AttachmentSide side, FluidStack stack) {
        return !stack.isEmpty() && attachments.allowsFluidDrain(
            side,
            AttachmentResourceIds.fluid(stack),
            registry,
            hostState
        );
    }

    public AttachmentHostState hostState() {
        return hostState;
    }

    public AttachmentHostState visibleHostState(boolean clientSide) {
        return clientSide ? receivedHostState : hostState;
    }

    public boolean refreshHostState(ToIntFunction<AttachmentSide> incomingSignal) {
        AttachmentHostState next = attachments.resolveHostState(registry, incomingSignal);
        if (next.equals(hostState)) {
            return false;
        }
        hostState = next;
        hostStateRevision = Math.incrementExact(hostStateRevision);
        changed.run();
        return true;
    }

    public void install(AttachmentSide side, SideAttachment attachment) {
        attachments.install(side, attachment, registry);
        changed.run();
    }

    public Optional<SideAttachment> remove(AttachmentSide side) {
        Optional<SideAttachment> removed = attachments.remove(side);
        // Arm the forced-ON removal only for a real removal of a Redstone Machine Switch,
        // identified through the registry behavior's optional controlledMachineOn request
        // (no invented id/type). Flags are set before callbacks.
        if (removed.isPresent()) {
            SideAttachment attachment = removed.get();
            Optional<Boolean> request = registry.require(attachment.id())
                .controlledMachineOn(side, attachment, 0);
            if (request.isPresent()) {
                machineControlRemovalPending = true;
            }
        }
        removed.ifPresent(ignored -> changed.run());
        return removed;
    }

    public AttachmentInteractionResult interact(
        AttachmentSide side,
        AttachmentInteraction interaction
    ) {
        long before = attachments.revision();
        AttachmentInteractionResult result = attachments.interact(side, interaction, registry);
        if (attachments.revision() != before) {
            changed.run();
        }
        return result;
    }

    public CompoundTag savePersistent() {
        CompoundTag tag = SideAttachmentNbtCodec.writePersistent(attachments.snapshot());
        tag.put(HOST_STATE, writeHostState(hostState, 0, false));
        return tag;
    }

    public void loadPersistent(CompoundTag tag) {
        attachments.restore(SideAttachmentNbtCodec.readPersistent(tag), registry);
        hostState = tag.contains(HOST_STATE, Tag.TAG_COMPOUND)
            ? readHostState(tag.getCompound(HOST_STATE), false).state()
            : AttachmentHostState.RUNNING;
        hostStateRevision = 0;
        machineControlPresent = false;
        machineControlRemovalPending = false;
    }

    /**
     * The independent machine-on request contributed by the last installed Redstone
     * Machine Switch in stable six-side order, or empty when no switch contributes.
     * Backed directly by the core resolver; no persisted or visual state is involved.
     */
    public Optional<Boolean> machineOnRequest(ToIntFunction<AttachmentSide> incomingSignal) {
        return attachments.resolveMachineOn(
            registry,
            Objects.requireNonNull(incomingSignal, "incomingSignal")
        );
    }

    /**
     * Applies the independent machine-on request contributed by installed Redstone Machine
     * Switches. When no switch contributes (Optional.empty) nothing is commanded, and the
     * consumer runs only on a real present-to-absent transition to restore ON. Tracking is
     * updated before the consumer is invoked to avoid reentry issues.
     */
    public void refreshMachineControl(
        ToIntFunction<AttachmentSide> incomingSignal,
        Consumer<Boolean> consumer
    ) {
        Objects.requireNonNull(incomingSignal, "incomingSignal");
        Objects.requireNonNull(consumer, "consumer");
        // A pending removal forces ON once, before any surviving switch command is
        // evaluated, matching the legacy removal event. The next refresh then applies
        // whatever the remaining controllers actually request.
        if (machineControlRemovalPending) {
            machineControlRemovalPending = false;
            machineControlPresent = false;
            consumer.accept(true);
            return;
        }
        Optional<Boolean> command = attachments.resolveMachineOn(registry, incomingSignal);
        if (command.isPresent()) {
            machineControlPresent = true;
            consumer.accept(command.get());
            return;
        }
        if (machineControlPresent) {
            machineControlPresent = false;
            consumer.accept(true);
        }
    }

    public CompoundTag createVisualUpdateTag() {
        CompoundTag tag = SideAttachmentNbtCodec.writeVisual(
            attachments.visualSnapshot(registry)
        );
        tag.put(HOST_STATE, writeHostState(hostState, hostStateRevision, true));
        return tag;
    }

    public boolean applyVisualUpdateTag(CompoundTag tag) {
        SideAttachmentVisualSnapshot incoming = SideAttachmentNbtCodec.readVisual(tag);
        boolean acceptVisuals = incoming.sourceRevision() >= receivedVisuals.sourceRevision();
        if (acceptVisuals
            && incoming.sourceRevision() == receivedVisuals.sourceRevision()
            && !incoming.equals(receivedVisuals)) {
            throw new IllegalArgumentException(
                "Conflicting attachment visuals for revision " + incoming.sourceRevision()
            );
        }
        HostStateUpdate incomingHost = tag.contains(HOST_STATE, Tag.TAG_COMPOUND)
            ? readHostState(tag.getCompound(HOST_STATE), true)
            : new HostStateUpdate(AttachmentHostState.RUNNING, 0);
        boolean acceptHostState = incomingHost.sourceRevision() >= receivedHostStateRevision;
        if (acceptHostState
            && incomingHost.sourceRevision() == receivedHostStateRevision
            && !incomingHost.state().equals(receivedHostState)) {
            throw new IllegalArgumentException(
                "Conflicting attachment host state for revision "
                    + incomingHost.sourceRevision()
            );
        }
        boolean changedVisuals = acceptVisuals && !incoming.equals(receivedVisuals);
        boolean changedHostState = acceptHostState
            && !incomingHost.state().equals(receivedHostState);
        if (acceptVisuals) {
            receivedVisuals = incoming;
        }
        if (acceptHostState) {
            receivedHostState = incomingHost.state();
            receivedHostStateRevision = incomingHost.sourceRevision();
        }
        return changedVisuals || changedHostState;
    }

    public SideAttachmentVisualSnapshot receivedVisuals() {
        return receivedVisuals;
    }

    public Map<AttachmentSide, AttachmentVisual> currentVisuals() {
        return attachments.visualSnapshot(registry).attachments();
    }

    public Map<AttachmentSide, AttachmentVisual> visibleVisuals(boolean clientSide) {
        return clientSide ? receivedVisuals.attachments() : currentVisuals();
    }

    public AttachmentBehavior behavior(AttachmentSide side) {
        SideAttachment attachment = attachments.attachment(side).orElseThrow(
            () -> new IllegalStateException("No attachment installed on side: " + side)
        );
        return registry.require(attachment.id());
    }

    private static CompoundTag writeHostState(
        AttachmentHostState state,
        long sourceRevision,
        boolean visual
    ) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_VERSION, HOST_STATE_SCHEMA_VERSION);
        tag.putBoolean(STOPPED, state.stopped());
        if (visual) {
            tag.putLong(SOURCE_REVISION, sourceRevision);
        }
        return tag;
    }

    private static HostStateUpdate readHostState(CompoundTag tag, boolean visual) {
        if (!tag.contains(SCHEMA_VERSION, Tag.TAG_INT)
            || tag.getInt(SCHEMA_VERSION) != HOST_STATE_SCHEMA_VERSION
            || !tag.contains(STOPPED, Tag.TAG_BYTE)
            || (visual && !tag.contains(SOURCE_REVISION, Tag.TAG_LONG))) {
            throw new IllegalArgumentException("Incomplete attachment host-state envelope");
        }
        long sourceRevision = visual ? tag.getLong(SOURCE_REVISION) : 0;
        if (sourceRevision < 0) {
            throw new IllegalArgumentException("Negative attachment host-state revision");
        }
        return new HostStateUpdate(
            AttachmentHostState.of(tag.getBoolean(STOPPED)),
            sourceRevision
        );
    }

    private record HostStateUpdate(AttachmentHostState state, long sourceRevision) {
    }
}
