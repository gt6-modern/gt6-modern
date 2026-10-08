// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Semantic behavior owned by one stable attachment identity. */
public interface AttachmentBehavior {
    AttachmentId id();

    SideAttachment defaultAttachment();

    SideAttachment validate(SideAttachment attachment);

    default AttachmentInteractionResult interact(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        return AttachmentInteractionResult.ignored(attachment);
    }

    default AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        SideAttachment attachment
    ) {
        return AttachmentAccessPolicy.ALLOW_ALL;
    }

    default AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentHostState hostState
    ) {
        Objects.requireNonNull(hostState, "hostState");
        return accessPolicy(side, attachment);
    }

    default boolean allowsItemInsert(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId
    ) {
        Objects.requireNonNull(itemId, "itemId");
        return accessPolicy(side, attachment).allowsItemInsert();
    }

    default boolean allowsItemInsert(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId,
        AttachmentHostState hostState
    ) {
        return allowsItemInsert(side, attachment, itemId)
            && accessPolicy(side, attachment, hostState).allowsItemInsert();
    }

    default boolean allowsItemExtract(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId
    ) {
        Objects.requireNonNull(itemId, "itemId");
        return accessPolicy(side, attachment).allowsItemExtract();
    }

    default boolean allowsItemExtract(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId,
        AttachmentHostState hostState
    ) {
        return allowsItemExtract(side, attachment, itemId)
            && accessPolicy(side, attachment, hostState).allowsItemExtract();
    }

    default boolean allowsFluidFill(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId
    ) {
        Objects.requireNonNull(fluidId, "fluidId");
        return accessPolicy(side, attachment).allowsFluidFill();
    }

    default boolean allowsFluidFill(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId,
        AttachmentHostState hostState
    ) {
        return allowsFluidFill(side, attachment, fluidId)
            && accessPolicy(side, attachment, hostState).allowsFluidFill();
    }

    default boolean allowsFluidDrain(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId
    ) {
        Objects.requireNonNull(fluidId, "fluidId");
        return accessPolicy(side, attachment).allowsFluidDrain();
    }

    default boolean allowsFluidDrain(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId,
        AttachmentHostState hostState
    ) {
        return allowsFluidDrain(side, attachment, fluidId)
            && accessPolicy(side, attachment, hostState).allowsFluidDrain();
    }

    /** A controller may derive the shared host stopped flag from its own face input. */
    default Optional<Boolean> controlledHostStopped(
        AttachmentSide side,
        SideAttachment attachment,
        int incomingSignal
    ) {
        return Optional.empty();
    }

    /**
     * A Redstone Machine Switch may request its controlled machine be turned on from its own
     * face input. This is a pure optional machine-on request, independent of the shared host
     * stopped flag used by legacy covers such as the Cover Controller.
     */
    default Optional<Boolean> controlledMachineOn(
        AttachmentSide side,
        SideAttachment attachment,
        int incomingSignal
    ) {
        return Optional.empty();
    }

    /** Only this projection is eligible for T091 client synchronization. */
    default AttachmentFields visualState(SideAttachment attachment) {
        return AttachmentFields.empty();
    }
}
