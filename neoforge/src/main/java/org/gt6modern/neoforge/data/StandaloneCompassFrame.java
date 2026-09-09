// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

/** Render-only input contract for MultiItemRandomTools.java:604-666. */
public final class StandaloneCompassFrame {
    private StandaloneCompassFrame() { }

    public static int frame(int metadata, double yaw, double x, double z,
            Integer targetX, Integer targetZ, long clientTick) {
        if (metadata == 11000) return angle(361260 + yaw);
        if (metadata == 11001) return angle(361260 - yaw);
        if (metadata == 11003) return angle(361170 + yaw - Math.toDegrees(Math.atan2(-z, -x)));
        if (metadata != 11002 && metadata != 11004) return 0;
        if (targetX == null || targetZ == null) return Math.floorMod(clientTick, 16);
        double dx = targetX - Math.floor(x), dz = targetZ - Math.floor(z);
        double distanceSquared = dx * dx + dz * dz;
        if (distanceSquared < 1) return Math.floorMod(clientTick, 16);
        int frame = angle(361170 + yaw - Math.toDegrees(Math.atan2(targetZ + 0.5 - z, targetX + 0.5 - x)));
        int interval = distanceSquared < 4 ? 1 : distanceSquared < 16 ? 2
            : distanceSquared < 256 ? 3 : distanceSquared < 1024 ? 4
            : distanceSquared < 4096 ? 5 : distanceSquared < 16384 ? 10
            : distanceSquared < 65536 ? 20 : 0;
        if (interval > 0 && clientTick % interval == 0)
            frame += new java.util.Random(clientTick / interval).nextInt(3) - 1;
        return Math.floorMod(frame, 16);
    }

    private static int angle(double degrees) {
        return Math.floorMod((int) Math.floor(0.5 + 16 * degrees / 360), 16);
    }
}
