// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.gametest.framework.GameTestAssertException;

/**
 * Assertion helpers for GameTest sequence callbacks.
 *
 * <p>{@code GameTestSequence.tickAndContinue} / {@code tickAndFailIfNotComplete} only catch
 * {@link GameTestAssertException}. Any other runtime exception thrown from a
 * {@code thenExecute} / {@code thenWaitUntil} lambda escapes into the server tick and crashes the
 * whole GameTest run instead of failing the test (that is how #569 and #724 took the server down).
 * Inside those lambdas use {@link #present(Optional, String)} instead of
 * {@code Optional.orElseThrow()}.</p>
 */
public final class GameTestAssertions {
    private GameTestAssertions() {
    }

    /**
     * Returns the value of {@code value}, or throws a {@link GameTestAssertException} naming
     * {@code what} when the optional is empty.
     */
    public static <T> T present(Optional<T> value, String what) {
        return value.orElseThrow(() -> new GameTestAssertException(what + " is absent"));
    }
}
