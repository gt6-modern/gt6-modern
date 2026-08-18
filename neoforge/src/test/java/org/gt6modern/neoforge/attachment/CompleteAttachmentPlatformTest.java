// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class CompleteAttachmentPlatformTest {
    @Test
    void registryContainsEveryCatalogBehaviorAndKeepsSpecializedImplementations() {
        assertEquals(83, Gt6Attachments.REGISTRY.behaviors().size());
        assertEquals(
            Gt6Attachments.REDSTONE_EMITTER,
            Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("redstone_emitter_cover"))
        );
        assertEquals(
            Gt6Attachments.ITEM_FILTER,
            Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("item_filter_cover"))
        );
    }

    @Test
    void everyCatalogCoverItemResolvesToItsExactBehavior() {
        Gt6Attachments.CATALOG.itemBackedEntries().forEach(entry -> {
            ResourceLocation itemId = ResourceLocation.parse(entry.itemId().orElseThrow().toString());
            ItemStack stack = new ItemStack(Gt6Items.catalogStandaloneItems().get(itemId).get());
            assertEquals(entry.id(), SideAttachmentInteractions.behaviorForItem(stack).id());
        });
    }

    @Test
    void genericHostFailsClosedForSpecializedCapabilities() {
        SideAttachmentHost host = () -> new SideAttachmentComponent(
            Gt6Attachments.REGISTRY, () -> { }
        );
        assertTrue(host.supportsAttachment(AttachmentHostRequirement.ANY_TICKING));
        assertTrue(host.supportsAttachment(AttachmentHostRequirement.RUNNING_STATE));
        assertFalse(host.supportsAttachment(AttachmentHostRequirement.FLUID));
        assertFalse(host.supportsAttachment(AttachmentHostRequirement.ENERGY_CAPACITOR));
    }
}
