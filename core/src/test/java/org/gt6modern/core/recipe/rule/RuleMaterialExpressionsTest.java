// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link RuleMaterialExpressions} (zero test references): the restricted
 * split/call/arithmetic grammar that parses the pinned material declarations. It never executes
 * Java, so its exact tokenising and precedence rules are pinned here. */
class RuleMaterialExpressionsTest {
    private static final Function<String, Number> NO_NAMES = token -> {
        throw new IllegalArgumentException("unexpected name " + token);
    };

    @Test
    void splitHonoursDepthAndQuotes() {
        assertEquals(List.of("a", "b", "c"), RuleMaterialExpressions.split("a,b,c", ','));
        assertEquals(List.of("\"a,b\"", "c"), RuleMaterialExpressions.split("\"a,b\",c", ','));
        assertEquals(List.of("f(a,b)", "c"), RuleMaterialExpressions.split("f(a,b),c", ','));
    }

    @Test
    void splitTreatsEscapedQuoteAsLiteral() {
        assertEquals(List.of("\"a\\\",b\"", "c"),
                RuleMaterialExpressions.split("\"a\\\",b\",c", ','));
    }

    @Test
    void splitDoesNotEmitTrailingEmptyOrPhantomEntry() {
        assertEquals(List.of("a"), RuleMaterialExpressions.split("a,", ','));
        assertEquals(List.of(), RuleMaterialExpressions.split("", ','));
    }

    @Test
    void closeFindsMatchingParenthesisAndIgnoresQuotedOnes() {
        assertEquals(5, RuleMaterialExpressions.close("f(a,b)", 1));
        assertEquals(8, RuleMaterialExpressions.close("f(g(x),y)", 1));
        assertEquals(6, RuleMaterialExpressions.close("f(\"a)\")", 1));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialExpressions.close("f(a", 1));
    }

    @Test
    void callsParsesArgumentsAndStopsAtSemicolonOrDot() {
        assertEquals(List.of(new RuleMaterialExpressions.Call("seq", List.of("1", "f(2,3)"))),
                RuleMaterialExpressions.calls("seq(1, f(2,3))"));
        assertEquals(List.of(new RuleMaterialExpressions.Call("a", List.of("1"))),
                RuleMaterialExpressions.calls(".a(1);b(2)"));
        assertEquals(List.of(
                        new RuleMaterialExpressions.Call("a", List.of("1")),
                        new RuleMaterialExpressions.Call("b", List.of("2"))),
                RuleMaterialExpressions.calls("a(1).b(2)"),
                "dot-chained calls all parse, not just the first");
        assertEquals(List.of(
                        new RuleMaterialExpressions.Call("stealLooks", List.of("o")),
                        new RuleMaterialExpressions.Call("steal", List.of("m")),
                        new RuleMaterialExpressions.Call("setLocal", List.of("\"n\""))),
                RuleMaterialExpressions.calls(".stealLooks(o).steal(m).setLocal(\"n\")"),
                "legacy style chain with a leading dot parses every link");
        assertEquals(List.of(), RuleMaterialExpressions.calls(""),
                "empty text has no calls");
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialExpressions.calls("noparen"));
    }

    @Test
    void numberAppliesLongPrecedenceAndParentheses() {
        assertEquals(7L, RuleMaterialExpressions.number("1+2*3", NO_NAMES));
        assertEquals(9L, RuleMaterialExpressions.number("(1+2)*3", NO_NAMES));
        assertEquals(3L, RuleMaterialExpressions.number("10/3", NO_NAMES));
        assertEquals(1L, RuleMaterialExpressions.number("10%3", NO_NAMES));
        assertEquals(-3L, RuleMaterialExpressions.number("-5+2", NO_NAMES));
        assertEquals(3L, RuleMaterialExpressions.number(" 1 + 2 ", NO_NAMES));
    }

    @Test
    void numberPromotesToDoubleWhenAnyOperandIsFractional() {
        assertEquals(3.0, RuleMaterialExpressions.number("1.5*2", NO_NAMES));
        assertEquals(2.5, RuleMaterialExpressions.number("10/4.0", NO_NAMES));
    }

    @Test
    void numberResolvesNamedTokensAndRejectsUnknownOrTrailingGarbage() {
        Function<String, Number> names = token -> switch (token) {
            case "speed" -> 5L;
            case "scale" -> 2.0;
            default -> throw new IllegalArgumentException("unknown " + token);
        };
        assertEquals(10L, RuleMaterialExpressions.number("speed*2", names));
        assertEquals(4.0, RuleMaterialExpressions.number("scale*2", names));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialExpressions.number("nope+1", names));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialExpressions.number("1+", NO_NAMES));
    }
}
