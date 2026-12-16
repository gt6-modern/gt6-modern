// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Fixed expected digests for the three {@link Digests} entry points (#279). */
class DigestsTest {
    private static final String EMPTY =
        "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final String ABC =
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    private static final String NON_ASCII =
        "f8d3be818f7974c42595ec6cda8d2c93d663e23e7f0c371e62e0a5bcc841845f";

    @Test
    void sha256Utf8HashesTheUtf8BytesOfTheText() {
        assertEquals(EMPTY, Digests.sha256Utf8(""));
        assertEquals(ABC, Digests.sha256Utf8("abc"));
        assertEquals(NON_ASCII, Digests.sha256Utf8("Gr\u00fc\u00dfe-\u4e16\u754c"));
        assertEquals(Digests.sha256("abc".getBytes(StandardCharsets.UTF_8)),
            Digests.sha256Utf8("abc"), "the text overload must be the UTF-8 byte form");
    }

    @Test
    void sha256UpperIsTheUppercaseFormOfTheSameDigest() {
        assertEquals(ABC, Digests.sha256("abc".getBytes(StandardCharsets.UTF_8)));
        assertEquals(ABC.toUpperCase(Locale.ROOT),
            Digests.sha256Upper("abc".getBytes(StandardCharsets.UTF_8)));
        assertEquals(EMPTY.toUpperCase(Locale.ROOT), Digests.sha256Upper(new byte[0]));
    }
}
