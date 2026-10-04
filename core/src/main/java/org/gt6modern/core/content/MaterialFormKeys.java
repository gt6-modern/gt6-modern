// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Single factory for the reviewed form item-key protocol (issue #287).
 *
 * <p>A form item's identity is {@code gt6modern:form_<form_path>} and its
 * material component value is the quoted material id {@code "<material_id>"}.
 * These strings were previously concatenated independently at each consumer,
 * where a format change would silently break matching. Producing them here
 * keeps the protocol byte-identical everywhere.</p>
 */
public final class MaterialFormKeys {
    /** Registry-path prefix of every reviewed form item. */
    public static final String FORM_PATH_PREFIX = "form_";

    private static final NamespacedId MATERIAL_ID_COMPONENT =
        NamespacedId.parse("gt6modern:material_id");

    private MaterialFormKeys() {
    }

    /**
     * Item id of the reviewed form item {@code gt6modern:form_<formPath>}.
     *
     * <p>{@code formPath} must be the lowercase {@code snake_case} catalogue path
     * (for example {@code dust_small}), never a registry-dialect alias such as
     * {@code small_dust}; see AGENTS.md "Resource paths and form names".
     */
    public static NamespacedId formItemId(String formPath) {
        return NamespacedId.parse("gt6modern:" + FORM_PATH_PREFIX + formPath);
    }

    /** The permanently required modern identity component key. */
    public static NamespacedId materialIdComponent() {
        return MATERIAL_ID_COMPONENT;
    }

    /** Exact component value encoding a material id: a quoted string. */
    public static String quotedMaterialId(MaterialId materialId) {
        return "\"" + materialId + "\"";
    }

    /** Exact component value encoding a material id: a quoted string. */
    public static String quotedMaterialId(String materialId) {
        return "\"" + materialId + "\"";
    }
}
