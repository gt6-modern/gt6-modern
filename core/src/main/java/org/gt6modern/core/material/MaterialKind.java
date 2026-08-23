// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

/** Broad composition category required by the starter material model. */
public enum MaterialKind {
    ELEMENT,
    ALLOY,
    /**
     * Fixed-composition-free material (T127G coal-family extension): legacy factory
     * definitions without a {@code setMcfg}/{@code uumMcfg} composition, e.g. MT.Asphalt.
     * Semantically a plain named material whose decomposition surface is undefined.
     */
    SIMPLE
}
