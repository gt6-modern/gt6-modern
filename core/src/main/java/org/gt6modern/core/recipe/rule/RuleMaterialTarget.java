// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;

public record RuleMaterialTarget(MaterialId materialId, MaterialAmount amount) {}
