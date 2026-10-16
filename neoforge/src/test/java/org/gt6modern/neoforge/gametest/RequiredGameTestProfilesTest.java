// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequiredGameTestProfilesTest {
    @Test void closedProfilesNeverSilentlyFallbackOrEnableOrdinaryInGameTestServer() {
        for (boolean server : new boolean[] {false, true}) {
            assertFalse(RequiredGameTestProfiles.selected("default", server, "ordinary"));
            assertFalse(RequiredGameTestProfiles.selected("default", server, "b12-cold"));
        }
        assertTrue(RequiredGameTestProfiles.selected("ordinary", false, "ordinary"));
        assertFalse(RequiredGameTestProfiles.selected("ordinary", false, "b12-cold"));
        assertTrue(RequiredGameTestProfiles.selected("b12-cold", false, "b12-cold"));
        assertFalse(RequiredGameTestProfiles.selected("b12-cold", false, "ordinary"));
        for (String profile : new String[] {"ordinary", "b12-cold"})
            assertThrows(IllegalStateException.class, () -> RequiredGameTestProfiles.selected(profile, true, profile));
        assertThrows(IllegalArgumentException.class, () -> RequiredGameTestProfiles.selected("typo", false, "ordinary"));
        assertThrows(IllegalArgumentException.class, () -> RequiredGameTestProfiles.selected("default", false, "typo"));
    }
}
