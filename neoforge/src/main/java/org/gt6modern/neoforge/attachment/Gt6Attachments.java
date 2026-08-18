// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.CompleteAttachmentCatalog;
import org.gt6modern.core.attachment.covers.FluidFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;

/** The deterministic registry of attachment behaviors implemented by this content slice. */
public final class Gt6Attachments {
    public static final CompleteAttachmentCatalog CATALOG =
        CompleteAttachmentCatalog.loadDefault();
    public static final RedstoneEmitterCoverBehavior REDSTONE_EMITTER =
        new RedstoneEmitterCoverBehavior();
    public static final ItemFilterCoverBehavior ITEM_FILTER = new ItemFilterCoverBehavior();
    public static final FluidFilterCoverBehavior FLUID_FILTER = new FluidFilterCoverBehavior();
    public static final CoverControllerBehavior COVER_CONTROLLER =
        new CoverControllerBehavior();
    public static final ShutterCoverBehavior SHUTTER = new ShutterCoverBehavior();
    public static final AttachmentRegistry REGISTRY = createRegistry();

    private Gt6Attachments() {
    }

    private static AttachmentRegistry createRegistry() {
        AttachmentRegistry registry = new AttachmentRegistry();
        CATALOG.entries().forEach(entry -> registry.register(behavior(entry)));
        return registry;
    }

    private static AttachmentBehavior behavior(AttachmentCatalogEntry entry) {
        AttachmentId id = entry.id();
        if (RedstoneEmitterCoverBehavior.ID.equals(id)) return REDSTONE_EMITTER;
        if (ItemFilterCoverBehavior.ID.equals(id)) return ITEM_FILTER;
        if (FluidFilterCoverBehavior.ID.equals(id)) return FLUID_FILTER;
        if (CoverControllerBehavior.ID.equals(id)) return COVER_CONTROLLER;
        if (ShutterCoverBehavior.ID.equals(id)) return SHUTTER;
        return new CatalogAttachmentBehavior(entry);
    }
}
