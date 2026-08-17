// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import org.gt6modern.core.attachment.AttachmentRegistry;
import org.gt6modern.core.attachment.covers.FluidFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;

/** The deterministic registry of attachment behaviors implemented by this content slice. */
public final class Gt6Attachments {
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
        registry.register(REDSTONE_EMITTER);
        registry.register(ITEM_FILTER);
        registry.register(FLUID_FILTER);
        registry.register(COVER_CONTROLLER);
        registry.register(SHUTTER);
        return registry;
    }
}
