// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * #442: {@code LegacyMaterialParser} is 771 lines of deliberately narrow, fail-closed parsing,
 * and its rejection paths had no dedicated case — the only coverage was a generator smoke test
 * that runs it over the real pinned source. A fail-closed parser whose rejections are never
 * exercised is indistinguishable from one that silently accepts garbage.
 *
 * <p>Each case feeds a shape the legacy file does not contain and asserts the specific
 * rejection, so a future relaxation of the parser has to break a test rather than quietly widen
 * what it accepts.</p>
 */
class LegacyMaterialParserRejectionTest {
    /** A declaration in the shape the pinned {@code MT.java} actually uses. */
    private static final String VALID =
        "public static final OreDictMaterial MT_TEST = create(1, \"MT_TEST\");";

    @Test
    void aValidMinimalDeclarationParses() {
        var catalog = LegacyMaterialParser.parse(VALID);
        assertEquals(1, catalog.materials().size(),
            "the baseline must parse, otherwise the rejection cases below prove nothing");
    }

    @Test
    void unterminatedDeclarationIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial MT_TEST = create(1, \"MT_TEST\")"));
        assertTrue(failure.getMessage().contains("Unterminated OreDictMaterial declaration"),
            failure.getMessage());
    }

    /** A body that is neither an assignment nor a bare symbol is not guessable. */
    @Test
    void unsupportedDeclarationShapeIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial 123bad, MT_TEST = create(1, \"MT_TEST\");"));
        assertTrue(failure.getMessage().contains("Unsupported material declaration"),
            failure.getMessage());
    }

    @Test
    void duplicateCanonicalSymbolIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(VALID + "\n" + VALID));
        assertTrue(failure.getMessage().contains("Duplicate canonical material symbol"),
            failure.getMessage());
    }

    /** A bare symbol naming something the file never defines is a dangling reference. */
    @Test
    void unresolvedBareSymbolIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                VALID + "\npublic static final OreDictMaterial MT_TEST, MT_MISSING;"));
        assertTrue(failure.getMessage().contains("Unresolved bare material declaration"),
            failure.getMessage());
    }

    /**
     * An alias whose right-hand side is neither a known symbol nor an external dotted
     * reference cannot be classified, and must not be assumed MIGRATED.
     */
    @Test
    void unresolvableAliasIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                VALID + "\npublic static final OreDictMaterial MT_ALIAS = \"not a reference\";"));
        assertTrue(failure.getMessage().contains("Unresolved material alias"),
            failure.getMessage());
    }

    /** A zero-argument call whose name is neither a helper nor a known factory is not guessable. */
    @Test
    void unknownZeroArgumentHelperIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial MT_TEST = nosuchhelper();"));
        assertTrue(failure.getMessage().contains("Unknown zero-argument material helper"),
            failure.getMessage());
    }

    /** A factory name in the material-name slot must still be a string literal. */
    @Test
    void nonLiteralMaterialNameIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial MT_TEST = custom(name);"));
        assertTrue(failure.getMessage().contains("Material name is not a string literal"),
            failure.getMessage());
    }

    /** A trailing identifier that is not a property call is not a chain this parser understands. */
    @Test
    void malformedPropertyCallIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial MT_TEST = create(1, \"MT_TEST\").broken;"));
        assertTrue(failure.getMessage().contains("Malformed property call"),
            failure.getMessage());
    }

    /** Junk after a balanced factory call must be rejected, not silently dropped. */
    @Test
    void unexpectedExpressionTailIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial MT_TEST = create(1, \"MT_TEST\") trailing;"));
        assertTrue(failure.getMessage().contains("Unexpected material expression tail"),
            failure.getMessage());
    }
}
