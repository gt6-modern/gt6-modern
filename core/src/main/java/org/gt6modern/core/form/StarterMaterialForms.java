// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Set;
import org.gt6modern.core.material.MaterialTags;

/** Starter GT6 form catalog selected for the first ore-to-metal processing slice. */
public final class StarterMaterialForms {
    public static final MaterialForm ORE = form("ore", MaterialTags.ORE_FORMS);
    public static final MaterialForm CRUSHED = form("crushed", MaterialTags.ORE_FORMS);
    public static final MaterialForm DUST = form("dust", MaterialTags.DUST_FORMS);
    public static final MaterialForm SMALL_DUST = form("small_dust", MaterialTags.DUST_FORMS);
    public static final MaterialForm TINY_DUST = form("tiny_dust", MaterialTags.DUST_FORMS);
    public static final MaterialForm INGOT = form("ingot", MaterialTags.INGOT_FORMS);
    public static final MaterialForm NUGGET = form("nugget", MaterialTags.INGOT_FORMS);

    private StarterMaterialForms() {
    }

    private static MaterialForm form(
        String path,
        org.gt6modern.core.material.MaterialTag requiredTag
    ) {
        return new MaterialForm(MaterialFormId.gt6Modern(path), Set.of(requiredTag));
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
