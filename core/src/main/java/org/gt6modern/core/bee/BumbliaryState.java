// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.ArrayList;
import java.util.List;

/**
 * Full mutable state of one Bumbliary: inventory plus the legacy countdown/progress
 * fields ({@code mLife}, {@code mBreedingCountDown}, {@code mEndedQueen}, the pending
 * {@code mOffSpring} buffer).
 */
public final class BumbliaryState {
    private long life;
    private long breedingCountDown;
    private boolean endedQueen;
    private final BumbliaryInventory inventory = new BumbliaryInventory();
    private final List<BumbleBee> offSpring = new ArrayList<>();

    public long life() {
        return life;
    }

    public void setLife(long life) {
        this.life = life;
    }

    public long breedingCountDown() {
        return breedingCountDown;
    }

    public void setBreedingCountDown(long breedingCountDown) {
        this.breedingCountDown = breedingCountDown;
    }

    public boolean endedQueen() {
        return endedQueen;
    }

    public void setEndedQueen(boolean endedQueen) {
        this.endedQueen = endedQueen;
    }

    public BumbliaryInventory inventory() {
        return inventory;
    }

    public List<BumbleBee> offSpring() {
        return offSpring;
    }
}
