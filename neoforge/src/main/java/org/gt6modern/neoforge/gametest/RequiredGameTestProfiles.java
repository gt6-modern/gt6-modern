// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

/** Closed required QA profiles. Selecting a profile does not establish acceptance. */
public final class RequiredGameTestProfiles {
    public static final String PROPERTY = "gt6modern.requiredGameTestProfile";
    private RequiredGameTestProfiles() {}

    public static boolean enabled(String requested) {
        return selected(System.getProperty(PROPERTY, "default"),
            net.neoforged.neoforge.gametest.GameTestHooks.isGametestServer(), requested);
    }

    static boolean selected(String profile, boolean gameTestServer, String requested) {
        if (!profile.equals("default") && !profile.equals("ordinary") && !profile.equals("b12-cold"))
            throw new IllegalArgumentException("Unknown required GameTest profile: " + profile);
        if (!requested.equals("ordinary") && !requested.equals("b12-cold"))
            throw new IllegalArgumentException("Unknown required GameTest case group: " + requested);
        if (gameTestServer && !profile.equals("default"))
            throw new IllegalStateException("Required " + profile + " profile needs an ordinary acceptanceServer");
        return profile.equals(requested);
    }
}
