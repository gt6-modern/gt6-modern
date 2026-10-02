// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Single authority for the reviewed form item-key protocol (issue #287): both directions of the
 * {@code gt6modern:form_<form_path>} mapping and the material component encoding.
 *
 * <p>A form item's identity is {@code gt6modern:form_<form_path>} and its material component value
 * is the quoted material id {@code "<material_id>"}. These strings were previously concatenated
 * independently at each consumer, where a format change would silently break matching; the forward
 * operation builds them here and {@link #isFormPath}/{@link #formPathOf} decode them here, so no
 * caller needs to spell {@link #FORM_PATH_PREFIX} itself
 * ({@code FormKeyPrefixAuthorityGuardTest} enforces that).</p>
 */
public final class MaterialFormKeys {
    /** Registry-path prefix of every reviewed form item. */
    public static final String FORM_PATH_PREFIX = "form_";

    private static final NamespacedId MATERIAL_ID_COMPONENT =
        NamespacedId.parse("gt6modern:material_id");

    private MaterialFormKeys() {
    }

    /** Item id of the reviewed form item {@code gt6modern:form_<formPath>}. */
    public static NamespacedId formItemId(String formPath) {
        return NamespacedId.parse("gt6modern:" + FORM_PATH_PREFIX + formPath);
    }

    /** True when {@code registryPath} carries the reviewed form-item prefix. */
    public static boolean isFormPath(String registryPath) {
        return Objects.requireNonNull(registryPath, "registryPath").startsWith(FORM_PATH_PREFIX);
    }

    /**
     * Form path encoded in a reviewed form registry path: {@code form_small_dust} yields
     * {@code small_dust}.
     *
     * <p>Takes a registry <em>path</em> only, never a full id. A full id such as
     * {@code gt6modern:form_small_dust} is rejected rather than sliced, and so is a path that merely
     * contains the prefix somewhere else (for example {@code reform_x}).
     *
     * <p>Fails closed: a path without the prefix throws instead of returning the input unchanged.
     * The bare prefix ({@code form_} with no form path after it) decodes to the empty string, which
     * is what the previous hand-written {@code substring} produced and which callers already treat
     * as "not a form".
     *
     * @throws NullPointerException if {@code registryPath} is null
     * @throws IllegalArgumentException if {@code registryPath} does not start with
     *     {@link #FORM_PATH_PREFIX}
     */
    public static String formPathOf(String registryPath) {
        Objects.requireNonNull(registryPath, "registryPath");
        if (!isFormPath(registryPath)) {
            throw new IllegalArgumentException("Not a reviewed form path: " + registryPath);
        }
        return registryPath.substring(FORM_PATH_PREFIX.length());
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
