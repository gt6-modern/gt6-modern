// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.control;

/** Legacy side numbers: down/up/north/south/west/east; 6 is undefined. */
public final class UniversalControlRouting {
    public static final int UNDEFINED = 6;
    private UniversalControlRouting() {}
    public static int outbound(boolean bridge, int front, int second, int access) {
        if (front < 0 || front > 5 || second < 0 || second > 5 || access < 0 || access > 6) {
            return UNDEFINED;
        }
        if (bridge) return access == UNDEFINED ? UNDEFINED : access ^ 1;
        return access == front ? second : front;
    }
}
