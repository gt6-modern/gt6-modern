// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Source electric-heater activity projection (TE_Behavior_Active_Trinary). */
public final class ElectricHeaterActivity {
    private ElectricHeaterActivity() {}

    public static boolean supports(int id, String legacyClass) {
        return id>=10001&&id<=10005&&"MultiTileEntityHeaterElectric".equals(legacyClass);
    }
    public static long nextHistory(long history, boolean canEmit) {
        return (history << 1) | (canEmit ? 1 : 0);
    }
    /** Legacy state: 0 off/cold, 1 continuously active, 2 intermittent. */
    public static int projected(long history, boolean stopped) {
        return stopped||history==0?0:history==-1L?1:2;
    }
    public static float contactDamage(long history, boolean stopped, long outputRecommended) {
        return projected(history,stopped)==0?0F:Math.min(10F,outputRecommended/10F);
    }
}
