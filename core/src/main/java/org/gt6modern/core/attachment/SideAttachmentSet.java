// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.gt6modern.core.registry.NamespacedId;

/** Six-slot attachment owner with validated interaction dispatch and revisions. */
public final class SideAttachmentSet {
    private final EnumMap<AttachmentSide, SideAttachment> attachments =
        new EnumMap<>(AttachmentSide.class);
    private long revision;

    public long revision() {
        return revision;
    }

    public Optional<SideAttachment> attachment(AttachmentSide side) {
        return Optional.ofNullable(attachments.get(Objects.requireNonNull(side, "side")));
    }

    public Map<AttachmentSide, SideAttachment> attachments() {
        return Collections.unmodifiableMap(new EnumMap<>(attachments));
    }

    public SideAttachmentSetSnapshot snapshot() {
        return SideAttachmentSetSnapshot.current(attachments);
    }

    public boolean restore(
        SideAttachmentSetSnapshot snapshot,
        AttachmentRegistry registry
    ) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(registry, "registry");
        if (snapshot.schemaVersion() != SideAttachmentSetSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported attachment schema: " + snapshot.schemaVersion()
            );
        }
        EnumMap<AttachmentSide, SideAttachment> restored = new EnumMap<>(AttachmentSide.class);
        snapshot.attachments().forEach((side, attachment) -> {
            AttachmentBehavior behavior = registry.require(attachment.id());
            restored.put(side, requireValidIdentity(behavior, attachment));
        });
        if (restored.equals(attachments)) {
            return false;
        }
        attachments.clear();
        attachments.putAll(restored);
        revision = Math.incrementExact(revision);
        return true;
    }

    public SideAttachmentVisualSnapshot visualSnapshot(AttachmentRegistry registry) {
        Objects.requireNonNull(registry, "registry");
        EnumMap<AttachmentSide, AttachmentVisual> visuals = new EnumMap<>(
            AttachmentSide.class
        );
        attachments.forEach((side, attachment) -> {
            AttachmentBehavior behavior = registry.require(attachment.id());
            visuals.put(side, new AttachmentVisual(
                attachment.id(),
                Objects.requireNonNull(
                    behavior.visualState(attachment),
                    "visual attachment state"
                )
            ));
        });
        return SideAttachmentVisualSnapshot.current(revision, visuals);
    }

    public void install(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentRegistry registry
    ) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(attachment, "attachment");
        AttachmentBehavior behavior = Objects.requireNonNull(registry, "registry")
            .require(attachment.id());
        if (attachments.containsKey(side)) {
            throw new IllegalStateException("Attachment side is already occupied: " + side);
        }
        attachments.put(side, requireValidIdentity(behavior, attachment));
        revision = Math.incrementExact(revision);
    }

    public Optional<SideAttachment> remove(AttachmentSide side) {
        SideAttachment removed = attachments.remove(Objects.requireNonNull(side, "side"));
        if (removed != null) {
            revision = Math.incrementExact(revision);
        }
        return Optional.ofNullable(removed);
    }

    public boolean update(
        AttachmentSide side,
        SideAttachment replacement,
        AttachmentRegistry registry
    ) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(replacement, "replacement");
        SideAttachment current = attachments.get(side);
        if (current == null) {
            throw new IllegalStateException("No attachment installed on side: " + side);
        }
        AttachmentBehavior behavior = Objects.requireNonNull(registry, "registry")
            .require(current.id());
        SideAttachment validated = requireValidIdentity(behavior, replacement);
        if (validated.equals(current)) {
            return false;
        }
        attachments.put(side, validated);
        revision = Math.incrementExact(revision);
        return true;
    }

    public AttachmentInteractionResult interact(
        AttachmentSide side,
        AttachmentInteraction interaction,
        AttachmentRegistry registry
    ) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(interaction, "interaction");
        SideAttachment current = attachments.get(side);
        if (current == null) {
            throw new IllegalStateException("No attachment installed on side: " + side);
        }
        AttachmentBehavior behavior = Objects.requireNonNull(registry, "registry")
            .require(current.id());
        AttachmentInteractionResult result = Objects.requireNonNull(
            behavior.interact(side, current, interaction),
            "interaction result"
        );
        SideAttachment validated = requireValidIdentity(behavior, result.attachment());
        if (!result.handled() && !validated.equals(current)) {
            throw new IllegalStateException("Ignored interaction attempted to mutate attachment");
        }
        if (result.handled() && !validated.equals(current)) {
            attachments.put(side, validated);
            revision = Math.incrementExact(revision);
        }
        return new AttachmentInteractionResult(
            result.handled(),
            validated,
            result.feedbackId()
        );
    }

    public AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        AttachmentRegistry registry
    ) {
        return accessPolicy(side, registry, AttachmentHostState.RUNNING);
    }

    public AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        AttachmentRegistry registry,
        AttachmentHostState hostState
    ) {
        SideAttachment attachment = attachments.get(Objects.requireNonNull(side, "side"));
        if (attachment == null) {
            return AttachmentAccessPolicy.ALLOW_ALL;
        }
        AttachmentBehavior behavior = Objects.requireNonNull(registry, "registry")
            .require(attachment.id());
        return Objects.requireNonNull(
            behavior.accessPolicy(
                side,
                attachment,
                Objects.requireNonNull(hostState, "hostState")
            ),
            "access policy"
        );
    }

    public boolean allowsItemInsert(
        AttachmentSide side,
        NamespacedId itemId,
        AttachmentRegistry registry
    ) {
        return allowsItemInsert(side, itemId, registry, AttachmentHostState.RUNNING);
    }

    public boolean allowsItemInsert(
        AttachmentSide side,
        NamespacedId itemId,
        AttachmentRegistry registry,
        AttachmentHostState hostState
    ) {
        return resourceAccess(
            side,
            itemId,
            registry,
            hostState,
            (behavior, checkedSide, attachment, resourceId, checkedHostState) ->
                behavior.allowsItemInsert(
                    checkedSide,
                    attachment,
                    resourceId,
                    checkedHostState
                )
        );
    }

    public boolean allowsItemExtract(
        AttachmentSide side,
        NamespacedId itemId,
        AttachmentRegistry registry
    ) {
        return allowsItemExtract(side, itemId, registry, AttachmentHostState.RUNNING);
    }

    public boolean allowsItemExtract(
        AttachmentSide side,
        NamespacedId itemId,
        AttachmentRegistry registry,
        AttachmentHostState hostState
    ) {
        return resourceAccess(
            side,
            itemId,
            registry,
            hostState,
            (behavior, checkedSide, attachment, resourceId, checkedHostState) ->
                behavior.allowsItemExtract(
                    checkedSide,
                    attachment,
                    resourceId,
                    checkedHostState
                )
        );
    }

    public boolean allowsFluidFill(
        AttachmentSide side,
        NamespacedId fluidId,
        AttachmentRegistry registry
    ) {
        return allowsFluidFill(side, fluidId, registry, AttachmentHostState.RUNNING);
    }

    public boolean allowsFluidFill(
        AttachmentSide side,
        NamespacedId fluidId,
        AttachmentRegistry registry,
        AttachmentHostState hostState
    ) {
        return resourceAccess(
            side,
            fluidId,
            registry,
            hostState,
            (behavior, checkedSide, attachment, resourceId, checkedHostState) ->
                behavior.allowsFluidFill(
                    checkedSide,
                    attachment,
                    resourceId,
                    checkedHostState
                )
        );
    }

    public boolean allowsFluidDrain(
        AttachmentSide side,
        NamespacedId fluidId,
        AttachmentRegistry registry
    ) {
        return allowsFluidDrain(side, fluidId, registry, AttachmentHostState.RUNNING);
    }

    public boolean allowsFluidDrain(
        AttachmentSide side,
        NamespacedId fluidId,
        AttachmentRegistry registry,
        AttachmentHostState hostState
    ) {
        return resourceAccess(
            side,
            fluidId,
            registry,
            hostState,
            (behavior, checkedSide, attachment, resourceId, checkedHostState) ->
                behavior.allowsFluidDrain(
                    checkedSide,
                    attachment,
                    resourceId,
                    checkedHostState
                )
        );
    }

    /** Legacy controllers run in stable side order, with the last controller winning. */
    public AttachmentHostState resolveHostState(
        AttachmentRegistry registry,
        ToIntFunction<AttachmentSide> incomingSignal
    ) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(incomingSignal, "incomingSignal");
        boolean stopped = false;
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            SideAttachment attachment = attachments.get(side);
            if (attachment == null) {
                continue;
            }
            AttachmentBehavior behavior = registry.require(attachment.id());
            Optional<Boolean> controlled = Objects.requireNonNull(
                behavior.controlledHostStopped(
                    side,
                    attachment,
                    incomingSignal.applyAsInt(side)
                ),
                "controlled host state"
            );
            if (controlled.isPresent()) {
                stopped = controlled.orElseThrow();
            }
        }
        return AttachmentHostState.of(stopped);
    }

    /**
     * Legacy Redstone Machine Switches run in stable side order, with the last one winning.
     * When no eligible switch is installed this returns an empty result.
     */
    public Optional<Boolean> resolveMachineOn(
        AttachmentRegistry registry,
        ToIntFunction<AttachmentSide> incomingSignal
    ) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(incomingSignal, "incomingSignal");
        Optional<Boolean> machineOn = Optional.empty();
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            SideAttachment attachment = attachments.get(side);
            if (attachment == null) {
                continue;
            }
            AttachmentBehavior behavior = registry.require(attachment.id());
            Optional<Boolean> controlled = Objects.requireNonNull(
                behavior.controlledMachineOn(
                    side,
                    attachment,
                    incomingSignal.applyAsInt(side)
                ),
                "controlled machine on"
            );
            if (controlled.isPresent()) {
                machineOn = controlled;
            }
        }
        return machineOn;
    }

    private boolean resourceAccess(
        AttachmentSide side,
        NamespacedId resourceId,
        AttachmentRegistry registry,
        AttachmentHostState hostState,
        ResourceAccess access
    ) {
        SideAttachment attachment = attachments.get(Objects.requireNonNull(side, "side"));
        if (attachment == null) {
            return true;
        }
        AttachmentBehavior behavior = Objects.requireNonNull(registry, "registry")
            .require(attachment.id());
        return access.allows(
            behavior,
            side,
            attachment,
            Objects.requireNonNull(resourceId, "resourceId"),
            Objects.requireNonNull(hostState, "hostState")
        );
    }

    @FunctionalInterface
    private interface ResourceAccess {
        boolean allows(
            AttachmentBehavior behavior,
            AttachmentSide side,
            SideAttachment attachment,
            NamespacedId resourceId,
            AttachmentHostState hostState
        );
    }

    private static SideAttachment requireValidIdentity(
        AttachmentBehavior behavior,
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
}
