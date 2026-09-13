// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Deterministic behavior registry for installed attachment identities. */
public final class AttachmentRegistry {
    private final TreeMap<AttachmentId, AttachmentBehavior> behaviors = new TreeMap<>();

    public void register(AttachmentBehavior behavior) {
        Objects.requireNonNull(behavior, "behavior");
        if (!behavior.id().equals(behavior.defaultAttachment().id())) {
            throw new IllegalArgumentException("Default attachment identity does not match behavior");
        }
        behavior.validate(behavior.defaultAttachment());
        if (behaviors.putIfAbsent(behavior.id(), behavior) != null) {
            throw new IllegalArgumentException("Duplicate attachment behavior: " + behavior.id());
        }
    }

    /** ISSUE-184: replaces an existing behavior or registers a new one (handwritten overrides). */
    public void replace(AttachmentBehavior behavior) {
        Objects.requireNonNull(behavior, "behavior");
        if (!behavior.id().equals(behavior.defaultAttachment().id())) {
            throw new IllegalArgumentException("Default attachment identity does not match behavior");
        }
        behavior.validate(behavior.defaultAttachment());
        behaviors.put(behavior.id(), behavior);
    }

    public Optional<AttachmentBehavior> behavior(AttachmentId id) {
        return Optional.ofNullable(behaviors.get(Objects.requireNonNull(id, "id")));
    }

    public AttachmentBehavior require(AttachmentId id) {
        return behavior(id).orElseThrow(
            () -> new IllegalArgumentException("Unknown attachment behavior: " + id)
        );
    }

    public Map<AttachmentId, AttachmentBehavior> behaviors() {
        return Collections.unmodifiableMap(behaviors);
    }
}
