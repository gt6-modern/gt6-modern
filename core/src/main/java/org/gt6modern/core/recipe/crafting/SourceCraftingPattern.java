// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.crafting;

import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/** Original untrimmed legacy crafting rows; slots are physical-grid indices. */
public record SourceCraftingPattern(List<String> rows, boolean mirrored) {
    public SourceCraftingPattern {
        rows = List.copyOf(rows);
        int width = rows.isEmpty() ? 0 : rows.getFirst().length();
        if (rows.isEmpty() || rows.size() > 3 || width < 1 || width > 3
                || rows.stream().anyMatch(row -> row.length() != width)) {
            throw new IllegalArgumentException("Source crafting pattern must be a rectangular one-to-three grid");
        }
    }

    public record Placement(int left, int top, boolean mirrored) {}

    /** A slot of -1 denotes outside the physical container, not a real item slot. */
    public Optional<Placement> findMatch(int width, int height, BiPredicate<Character, Integer> accepts) {
        if (width < 1 || height < 1 || width > 3 || height > 3) return Optional.empty();
        java.util.Objects.requireNonNull(accepts, "accepts");
        for (int left = 0; left <= 3 - rows.getFirst().length(); left++) {
            for (int top = 0; top <= 3 - rows.size(); top++) {
                var normal = new Placement(left, top, false);
                if (matches(width, height, accepts, normal)) return Optional.of(normal);
                if (mirrored) {
                    var mirror = new Placement(left, top, true);
                    if (matches(width, height, accepts, mirror)) return Optional.of(mirror);
                }
            }
        }
        return Optional.empty();
    }

    public char symbolAt(int x, int y, Placement placement) {
        int relativeX = x - placement.left();
        int relativeY = y - placement.top();
        int width = rows.getFirst().length();
        if (relativeX < 0 || relativeY < 0 || relativeX >= width || relativeY >= rows.size()) return ' ';
        return rows.get(relativeY).charAt(placement.mirrored() ? width - 1 - relativeX : relativeX);
    }

    private boolean matches(int width, int height, BiPredicate<Character, Integer> accepts, Placement placement) {
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                int physicalSlot = x < width && y < height ? x + y * width : -1;
                if (!accepts.test(symbolAt(x, y, placement), physicalSlot)) return false;
            }
        }
        return true;
    }
}

