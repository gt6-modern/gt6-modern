// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

/**
 * One semantic bumblebee: (species, caste, scanned) plus its gene payload.
 *
 * <p>Modern semantic state replacing the legacy {@code speciesId * 10 + variant} meta
 * plus the NBT gene tag (pinned legacy {@code 3703e403}); the legacy meta arithmetic is
 * kept reachable through {@link #meta()} so the pure breeding/combat tables stay
 * reusable. An absent gene payload never reaches the machine: the platform resolves a
 * missing payload to fresh random outsider-plains genes before handing a bee to the
 * logic (legacy {@code Util.getBumbleTag} fallback).</p>
 */
public record BumbleBee(int speciesId, int caste, boolean scanned, BumbleGenes genes) {

    public BumbleBee {
        if (!BumbleSpeciesCatalog.exists(speciesId)) {
            throw new IllegalArgumentException("Unknown bumble species id: " + speciesId);
        }
        if (caste != BumbleMeta.DRONE && caste != BumbleMeta.PRINCESS
            && caste != BumbleMeta.QUEEN && caste != BumbleMeta.DEAD) {
            throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        }
        java.util.Objects.requireNonNull(genes, "genes");
    }

    /** The legacy meta ({@code species * 10 + caste + scannedBit}) of this bee. */
    public int meta() {
        return speciesId + caste + (scanned ? BumbleMeta.SCANNED_BIT : 0);
    }

    public boolean isDrone() {
        return caste == BumbleMeta.DRONE;
    }

    public boolean isPrincess() {
        return caste == BumbleMeta.PRINCESS;
    }

    public boolean isQueen() {
        return caste == BumbleMeta.QUEEN;
    }

    public boolean isDead() {
        return caste == BumbleMeta.DEAD;
    }

    public boolean sameSpecies(BumbleBee other) {
        return speciesId == other.speciesId;
    }

    /** Copies this bee with a different caste (legacy {@code bumbleCrown}/{@code bumbleKill} carrier). */
    public BumbleBee withCaste(int newCaste) {
        return new BumbleBee(speciesId, newCaste, scanned, genes);
    }

    /** Copies this bee with a different species (legacy {@code bumbleMutate}/combine carrier). */
    public BumbleBee withSpecies(int newSpeciesId) {
        return new BumbleBee(newSpeciesId, caste, scanned, genes);
    }

    /** Legacy {@code bumbleKill}: a living bee becomes its species' dead caste. */
    public BumbleBee kill() {
        return isDead() ? this : withCaste(BumbleMeta.DEAD);
    }

    /** Legacy {@code bumbleCrown}: becomes the queen caste of its species. */
    public BumbleBee crown() {
        return isQueen() ? this : withCaste(BumbleMeta.QUEEN);
    }
}
