// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.persistence;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Single SHA-256 entry point for content identity and provenance checks.
 *
 * <p>Issue #279 measured 43 copies of {@code private static String sha256} across
 * {@code tools/} and {@code neoforge/} (50 by the time this was written), each a
 * {@code MessageDigest}-plus-{@code HexFormat} pair differing only in which unchecked
 * exception it threw. Duplicating the algorithm is not the risk by itself - the risk is
 * that one copy silently changes encoding (UTF-8 vs platform charset, upper vs lower hex)
 * and then two ledgers disagree about the same bytes.</p>
 *
 * <p>The three entry points state their contract explicitly: {@link #sha256(byte[])}
 * returns lowercase hexadecimal over the exact bytes supplied; {@link #sha256Upper(byte[])}
 * returns uppercase hexadecimal over those bytes (some committed ledgers store uppercase);
 * and {@link #sha256Utf8(String)} encodes the text as UTF-8 and returns lowercase hex.</p>
 */
public final class Digests {
    private static final HexFormat HEX = HexFormat.of();

    private Digests() {}

    /** SHA-256 of {@code bytes} as lowercase hex. */
    public static String sha256(byte[] bytes) {
        try {
            return HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by Java 21", impossible);
        }
    }

    /**
     * SHA-256 of {@code bytes} as <b>uppercase</b> hex.
     *
     * <p>Some committed ledgers (for example {@code PXL-PIXEL-LOCK.tsv}) store uppercase
     * digests. Mixing cases between a ledger and its verifier makes every row look stale, so
     * the case is an explicit part of the contract rather than a formatting detail: a caller
     * that compares against an existing ledger must use this overload.</p>
     */
    public static String sha256Upper(byte[] bytes) {
        try {
            return HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
                .toUpperCase(java.util.Locale.ROOT);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by Java 21", impossible);
        }
    }

    /** SHA-256 of the UTF-8 bytes of {@code text} as lowercase hex. */
    public static String sha256Utf8(String text) {
        return sha256(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
