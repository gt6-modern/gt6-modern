// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Shared food/drink counters from pinned EntityFoodTracker; no platform dependencies. */
public final class FoodTrackerState {
    public record Values(int alcohol, int caffeine, int dehydration, int sugar, int fat,
                         int radiation) { }
    private Values values = new Values(0, 0, 0, 0, 0, 0);
    public Values snapshot() { return values; }
    public void change(Values delta) {
        java.util.Objects.requireNonNull(delta);
        values = new Values(add(values.alcohol(), delta.alcohol()), add(values.caffeine(), delta.caffeine()),
            add(values.dehydration(), delta.dehydration()), add(values.sugar(), delta.sugar()),
            add(values.fat(), delta.fat()), add(values.radiation(), delta.radiation()));
    }
    public void restore(Values saved) {
        java.util.Objects.requireNonNull(saved);
        for (int value : new int[]{saved.alcohol(), saved.caffeine(), saved.dehydration(),
            saved.sugar(), saved.fat(), saved.radiation()}) {
            if (value < 0 || value > 127) throw new IllegalArgumentException("Invalid food tracker counter");
        }
        values = saved;
    }
    public void decay(long serverTick) {
        if (serverTick % 100 == 0) change(new Values(-1, -1, -1, -1, -1, 0));
    }
    private static int add(int current, int delta) {
        return (int) Math.clamp((long) current + delta, 0, 127);
    }
}
