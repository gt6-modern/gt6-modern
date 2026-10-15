// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Pinned MultiTileEntitySafeKeyLocked: a shared key-controlled lock, with no player owner. */
public final class KeyLockedSafeState {
    public static final int SLOT_COUNT = 15;
    public static final int SLOT_LIMIT = 64;
    private long keyId;
    private boolean opened;

    public long keyId() { return keyId; }
    public boolean opened() { return opened; }
    public boolean canCloneKey() { return opened && keyId != 0; }

    /** First nonzero key binds and opens; a matching key then toggles in either direction. */
    public boolean useKey(long offeredKey) {
        if (offeredKey == 0 || keyId != 0 && offeredKey != keyId) return false;
        keyId = offeredKey;
        opened = !opened;
        return true;
    }

    /** World restoration only. Harvested shells carry neither field. */
    public void load(long savedKeyId, boolean savedOpened) {
        keyId = savedKeyId;
        opened = savedOpened;
    }
}
