// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;

/** Material units in a thermal vessel; the temperature determines its phase. */
public record MoltenMaterialState(MaterialId materialId, MaterialAmount amount) {}
