// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class ResourceFilterCoverBehaviorTest {
    private static final NamespacedId IRON = new NamespacedId("minecraft", "iron_ingot");
    private static final NamespacedId GOLD = new NamespacedId("minecraft", "gold_ingot");
    private static final NamespacedId WATER = new NamespacedId("minecraft", "water");
    private static final NamespacedId LAVA = new NamespacedId("minecraft", "lava");

    @Test
    void itemFilterPreservesEmptyWhitelistAndConfiguredMatching() {
        ItemFilterCoverBehavior behavior = new ItemFilterCoverBehavior();
        SideAttachment filter = behavior.defaultAttachment();

        assertFalse(behavior.allowsItemInsert(AttachmentSide.EAST, filter, IRON));
        assertFalse(behavior.allowsItemExtract(AttachmentSide.EAST, filter, IRON));
        assertFalse(behavior.accessPolicy(AttachmentSide.EAST, filter).allowsConnection());
        assertTrue(behavior.allowsFluidFill(AttachmentSide.EAST, filter, WATER));

        filter = behavior.interact(
            AttachmentSide.EAST,
            filter,
            AttachmentInteraction.configure(IRON, 0, 0, false)
        ).attachment();
        assertTrue(behavior.allowsItemInsert(AttachmentSide.EAST, filter, IRON));
        assertFalse(behavior.allowsItemInsert(AttachmentSide.EAST, filter, GOLD));
        assertEquals(IRON, behavior.filterId(filter).orElseThrow());
    }

    @Test
    void fluidFilterTogglesBlacklistAndCanBeCleared() {
        FluidFilterCoverBehavior behavior = new FluidFilterCoverBehavior();
        SideAttachment filter = behavior.interact(
            AttachmentSide.NORTH,
            behavior.defaultAttachment(),
            AttachmentInteraction.configure(WATER, 4, 4, false)
        ).attachment();

        assertTrue(behavior.allowsFluidFill(AttachmentSide.NORTH, filter, WATER));
        assertFalse(behavior.allowsFluidDrain(AttachmentSide.NORTH, filter, LAVA));
        filter = behavior.interact(
            AttachmentSide.NORTH,
            filter,
            AttachmentInteraction.use(4, 4, false)
        ).attachment();
        assertEquals(ResourceFilterMode.BLACKLIST, behavior.mode(filter));
        assertFalse(behavior.allowsFluidFill(AttachmentSide.NORTH, filter, WATER));
        assertTrue(behavior.allowsFluidDrain(AttachmentSide.NORTH, filter, LAVA));
        assertTrue(behavior.allowsItemInsert(AttachmentSide.NORTH, filter, IRON));

        filter = behavior.interact(
            AttachmentSide.NORTH,
            filter,
            AttachmentInteraction.tool(
                ResourceFilterCoverBehavior.RESET_TOOL,
                0,
                0,
                false
            )
        ).attachment();
        assertTrue(behavior.filterId(filter).isEmpty());
        assertTrue(behavior.allowsFluidFill(AttachmentSide.NORTH, filter, WATER));
    }

    @Test
    void visualProjectionExcludesConfiguredResource() {
        ItemFilterCoverBehavior behavior = new ItemFilterCoverBehavior();
        SideAttachment filter = behavior.interact(
            AttachmentSide.UP,
            behavior.defaultAttachment(),
            AttachmentInteraction.configure(IRON, 0, 0, false)
        ).attachment();

        assertEquals(
            Map.of("mode", "whitelist"),
            behavior.visualState(filter).values()
        );
        assertFalse(behavior.visualState(filter).values().containsKey("filter"));
    }

    @Test
    void stoppedHostBlocksMatchingItemAndFluidWithoutChangingFilterMode() {
        ItemFilterCoverBehavior itemBehavior = new ItemFilterCoverBehavior();
        SideAttachment itemFilter = itemBehavior.interact(
            AttachmentSide.WEST,
            itemBehavior.defaultAttachment(),
            AttachmentInteraction.configure(IRON, 0, 0, false)
        ).attachment();
        assertFalse(itemBehavior.allowsItemInsert(
            AttachmentSide.WEST,
            itemFilter,
            IRON,
            AttachmentHostState.STOPPED
        ));
        assertEquals(ResourceFilterMode.WHITELIST, itemBehavior.mode(itemFilter));

        FluidFilterCoverBehavior fluidBehavior = new FluidFilterCoverBehavior();
        SideAttachment fluidFilter = fluidBehavior.interact(
            AttachmentSide.WEST,
            fluidBehavior.defaultAttachment(),
            AttachmentInteraction.configure(WATER, 0, 0, false)
        ).attachment();
        assertFalse(fluidBehavior.allowsFluidDrain(
            AttachmentSide.WEST,
            fluidFilter,
            WATER,
            AttachmentHostState.STOPPED
        ));
        assertEquals(ResourceFilterMode.WHITELIST, fluidBehavior.mode(fluidFilter));
    }

    @Test
    void malformedSavedFieldsFailClosed() {
        ItemFilterCoverBehavior behavior = new ItemFilterCoverBehavior();
        assertThrows(
            IllegalArgumentException.class,
            () -> behavior.validate(new SideAttachment(
                ItemFilterCoverBehavior.ID,
                AttachmentFields.of("filter", "not-an-id"),
                AttachmentFields.of("mode", "whitelist")
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> behavior.validate(new SideAttachment(
                ItemFilterCoverBehavior.ID,
                new AttachmentFields(Map.of("filter", IRON.toString(), "extra", "1")),
                AttachmentFields.of("mode", "whitelist")
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> behavior.validate(new SideAttachment(
                ItemFilterCoverBehavior.ID,
                AttachmentFields.empty(),
                AttachmentFields.of("mode", "invalid")
            ))
        );
        assertThrows(
            NullPointerException.class,
            () -> AttachmentInteraction.configure(null, 0, 0, false)
        );
    }
}
