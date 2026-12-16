// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import java.util.Optional;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionAction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Shared whitelist/blacklist semantics for NBT-insensitive GT6 resource filters. */
public abstract class ResourceFilterCoverBehavior implements AttachmentBehavior {
    public static final String FILTER_FIELD = "filter";
    public static final String MODE_FIELD = "mode";
    public static final NamespacedId RESET_TOOL = new NamespacedId("minecraft", "shears");
    public static final NamespacedId FILTER_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/resource_filter_changed"
    );
    public static final NamespacedId MODE_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/resource_filter_mode_changed"
    );
    public static final NamespacedId FILTER_CLEARED = new NamespacedId(
        "gt6modern",
        "cover/resource_filter_cleared"
    );

    private final AttachmentId id;

    protected ResourceFilterCoverBehavior(AttachmentId id) {
        this.id = id;
    }

    @Override
    public final AttachmentId id() {
        return id;
    }

    @Override
    public final SideAttachment defaultAttachment() {
        return new SideAttachment(
            id,
            AttachmentFields.empty(),
            AttachmentFields.of(MODE_FIELD, ResourceFilterMode.WHITELIST.serializedName())
        );
    }

    @Override
    public final SideAttachment validate(SideAttachment attachment) {
        if (!id.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong resource filter identity");
        }
        if (attachment.configuration().values().size() > 1
            || (!attachment.configuration().values().isEmpty()
                && !attachment.configuration().values().containsKey(FILTER_FIELD))) {
            throw new IllegalArgumentException("Unexpected resource filter configuration");
        }
        if (attachment.state().values().size() != 1) {
            throw new IllegalArgumentException("Unexpected resource filter state");
        }
        filterId(attachment);
        mode(attachment);
        return attachment;
    }

    @Override
    public final AttachmentInteractionResult interact(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        validate(attachment);
        if (interaction.action() == AttachmentInteractionAction.CONFIGURE) {
            NamespacedId configured = interaction.subjectId().orElseThrow();
            return AttachmentInteractionResult.handled(
                attachment.withConfiguration(
                    AttachmentFields.of(FILTER_FIELD, configured.toString())
                ),
                FILTER_CHANGED
            );
        }
        if (interaction.action() == AttachmentInteractionAction.TOOL
            && RESET_TOOL.equals(interaction.toolId().orElseThrow())) {
            return AttachmentInteractionResult.handled(
                attachment.withConfiguration(AttachmentFields.empty()),
                FILTER_CLEARED
            );
        }
        if (interaction.action() == AttachmentInteractionAction.USE) {
            ResourceFilterMode next = mode(attachment).opposite();
            return AttachmentInteractionResult.handled(
                attachment.withState(AttachmentFields.of(
                    MODE_FIELD,
                    next.serializedName()
                )),
                MODE_CHANGED
            );
        }
        return AttachmentInteractionResult.ignored(attachment);
    }

    @Override
    public final AttachmentFields visualState(SideAttachment attachment) {
        return AttachmentFields.of(MODE_FIELD, mode(validate(attachment)).serializedName());
    }

    public final ResourceFilterMode mode(SideAttachment attachment) {
        requireIdentity(attachment);
        return ResourceFilterMode.parse(attachment.state().require(MODE_FIELD));
    }

    public final Optional<NamespacedId> filterId(SideAttachment attachment) {
        requireIdentity(attachment);
        return attachment.configuration().value(FILTER_FIELD).map(NamespacedId::parse);
    }

    protected final boolean allowsResource(
        SideAttachment attachment,
        NamespacedId resourceId
    ) {
        validate(attachment);
        boolean matches = filterId(attachment).map(resourceId::equals).orElse(false);
        return mode(attachment) == ResourceFilterMode.WHITELIST ? matches : !matches;
    }

    /**
     * Same predicate as {@link #allowsResource(SideAttachment, NamespacedId)} for the
     * host-aware capability queries: a stopped host refuses every resource regardless
     * of the configured whitelist/blacklist mode.
     */
    protected final boolean allowsResource(
        SideAttachment attachment,
        NamespacedId resourceId,
        AttachmentHostState hostState
    ) {
        return !hostState.stopped() && allowsResource(attachment, resourceId);
    }

    private void requireIdentity(SideAttachment attachment) {
        if (!id.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong resource filter identity");
        }
    }
}
