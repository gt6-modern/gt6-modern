// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.SelectorAttachmentLogic;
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
    // Transient one-shot flag armed only when an actual selector attachment is removed.
    // Consumed exactly once by consumeSelectorRemoval, which clears it BEFORE writing a
    // zero mode to the host. Not persisted and not part of the save/visual format; reset
    // on successful load so a missing saved cover never fabricates a removal event.
    private boolean selectorRemovalPending;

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
        boolean resumed = hostState.stopped() && !next.stopped();
        hostState = next;
        if (resumed) for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = attachments.attachment(side).orElse(null);
            if (installed != null && org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(installed.id())) {
                attachments.update(side, org.gt6modern.core.attachment.RetrieverCoverState.pending(installed, (short) 1), registry);
            }
        }
        hostStateRevision = Math.incrementExact(hostStateRevision);
        changed.run();
        return true;
    }

    public void refreshProgressScale(long rawWhole, long maximum) {
        boolean changedAny = false;
        for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = attachments.attachment(side).orElse(null);
            if (installed == null) {
                continue;
            }
            if (registry.require(installed.id()) instanceof CatalogAttachmentBehavior catalog
                    && catalog.isProgressScale()) {
                org.gt6modern.core.attachment.AttachmentMetrics metrics = new org.gt6modern.core.attachment.AttachmentMetrics(0, 0, Math.min(rawWhole, maximum), maximum, false, 0, 0);
                org.gt6modern.core.attachment.AttachmentEvaluation evaluation = catalog.evaluate(installed, metrics);
                SideAttachment updated = catalog.applyEvaluation(installed, evaluation);
                if (attachments.update(side, updated, registry)) {
                    changedAny = true;
                }
            }
        }
        if (changedAny) {
            changed.run();
        }
    }

    /** Universal relay post samples each physical cover side independently. */
    public void refreshUniversalDetectors(java.util.function.Function<AttachmentSide,
            org.gt6modern.core.machine.control.MachineControlPort> ports) {
        boolean changedAny = false;
        for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = attachments.attachment(side).orElse(null);
            if (installed == null || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior catalog)
                    || !org.gt6modern.neoforge.machine.UniversalDetectorCovers.supported(catalog)) continue;
            SideAttachment updated = org.gt6modern.neoforge.machine.UniversalDetectorCovers.sample(
                catalog, installed, ports.apply(side));
            changedAny |= attachments.update(side, updated, registry);
        }
        if (changedAny) changed.run();
    }

    /** Only the four pinned running detectors; no general catalog runtime activation. */
    public static boolean isLockerRunningDetector(AttachmentCatalogEntry definition) {
        return switch (definition.legacyClass()) {
            case "CoverDetectorRunningPossible" -> definition.legacyIdentity().orElse("").equals("MultiItemTechnological:1015");
            case "CoverDetectorRunningPassively" -> definition.legacyIdentity().orElse("").equals("MultiItemTechnological:1016");
            case "CoverDetectorRunningActively" -> definition.legacyIdentity().orElse("").equals("MultiItemTechnological:1017");
            case "CoverDetectorRunningSuccessfully" -> definition.legacyIdentity().orElse("").equals("MultiItemTechnological:1019");
            default -> false;
        };
    }

    public void refreshLockerRunningDetectors(boolean occupied) {
        var metrics = new org.gt6modern.core.attachment.AttachmentMetrics(0, 0, 0, 0, occupied, 0, 0,
            occupied, occupied, occupied, occupied, false, 0, 0, false, false);
        boolean changedAny = false;
        for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = attachments.attachment(side).orElse(null);
            if (installed == null || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior catalog)
                    || !isLockerRunningDetector(catalog.definition())) continue;
            // Source saves a raw condition. Inversion is applied exactly once at the output query.
            var evaluation = org.gt6modern.core.attachment.CatalogAttachmentRuntime.evaluate(
                catalog.definition(), metrics.withSelectedMode(catalog.mode(installed)), false, catalog.outward(installed));
            changedAny |= attachments.update(side, catalog.applyEvaluation(installed, evaluation), registry);
        }
        if (changedAny) changed.run();
    }

    public boolean configureLockerRunningDetector(AttachmentSide side, String action) {
        SideAttachment installed = attachments.attachment(side).orElse(null);
        if (installed == null || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior catalog)
                || !isLockerRunningDetector(catalog.definition())) return false;
        SideAttachment next;
        if (action.equals("cutter")) {
            next = installed.withState(installed.state().with("mode", Integer.toString(catalog.mode(installed) ^ 1)));
        } else if (action.equals("screwdriver")) {
            next = installed.withConfiguration(installed.configuration().with("inverted", catalog.inverted(installed) ? "0" : "1"));
        } else return action.equals("magnifyingglass");
        if (attachments.update(side, next, registry)) changed.run();
        return true;
    }

    /** Exact Conveyor family tool update; pipe state stays locked to the source import default. */
    public boolean configureConveyor(AttachmentSide side, boolean itemPipe) {
        SideAttachment installed = attachments.attachment(side).orElse(null);
        if (installed == null) return false;
        var profile = org.gt6modern.core.attachment.ConveyorCoverProfile.find(installed.id()).orElse(null);
        if (profile == null || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior behavior)) return false;
        SideAttachment next = behavior.withOutward(installed,
            profile.configuredOutward(behavior.outward(installed), itemPipe));
        if (attachments.update(side, next, registry)) changed.run();
        return true;
    }

    /** Compare-and-update the exact installed1031; no unpaid generic tool fallback. */
    public boolean updateRetriever(AttachmentSide side, SideAttachment expected, SideAttachment next) {
        if (!org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(expected.id())
                || !attachments.attachment(side).filter(expected::equals).isPresent()) return false;
        next = org.gt6modern.core.attachment.RetrieverCoverState.validate(next);
        if (attachments.update(side, next, registry)) changed.run();
        return true;
    }

    /** Exact Robot Arm configuration; stored signed raw slot and direction commit together. */
    public boolean configureRobotArm(AttachmentSide side, boolean itemPipe, String action, boolean sneaking) {
        SideAttachment installed = attachments.attachment(side).orElse(null);
        if (installed == null || org.gt6modern.core.attachment.RobotArmCoverProfile.find(installed.id()).isEmpty()
                || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior behavior)) return false;
        var current = new org.gt6modern.core.attachment.RobotArmCoverProfile.Configuration(
            (short) behavior.slot(installed), behavior.outward(installed));
        var configured = switch (action) {
            case "monkeywrench" -> current.monkeywrench(itemPipe);
            case "screwdriver" -> current.screwdriver(sneaking, itemPipe);
            default -> null;
        };
        if (configured == null) return false;
        var next = behavior.withOutward(installed, configured.outward()).withState(
            installed.state().with("slot", Short.toString(configured.selection())));
        behavior.validate(next);
        if (attachments.update(side, next, registry)) changed.run();
        return true;
    }

    /** Exact Pump family tool update; pipe state stays locked to the source import default. */
    public boolean configurePump(AttachmentSide side, boolean fluidPipe) {
        SideAttachment installed = attachments.attachment(side).orElse(null);
        if (installed == null) return false;
        var profile = org.gt6modern.core.attachment.PumpCoverProfile.find(installed.id()).orElse(null);
        if (profile == null || !(registry.require(installed.id()) instanceof CatalogAttachmentBehavior behavior)) return false;
        SideAttachment next = behavior.withOutward(installed,
            profile.configuredOutward(behavior.outward(installed), fluidPipe));
        if (attachments.update(side, next, registry)) changed.run();
        return true;
    }

    /** Imported historical OUT is normalized only on true fluid-pipe hosts. */
    public void normalizePumpPipe() {
        for (AttachmentSide side : AttachmentSide.values()) {
            SideAttachment installed = attachments.attachment(side).orElse(null);
            if (installed != null && org.gt6modern.core.attachment.PumpCoverProfile.find(installed.id()).isPresent()
                    && registry.require(installed.id()) instanceof CatalogAttachmentBehavior behavior
                    && behavior.outward(installed)) configurePump(side, true);
        }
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
            // Arm the selector removal flag only for a genuine selector cover, detected
            // through the catalog definition plus SelectorAttachmentLogic.supports. Set
            // BEFORE the existing changed callback so the removal is observed exactly once.
            if (isSelectorCover(removed.get())) {
                selectorRemovalPending = true;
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
        // A successful load never fabricates a selector removal event.
        selectorRemovalPending = false;
    }

    public boolean isSelector(AttachmentSide side) {
        Objects.requireNonNull(side, "side");
        return attachments.attachment(side).map(this::isSelectorCover).orElse(false);
    }

    public void selectorPlaced(
        AttachmentSide side,
        SideAttachmentHost host,
        ToIntFunction<AttachmentSide> incomingSignal
    ) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(incomingSignal, "incomingSignal");
        if (!host.supportsAttachment(AttachmentHostRequirement.SWITCHABLE_MODE)) {
            return;
        }
        SideAttachment attachment = attachments.attachment(side).orElse(null);
        if (attachment == null || !isSelectorCover(attachment)) {
            return;
        }
        if (dispatchSelectorEvent(
            side,
            attachment,
            host,
            SelectorAttachmentLogic.Event.PLACED,
            incomingSignal
        )) {
            changed.run();
        }
    }

    public void selectorEvent(
        SelectorAttachmentLogic.Event event,
        SideAttachmentHost host,
        ToIntFunction<AttachmentSide> incomingSignal
    ) {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(incomingSignal, "incomingSignal");
        if (!host.supportsAttachment(AttachmentHostRequirement.SWITCHABLE_MODE)) {
            return;
        }
        List<AttachmentSide> order = AttachmentSide.stableOrder();
        boolean coverChanged = false;
        for (AttachmentSide side : order) {
            SideAttachment attachment = attachments.attachment(side).orElse(null);
            if (attachment == null || !isSelectorCover(attachment)) {
                continue;
            }
            // Dispatch reads current host mode for EACH side, never cached across sides.
            if (dispatchSelectorEvent(side, attachment, host, event, incomingSignal)) {
                coverChanged = true;
            }
        }
        if (coverChanged) {
            changed.run();
        }
    }

    public AttachmentInteractionResult interactSelector(
        AttachmentSide side,
        AttachmentInteraction interaction,
        SideAttachmentHost host
    ) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(interaction, "interaction");
        Objects.requireNonNull(host, "host");
        SideAttachment attachment = attachments.attachment(side).orElseThrow(
            () -> new IllegalStateException("No attachment installed on side: " + side)
        );
        CatalogAttachmentBehavior behavior = selectorBehavior(attachment);
        if (behavior == null) {
            throw new IllegalStateException("Attachment is not a selector on side: " + side);
        }
        if (!host.supportsAttachment(AttachmentHostRequirement.SWITCHABLE_MODE)) {
            return AttachmentInteractionResult.ignored(attachment);
        }
        SelectorAttachmentLogic.Result result = Objects.requireNonNull(
            SelectorAttachmentLogic.interact(
                behavior.definition(),
                attachment,
                interaction,
                host.attachmentMode(),
                hostState.stopped()
            ),
            "selector interaction result"
        );
        SideAttachment validated = requireSelectorIdentity(behavior, result.attachment());
        if (result.handled()) {
            applySelectorMode(host, result.requestedMode());
            if (!validated.equals(attachment)) {
                if (attachments.update(side, validated, registry)) {
                    changed.run();
                }
            }
            return AttachmentInteractionResult.handled(validated);
        }
        return AttachmentInteractionResult.ignored(validated);
    }

    public boolean consumeSelectorRemoval(SideAttachmentHost host) {
        Objects.requireNonNull(host, "host");
        if (!selectorRemovalPending
                || !host.supportsAttachment(AttachmentHostRequirement.SWITCHABLE_MODE)) {
            return false;
        }
        // Clear BEFORE writing zero so a reentry cannot consume the flag twice.
        selectorRemovalPending = false;
        host.setAttachmentMode(0);
        return true;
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
        if (RetrieverCoverSamples.containsRetriever(tag) || receivedVisuals.attachments().values().stream()
                .anyMatch(visual -> org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(visual.id())))
            RetrieverCoverSamples.validateVisualEnvelope(tag);
        SideAttachmentVisualSnapshot incoming = SideAttachmentNbtCodec.readVisual(tag);
        incoming.attachments().values().forEach(visual -> {
            if (org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(visual.id()))
                org.gt6modern.core.attachment.RetrieverCoverState.validateVisual(visual.fields());
        });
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

    private boolean dispatchSelectorEvent(
        AttachmentSide side,
        SideAttachment attachment,
        SideAttachmentHost host,
        SelectorAttachmentLogic.Event event,
        ToIntFunction<AttachmentSide> incomingSignal
    ) {
        CatalogAttachmentBehavior behavior = selectorBehavior(attachment);
        if (behavior == null) {
            return false;
        }
        int hostMode = host.attachmentMode();
        SelectorAttachmentLogic.Result result = Objects.requireNonNull(
            SelectorAttachmentLogic.onEvent(
                behavior.definition(),
                attachment,
                event,
                hostMode,
                incomingSignal.applyAsInt(side),
                hostState.stopped()
            ),
            "selector event result"
        );
        SideAttachment validated = requireSelectorIdentity(behavior, result.attachment());
        boolean coverChanged = false;
        if (result.handled()) {
            applySelectorMode(host, result.requestedMode());
            if (!validated.equals(attachment)) {
                coverChanged = attachments.update(side, validated, registry);
            }
        }
        return coverChanged;
    }

    private static void applySelectorMode(
        SideAttachmentHost host,
        OptionalInt requestedMode
    ) {
        if (requestedMode.isPresent()) {
            host.setAttachmentMode(requestedMode.getAsInt());
        }
    }

    private static SideAttachment requireSelectorIdentity(
        CatalogAttachmentBehavior behavior,
        SideAttachment attachment
    ) {
        SideAttachment validated = Objects.requireNonNull(
            behavior.validate(Objects.requireNonNull(attachment, "attachment")),
            "validated attachment"
        );
        if (!behavior.id().equals(validated.id())) {
            throw new IllegalArgumentException(
                "Attachment behavior changed identity: " + behavior.id() + " -> " + validated.id()
            );
        }
        return validated;
    }

    private CatalogAttachmentBehavior selectorBehavior(SideAttachment attachment) {
        AttachmentBehavior behavior = registry.require(attachment.id());
        if (!(behavior instanceof CatalogAttachmentBehavior catalog)) {
            return null;
        }
        AttachmentCatalogEntry definition = catalog.definition();
        if (!SelectorAttachmentLogic.supports(definition)) {
            return null;
        }
        return catalog;
    }

    private boolean isSelectorCover(SideAttachment attachment) {
        return selectorBehavior(attachment) != null;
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
