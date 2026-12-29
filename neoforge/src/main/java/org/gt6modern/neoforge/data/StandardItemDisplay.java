// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * B10 (D209): the standard block-item display transforms every full-cube block model inherits
 * through {@code minecraft:block/block}. A model whose root is a parentless element model
 * inherits none, so an item model pointing at it would render untransformed in the GUI, on the
 * ground and in the hand. Item models that cannot add a parent to the world block model add
 * this standard display set on the item model instead: an item model's own display entry takes
 * precedence over its parent's, while the geometry still comes from the parent.
 *
 * <p>Values are copied from the vanilla {@code minecraft:block/block} model of 1.21.1.</p>
 */
final class StandardItemDisplay {
    private static final String BLOCK_DISPLAY = """
        {
          "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
          "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
          "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
          "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
          "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]},
          "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.40, 0.40, 0.40]}
        }
        """;

    private StandardItemDisplay() {
    }

    /** A fresh copy of the standard block-item display object. */
    static JsonObject display() {
        return JsonParser.parseString(BLOCK_DISPLAY).getAsJsonObject();
    }
}
