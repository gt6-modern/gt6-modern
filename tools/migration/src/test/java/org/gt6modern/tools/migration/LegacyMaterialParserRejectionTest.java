// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link LegacyMaterialParser}'s fail-closed rejection paths (ISSUE #442:
 * the parser is only reached through the generator's smoke test, so its rejections had no
 * dedicated assertions). */
class LegacyMaterialParserRejectionTest {
    private static IllegalArgumentException rejected(String source) {
        return assertThrows(IllegalArgumentException.class, () -> LegacyMaterialParser.parse(source));
    }

    @Test
    void unterminatedDeclarationIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = ");
        assertTrue(failure.getMessage().contains("Unterminated OreDictMaterial declaration"),
                failure.getMessage());
    }

    @Test
    void emptyAliasTargetIsRejected() {
        // ASSIGNMENT's \s* backtracks so .+? captures the single space: the row reaches the alias
        // path with a blank expression. The runtime message observed in the container run is
        // "Unresolved material alias MT.A = " — pinned here, not inferred from the regex alone.
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = ;");
        assertTrue(failure.getMessage().contains("Unresolved material alias"),
                failure.getMessage());
    }

    @Test
    void nonEmptyUnresolvedAliasTargetIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = Missing;");
        assertTrue(failure.getMessage().contains("Unresolved material alias"),
                failure.getMessage());
    }

    @Test
    void bareDeclarationWithoutADefinitionIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A;");
        assertTrue(failure.getMessage().contains("Unresolved bare material declaration"),
                failure.getMessage());
    }
    @Test
    void unbalancedFactoryCallIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = mt(1;");
        assertTrue(failure.getMessage().contains("Unterminated OreDictMaterial declaration"),
                failure.getMessage());
    }

    @Test
    void unterminatedNestedMaterialClassIsRejected() {
        IllegalArgumentException failure = rejected("public static class Inner {");
        assertTrue(failure.getMessage().contains("Unterminated nested material class"),
                failure.getMessage());
    }

    @Test
    void unterminatedHelperParametersAreRejected() {
        IllegalArgumentException failure = rejected("static OreDictMaterial helper(");
        assertTrue(failure.getMessage().contains("Unterminated material helper parameters"),
                failure.getMessage());
    }
    @Test
    void unterminatedHelperBodyIsRejected() {
        IllegalArgumentException failure = rejected("static OreDictMaterial helper() {");
        assertTrue(failure.getMessage().contains("Unterminated material helper body"),
                failure.getMessage());
    }

    @Test
    void unterminatedHelperReturnIsRejected() {
        IllegalArgumentException failure = rejected(
                "static OreDictMaterial helper() { return mt(1, \"X\") }");
        assertTrue(failure.getMessage().contains("Unterminated material helper return"),
                failure.getMessage());
    }

    @Test
    void duplicateHelperIsRejected() {
        String helper = "static OreDictMaterial helper() { return mt(1, \"X\"); }";
        IllegalArgumentException failure = rejected(helper + " " + helper);
        assertTrue(failure.getMessage().contains("Duplicate material helper"),
                failure.getMessage());
    }

    @Test
    void malformedPropertyCallIsRejected() {
        IllegalArgumentException failure = rejected(
                "public static final OreDictMaterial A = mt(1, \"X\").;");
        assertTrue(failure.getMessage().contains("Malformed property call"),
                failure.getMessage());
    }

    @Test
    void unexpectedExpressionTailIsRejected() {
        IllegalArgumentException failure = rejected(
                "public static final OreDictMaterial A = mt(1, \"X\") trailing;");
        assertTrue(failure.getMessage().contains("Unexpected material expression tail"),
                failure.getMessage());
    }

    @Test
    void unknownZeroArgumentHelperIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = missingHelper();");
        assertTrue(failure.getMessage().contains("Unknown zero-argument material helper"),
                failure.getMessage());
    }

    @Test
    void nonLiteralMaterialNameIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A = foo(X);");
        assertTrue(failure.getMessage().contains("Material name is not a string literal"),
                failure.getMessage());
    }

    @Test
    void malformedHelperPropertyCallIsRejected() {
        IllegalArgumentException failure = rejected(
                "static OreDictMaterial helper() { return mt(1, \"X\").bad; }");
        assertTrue(failure.getMessage().contains("Malformed helper property call"),
                failure.getMessage());
    }

    @Test
    void syntheticElementNameRejectsIdsOutsideTheSupportedProtonRange() {
        assertThrows(IllegalArgumentException.class, () -> LegacyMaterialParser.unknownElementName(50),
                "protons below 100");
        assertThrows(IllegalArgumentException.class, () -> LegacyMaterialParser.unknownElementName(10_000),
                "protons above 999");
        // protons = legacyId / 10, so the supported range is legacyId 1000..9999.
        assertTrue(LegacyMaterialParser.unknownElementName(1000).endsWith("nilium"));
        assertTrue(LegacyMaterialParser.unknownElementName(9990).endsWith("ennium"));
    }

    @Test
    void duplicateCanonicalSymbolIsRejected() {
        IllegalArgumentException failure = rejected(
                "public static final OreDictMaterial A = mt(1, \"X\");\n"
                        + "public static final OreDictMaterial A = mt(2, \"Y\");\n");
        assertTrue(failure.getMessage().contains("Duplicate canonical material symbol"), failure.getMessage());
    }

    @Test
    void unresolvedBareDeclarationIsRejected() {
        IllegalArgumentException failure = rejected("public static final OreDictMaterial A;\n");
        assertTrue(failure.getMessage().contains("Unresolved bare material declaration"), failure.getMessage());
    }

@Test
    void aValidMinimalDeclarationParses() {
        var catalog = LegacyMaterialParser.parse(VALID);
        assertEquals(1, catalog.materials().size(),
            "the baseline must parse, otherwise the rejection cases below prove nothing");
    }

@Test
    void unsupportedDeclarationShapeIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                "public static final OreDictMaterial 123bad, MT_TEST = create(1, \"MT_TEST\");"));
        assertTrue(failure.getMessage().contains("Unsupported material declaration"),
            failure.getMessage());
    }

    private static final String VALID =
        "public static final OreDictMaterial MT_TEST = create(1, \"MT_TEST\");";

@Test
    void unresolvedBareSymbolIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                VALID + "\npublic static final OreDictMaterial MT_TEST, MT_MISSING;"));
        assertTrue(failure.getMessage().contains("Unresolved bare material declaration"),
            failure.getMessage());
    }

@Test
    void unresolvableAliasIsRejected() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
            () -> LegacyMaterialParser.parse(
                VALID + "\npublic static final OreDictMaterial MT_ALIAS = \"not a reference\";"));
        assertTrue(failure.getMessage().contains("Unresolved material alias"),
            failure.getMessage());
    }
}
