// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

/** Platform-neutral canonical solid color metadata. */
public record RgbaColor(int red, int green, int blue, int alpha) {
    public RgbaColor {
        validateChannel("red", red);
        validateChannel("green", green);
        validateChannel("blue", blue);
        validateChannel("alpha", alpha);
    }

    private static void validateChannel(String name, int value) {
        if (value < 0 || value > 255) {
            throw new IllegalArgumentException(name + " channel must be between 0 and 255");
        }
    }
}
