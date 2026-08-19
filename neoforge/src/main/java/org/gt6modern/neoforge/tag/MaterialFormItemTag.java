// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import java.util.Objects;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;

/** One approved material/form registration and its interoperability Item tag. */
public record MaterialFormItemTag(
    MaterialFormRegistration registration,
    TagKey<Item> tag
) {
    public MaterialFormItemTag {
        Objects.requireNonNull(registration, "registration");
        Objects.requireNonNull(tag, "tag");
        TagKey<Item> expected = MaterialFormTagNames.itemTag(registration.variant());
        if (!expected.equals(tag)) {
            throw new IllegalArgumentException(
                "Material/form Item tag must follow the canonical naming rule: "
                    + expected.location()
            );
        }
    }
}
