// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class Gt6ModernCoreTest {
    @Test
    void exposesStableModIdWithoutPlatformDependencies() {
        assertEquals("gt6modern", Gt6ModernCore.MOD_ID);
    }
}
