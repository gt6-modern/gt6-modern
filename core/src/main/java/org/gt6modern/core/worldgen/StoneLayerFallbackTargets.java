// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/** Source fallback targets, including cobble/mossy carriers from StoneLayer constructors. */
public final class StoneLayerFallbackTargets {
    public enum Kind { STONE, COBBLE, MOSSY }
    private StoneLayerFallbackTargets() {}

    public static NamespacedId target(StoneLayerWindow.Slot slot, boolean deepslate, Kind kind) {
        boolean sentinel = StoneLayerNoDeepSubstitution.isDeepslate(slot.material());
        if (kind == Kind.STONE) {
            return sentinel ? NamespacedId.parse("minecraft:deepslate")
                : deepslate ? slot.layer().deepslateBlock() : slot.layer().stoneBlock();
        }
        // The pinned clean-install DEEPSLATE constructor uses BlocksGT.Slate
        // for its cobble/mossy carriers when EtFu is absent. D118's existing
        // natural-stone substitution remains vanilla Deepslate.
        var host = sentinel ? NamespacedId.parse("gt6modern:slate") : slot.layer().stoneBlock();
        if (host.toString().equals("minecraft:stone")) {
            return NamespacedId.parse(kind == Kind.COBBLE
                ? "minecraft:cobblestone" : "minecraft:mossy_cobblestone");
        }
        return new NamespacedId(host.namespace(),
            (kind == Kind.COBBLE ? "cobble_" : "mossy_") + host.path());
    }
}
