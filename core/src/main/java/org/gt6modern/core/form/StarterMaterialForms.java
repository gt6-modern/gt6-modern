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
    // T127G coal-family extension. Legacy OP.java L136: crushedTiny = 9*U72, conditioned on
    // the same ORES condition as the plain crushed prefix (9*U8 above); nine tiny items
    // therefore carry exactly one crushed item's material amount.
    public static final MaterialForm CRUSHED_TINY = exactForm(
        "crushed_tiny", MaterialTags.ORE_FORMS, MaterialAmount.ofWholeFraction(9, 72)
    );
    // T127F batch D2 catalog extension. Legacy OreDictPrefix material stats (OP.java L137-140):
    // crushedPurified = 10*U8, crushedPurifiedTiny = 10*U72, crushedCentrifuged = 11*U8,
    // crushedCentrifugedTiny = 11*U72 (U = one material unit; the plain crushed prefix above is
    // 9*U8). Tiny variants are the familiar /9 splits of their base prefix.
    public static final MaterialForm CRUSHED_PURIFIED = exactForm(
        "crushed_purified", MaterialTags.ORE_PROCESSING, MaterialAmount.ofWholeFraction(10, 8)
    );
    public static final MaterialForm CRUSHED_PURIFIED_TINY = exactForm(
        "crushed_purified_tiny", MaterialTags.ORE_PROCESSING, MaterialAmount.ofWholeFraction(10, 72)
    );
    public static final MaterialForm CRUSHED_CENTRIFUGED = exactForm(
        "crushed_centrifuged", MaterialTags.ORE_PROCESSING, MaterialAmount.ofWholeFraction(11, 8)
    );
    public static final MaterialForm CRUSHED_CENTRIFUGED_TINY = exactForm(
        "crushed_centrifuged_tiny", MaterialTags.ORE_PROCESSING, MaterialAmount.ofWholeFraction(11, 72)
    );
    public static final MaterialForm DUST = exactForm(
        "dust", MaterialTags.DUST_FORMS, MaterialAmount.ONE_WHOLE
    );
    public static final MaterialForm DUST_DIV72 = exactForm(
        "dust_div72", MaterialTags.DUST_FORMS, MaterialAmount.ofWholeFraction(1, 72)
    );
    public static final MaterialForm SMALL_DUST = exactForm(
        "small_dust", MaterialTags.DUST_FORMS, MaterialAmount.ofWholeFraction(1, 4)
    );
    public static final MaterialForm TINY_DUST = exactForm(
        "tiny_dust", MaterialTags.DUST_FORMS, MaterialAmount.ofWholeFraction(1, 9)
    );
    public static final MaterialForm GEM = exactForm(
        "gem", MaterialTags.GEM_FORMS, MaterialAmount.ONE_WHOLE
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
        registry.register(CRUSHED_TINY);
        registry.register(CRUSHED_PURIFIED);
        registry.register(CRUSHED_PURIFIED_TINY);
        registry.register(CRUSHED_CENTRIFUGED);
        registry.register(CRUSHED_CENTRIFUGED_TINY);
        registry.register(DUST);
        registry.register(DUST_DIV72);
        registry.register(SMALL_DUST);
        registry.register(TINY_DUST);
        registry.register(GEM);
        registry.register(INGOT);
        registry.register(NUGGET);
        return registry;
    }
}
