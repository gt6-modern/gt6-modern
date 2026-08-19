// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialTag;
import org.gt6modern.core.material.MaterialTags;

/** Starter GT6 form catalog selected for the first ore-to-metal processing slice. */
public final class StarterMaterialForms {
    public static final MaterialForm ORE = unknownAmountForm("ore", MaterialTags.ORE_FORMS);
    public static final MaterialForm CRUSHED = exactForm(
        "crushed", MaterialTags.ORE_FORMS, MaterialAmount.ofWholeFraction(9, 8)
    );
    public static final MaterialForm DUST = exactForm(
        "dust", MaterialTags.DUST_FORMS, MaterialAmount.ONE_WHOLE
    );
    public static final MaterialForm SMALL_DUST = exactForm(
        "small_dust", MaterialTags.DUST_FORMS, MaterialAmount.ofWholeFraction(1, 4)
    );
    public static final MaterialForm TINY_DUST = exactForm(
        "tiny_dust", MaterialTags.DUST_FORMS, MaterialAmount.ofWholeFraction(1, 9)
    );
    public static final MaterialForm INGOT = exactForm(
        "ingot", MaterialTags.INGOT_FORMS, MaterialAmount.ONE_WHOLE
    );
    public static final MaterialForm NUGGET = exactForm(
        "nugget", MaterialTags.INGOT_FORMS, MaterialAmount.ofWholeFraction(1, 9)
    );

    private StarterMaterialForms() {
    }

    private static MaterialForm exactForm(
        String path,
        MaterialTag requiredTag,
        MaterialAmount materialPerItem
    ) {
        return new MaterialForm(
            MaterialFormId.gt6Modern(path),
            Set.of(requiredTag),
            Optional.of(materialPerItem)
        );
    }

    private static MaterialForm unknownAmountForm(String path, MaterialTag requiredTag) {
        return new MaterialForm(
            MaterialFormId.gt6Modern(path),
            Set.of(requiredTag),
            Optional.empty()
        );
    }

    public static MaterialFormRegistry createRegistry() {
        MaterialFormRegistry registry = new MaterialFormRegistry();
        registry.register(ORE);
        registry.register(CRUSHED);
        registry.register(DUST);
        registry.register(SMALL_DUST);
        registry.register(TINY_DUST);
        registry.register(INGOT);
        registry.register(NUGGET);
        return registry;
    }
}
