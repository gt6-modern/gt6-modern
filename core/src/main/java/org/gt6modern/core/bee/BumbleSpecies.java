// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

/**
 * One bumblebee species of the legacy catalog.
 *
 * <p>Behavioral port of {@code gregtech.items.MultiItemBumbles.addItems} (pinned legacy
 * {@code 3703e403}). {@code id} is the legacy species base meta ({@code speciesId * 10});
 * {@code family} is the legacy product family {@code meta / 100}; {@code name} doubles as
 * the stable identifier basis (registry path / translation key), not as a localized value.</p>
 */
public record BumbleSpecies(int id, String name, String flavor) {

    /** Legacy product family {@code id / 100}. */
    public int family() {
        return id / 100;
    }

    /** Stable lowercase path form of the species name (identifier, not display text). */
    public String path() {
        StringBuilder path = new StringBuilder(name.length());
        boolean underscore = true;
        for (char character : name.toLowerCase().toCharArray()) {
            if (character >= 'a' && character <= 'z' || character >= '0' && character <= '9') {
                path.append(character);
                underscore = false;
            } else if (!underscore) {
                path.append('_');
                underscore = true;
            }
        }
        while (path.length() > 0 && path.charAt(path.length() - 1) == '_') {
            path.setLength(path.length() - 1);
        }
        return path.toString();
    }
}
