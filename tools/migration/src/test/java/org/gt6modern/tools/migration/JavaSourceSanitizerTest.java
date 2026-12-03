// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Direct unit coverage for {@link JavaSourceSanitizer}, previously exercised only through the
 * generators that call it. The contract is offset-preserving comment removal: every input
 * character maps to exactly one output character, comments become spaces, and real newlines
 * survive so downstream line/column reports stay aligned.
 */
class JavaSourceSanitizerTest {
    @Test
    void lineCommentBecomesSpacesAndNewlineSurvives() {
        String out = JavaSourceSanitizer.stripComments("x//y\n");
        assertEquals("x   \n", out);
        assertEquals(5, out.length());
    }

    @Test
    void blockCommentBecomesSpacesIncludingDelimiters() {
        String out = JavaSourceSanitizer.stripComments("a/*b*/c");
        assertEquals("a     c", out);
    }

    @Test
    void multilineBlockCommentKeepsNewlinesAndLength() {
        String in = "a /* one\ntwo */ b\n";
        String out = JavaSourceSanitizer.stripComments(in);
        assertEquals(in.length(), out.length());
        assertEquals(count(in, '\n'), count(out, '\n'));
        assertFalse(out.contains("one"));
        assertFalse(out.contains("two"));
        assertFalse(out.contains("/*"));
        assertTrue(out.startsWith("a"));
        assertTrue(out.contains("b"));
    }

    @Test
    void commentMarkersInsideStringLiteralArePreserved() {
        String in = "String u = \"http://example\"; // trailing\n";
        String out = JavaSourceSanitizer.stripComments(in);
        assertEquals(in.length(), out.length());
        assertTrue(out.contains("http://example"));
        assertFalse(out.contains("trailing"));
        assertEquals(count(in, '\n'), count(out, '\n'));
    }

    @Test
    void slashInsideCharacterLiteralIsNotAComment() {
        String out = JavaSourceSanitizer.stripComments("char c = '/'; // x\n");
        assertTrue(out.contains("char c = '/';"));
        assertFalse(out.contains(" x"));
        assertTrue(out.endsWith("\n"));
    }

    @Test
    void escapedQuoteKeepsFollowingSlashSlashInsideString() {
        // Source text: String s = "a\"//b"; // end
        String in = "String s = \"a\\\"//b\"; // end\n";
        String out = JavaSourceSanitizer.stripComments(in);
        assertEquals(in.length(), out.length());
        assertTrue(out.contains("//b"));
        assertFalse(out.contains("end"));
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) n++;
        }
        return n;
    }
}
