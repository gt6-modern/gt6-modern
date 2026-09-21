// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.Optional;

/**
 * Validated lifecycle state of one bumblebee item stack.
 *
 * <p>Behavioral port of the {@code gregtech.items.MultiItemBumbles} item-state transitions
 * (pinned legacy {@code 3703e403}): a stack is (species, caste, scanned). The legacy
 * transitions are {@code bumbleScan} (unscanned gains the scanned bit),
 * {@code bumbleKill} (anything becomes its species' dead caste) and {@code bumbleCrown}
 * (anything becomes its species' queen caste); scanned and dead-ness persist across the
 * transitions. This class adds validation so malformed (species, caste, scanned) triples
 * cannot exist; the legacy per-item "larva" caste does not exist in the pinned source —
 * the castes are drone/princess/queen/dead.</p>
 */
public record BumbleItemState(int speciesId, int caste, boolean scanned) {

    public BumbleItemState {
        if (!BumbleSpeciesCatalog.exists(speciesId)) {
            throw new IllegalArgumentException("Unknown bumble species id: " + speciesId);
        }
        if (caste != BumbleMeta.DRONE && caste != BumbleMeta.PRINCESS
            && caste != BumbleMeta.QUEEN && caste != BumbleMeta.DEAD) {
            throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        }
    }

    public static BumbleItemState of(int speciesId, int caste) {
        return new BumbleItemState(speciesId, caste, false);
    }

    /** Parses a legacy-style meta ({@code speciesBase + variant}); rejects other variants. */
    public static Optional<BumbleItemState> fromMeta(int meta) {
        int variant = BumbleMeta.variant(meta);
        int caste = BumbleMeta.caste(meta);
        if (variant != BumbleMeta.DRONE && variant != BumbleMeta.PRINCESS
            && variant != BumbleMeta.QUEEN && variant != BumbleMeta.DEAD
            && variant != BumbleMeta.DRONE + BumbleMeta.SCANNED_BIT
            && variant != BumbleMeta.PRINCESS + BumbleMeta.SCANNED_BIT
            && variant != BumbleMeta.QUEEN + BumbleMeta.SCANNED_BIT
            && variant != BumbleMeta.DEAD + BumbleMeta.SCANNED_BIT) {
            return Optional.empty();
        }
        int speciesId = meta - variant;
        if (!BumbleSpeciesCatalog.exists(speciesId)) {
            return Optional.empty();
        }
        return Optional.of(new BumbleItemState(speciesId, caste, BumbleMeta.isScanned(meta)));
    }

    /** The legacy meta this state corresponds to. */
    public int toMeta() {
        return speciesId + caste + (scanned ? BumbleMeta.SCANNED_BIT : 0);
    }

    /** Legacy {@code bumbleScan}: only an unscanned stack can be scanned. */
    public Optional<BumbleItemState> scan() {
        return scanned ? Optional.empty() : Optional.of(new BumbleItemState(speciesId, caste, true));
    }

    /** Legacy {@code bumbleKill}: a living bee dies; a dead one cannot die again. */
    public Optional<BumbleItemState> kill() {
        return caste == BumbleMeta.DEAD
            ? Optional.empty()
            : Optional.of(new BumbleItemState(speciesId, BumbleMeta.DEAD, scanned));
    }

    /** Legacy {@code bumbleCrown}: a non-queen becomes the queen; a queen stays a queen. */
    public Optional<BumbleItemState> crown() {
        return caste == BumbleMeta.QUEEN
            ? Optional.empty()
            : Optional.of(new BumbleItemState(speciesId, BumbleMeta.QUEEN, scanned));
    }

    public boolean isDead() {
        return caste == BumbleMeta.DEAD;
    }

    /** Legacy {@code bumbleEqual}: identity is the species, regardless of caste or scan. */
    public boolean sameSpecies(BumbleItemState other) {
        return speciesId == other.speciesId;
    }
}
