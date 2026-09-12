// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

/** Source click progress; the platform supplies a valid last-click participant once per five ticks. */
public final class SiftingProgress {
    private int progress;
    public boolean advance(int hasteFactor, int fatigueFactor, boolean creative, boolean outputsEmpty) {
        if (hasteFactor <= 0 || fatigueFactor <= 0) throw new IllegalArgumentException("Sifting factors must be positive");
        if (!outputsEmpty) return false;
        int advanced = Math.min(127, progress + hasteFactor);
        if (creative || advanced >= 4L * fatigueFactor) {
            progress = 0;
            return true;
        }
        progress = advanced;
        return false;
    }
    public int progress() { return progress; }
    public void restore(int progress) {
        if (progress < 0 || progress > 127) throw new IllegalArgumentException("Invalid seven-bit sifting progress");
        this.progress = progress;
    }
    public void reset() { progress = 0; }
}
