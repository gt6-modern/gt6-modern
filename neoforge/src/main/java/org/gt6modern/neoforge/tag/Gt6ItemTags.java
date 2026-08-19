// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime tag-reload audit for starter recipe identities. */
public final class Gt6ItemTags {
    private Gt6ItemTags() {
    }

    public static void bootstrap() {
        NeoForge.EVENT_BUS.addListener(Gt6ItemTags::onTagsUpdated);
    }

    private static void onTagsUpdated(TagsUpdatedEvent event) {
        validateRegisteredItemTags();
    }

    private static void validateRegisteredItemTags() {
        for (MaterialFormItemTag entry : StarterMaterialFormTags.entries()) {
            ItemStack stack = new ItemStack(
                Gt6Items.materialFormItems().get(entry.registration().itemId()).get()
            );
            MaterialFormVariant actual = MaterialFormTagResolver.resolve(stack)
                .orElseThrow(() -> new IllegalStateException(
                    "Starter Item is missing its material/form tag: "
                        + entry.registration().itemId() + " -> " + entry.tag().location()
                ));
            if (!entry.registration().variant().equals(actual)) {
                throw new IllegalStateException(
                    "Starter Item tag resolved to the wrong core identity: "
                        + entry.registration().itemId() + " -> " + actual
                );
            }
        }
    }
}
