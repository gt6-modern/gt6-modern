// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;

/** Deterministic tag catalog for all approved starter material/form entries. */
public final class StarterMaterialFormTags {
    private static final List<MaterialFormItemTag> ENTRIES = build();

    private StarterMaterialFormTags() {
    }

    public static List<MaterialFormItemTag> entries() {
        return ENTRIES;
    }

    private static List<MaterialFormItemTag> build() {
        List<MaterialFormItemTag> entries = new ArrayList<>();
        Map<TagKey<Item>, MaterialFormRegistration> tags = new HashMap<>();
        for (MaterialFormRegistration registration
                : StarterRegistrationPlan.materialFormItems()) {
            TagKey<Item> tag = MaterialFormTagNames.itemTag(registration.variant());
            MaterialFormRegistration duplicate = tags.putIfAbsent(tag, registration);
            if (duplicate != null) {
                throw new IllegalStateException(
                    "Duplicate starter material/form tag " + tag.location() + " for "
                        + duplicate.variant() + " and " + registration.variant()
                );
            }
            entries.add(new MaterialFormItemTag(registration, tag));
        }
        return List.copyOf(entries);
    }
}
