// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** A normalized face interaction; face coordinates use stable 0..15 cells. */
public record AttachmentInteraction(
    AttachmentInteractionAction action,
    Optional<NamespacedId> toolId,
    Optional<NamespacedId> subjectId,
    int faceU,
    int faceV,
    boolean sneaking
) {
    public AttachmentInteraction {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(toolId, "toolId");
        Objects.requireNonNull(subjectId, "subjectId");
        if (faceU < 0 || faceU > 15 || faceV < 0 || faceV > 15) {
            throw new IllegalArgumentException(
                "Attachment face coordinates must be within 0..15: " + faceU + ',' + faceV
            );
        }
        if (action == AttachmentInteractionAction.TOOL && toolId.isEmpty()) {
            throw new IllegalArgumentException("Tool interaction requires a stable tool ID");
        }
        if (action != AttachmentInteractionAction.TOOL && toolId.isPresent()) {
            throw new IllegalArgumentException("Only tool interactions may contain a tool ID");
        }
        if (action == AttachmentInteractionAction.CONFIGURE && subjectId.isEmpty()) {
            throw new IllegalArgumentException(
                "Configure interaction requires a stable subject ID"
            );
        }
        if (action != AttachmentInteractionAction.CONFIGURE && subjectId.isPresent()) {
            throw new IllegalArgumentException(
                "Only configure interactions may contain a subject ID"
            );
        }
    }

    public static AttachmentInteraction use(int faceU, int faceV, boolean sneaking) {
        return new AttachmentInteraction(
            AttachmentInteractionAction.USE,
            Optional.empty(),
            Optional.empty(),
            faceU,
            faceV,
            sneaking
        );
    }

    public static AttachmentInteraction tool(
        NamespacedId toolId,
        int faceU,
        int faceV,
        boolean sneaking
    ) {
        return new AttachmentInteraction(
            AttachmentInteractionAction.TOOL,
            Optional.of(Objects.requireNonNull(toolId, "toolId")),
            Optional.empty(),
            faceU,
            faceV,
            sneaking
        );
    }

    public static AttachmentInteraction configure(
        NamespacedId subjectId,
        int faceU,
        int faceV,
        boolean sneaking
    ) {
        return new AttachmentInteraction(
            AttachmentInteractionAction.CONFIGURE,
            Optional.empty(),
            Optional.of(Objects.requireNonNull(subjectId, "subjectId")),
            faceU,
            faceV,
            sneaking
        );
    }
}
