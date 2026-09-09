// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

/** One commit lock for the three legacy/universal views of a server recipe reload. */
final class ProcessingRecipePublication {
    static final Object LOCK = new Object();
    private ProcessingRecipePublication() {}
}
