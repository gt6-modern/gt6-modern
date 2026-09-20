// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

/** Meaning of the signed size field in one legacy GT6 energy packet. */
public enum EnergySizeMeaning {
    VOLTAGE,
    ROTATION_SPEED,
    PUSH_PULL,
    IRRELEVANT,
    BEAM_STRENGTH
}
