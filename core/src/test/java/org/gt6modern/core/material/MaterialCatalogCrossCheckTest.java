// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S7 (issue #283): directional cross-check between the runtime starter registry and the
 * content catalog.
 *
 * <p>The two data sets are deliberately <em>not</em> compared for equality: the registry is the
 * runtime starter subset (258 materials) while {@link CompleteContentCatalog} is the full form and
 * variant catalog, and {@link MaterialCatalog} holds the legacy identity rows. What must hold is
 * the directional claim that a material which <em>declares</em> a capability through a semantic tag
 * actually carries the matching form path in the content catalog. A material tagged
 * {@link MaterialTags#ORE_FORMS} without an {@code ore} variant is exactly the kind of
 * cross-catalog drift this slice exists to make visible, and {@link MaterialTags} documents the
 * plain ore form as the input the host derives world ore blocks from.
 *
 * <p>Only tag-to-form mappings proven to hold across the whole registry are locked here; the
 * remaining candidates and the counterexamples they produced are recorded in the slice report. That
 * boundary is D158: the three material data sets have distinct authorities and cross-catalog checks
 * are directional only. The divergences measured while establishing it (three id divergences and
 * eight unsupported tag declarations) are tracked in issue #348, and are deliberately not
 * allow-listed, skipped or masked here, so a divergence that later reaches one of these mappings
 * keeps failing loudly.
 */
class MaterialCatalogCrossCheckTest {
    private static final String ORE_FORM_PATH = "ore";
    private static final String GEM_FORM_PATH = "gem";

    @Test
    void everyRegistryMaterialTaggedWithOreFormsCarriesTheOreFormInTheContentCatalog() {
        assertTagIsBackedByFormPath(MaterialTags.ORE_FORMS, ORE_FORM_PATH);
    }

    @Test
    void everyRegistryMaterialTaggedWithGemFormsCarriesTheGemFormInTheContentCatalog() {
        assertTagIsBackedByFormPath(MaterialTags.GEM_FORMS, GEM_FORM_PATH);
    }

    private static void assertTagIsBackedByFormPath(MaterialTag tag, String formPath) {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        List<String> offenders = new ArrayList<>();
        int checked = 0;
        for (Material material : registry.values()) {
            if (!material.hasTag(tag)) {
                continue;
            }
            checked++;
            if (!content.supports(material.id(), formPath)) {
                offenders.add(material.id().toString());
            }
        }
        assertTrue(checked > 0,
            "no registry material carries " + tag + ", so this check would be vacuous");
        assertTrue(offenders.isEmpty(),
            "every material tagged " + tag + " must carry the '" + formPath + "' form path in "
                + CompleteContentCatalog.RESOURCE + " (checked " + checked + "); missing for: "
                + offenders);
    }
}
