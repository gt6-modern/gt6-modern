// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;

/**
 * Machine-checkable adjudication of the pinned Diorite paragraph in
 * {@code Loader_Worldgen.java} L384-L403.
 *
 * <p>The source contributes five ordered layer-list shares, thirteen inline
 * ore sites and no directed interface sites. Four shares and twelve sites
 * were already represented before this batch. This batch restores only the
 * L385 Mineralogy clean-install fallback share. Alexandrite remains deferred:
 * the inverted HBM gate makes it live when HBM is absent, but the material is
 * not registered on this baseline.</p>
 */
public final class DioriteStoneLayerRemainderCatalog {
    public enum SourceKind {
        LAYER_ADD,
        INLINE_SITE,
        DIRECTED_SITE
    }

    public enum Disposition {
        REPRESENTED_PREEXISTING,
        MIGRATED_THIS_BATCH,
        DEFERRED_MATERIAL
    }

    public enum LegacyGate {
        ALWAYS,
        HBM_ABSENT
    }

    public enum HostMode {
        GT_OWNED,
        CLEAN_INSTALL_FALLBACK,
        INHERITS_LAYER
    }

    public record Item(
        String id,
        int sourceLine,
        SourceKind kind,
        Disposition disposition,
        LegacyGate gate,
        HostMode hostMode,
        String legacySubject,
        String modernSubject
    ) {
        public Item {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(disposition, "disposition");
            Objects.requireNonNull(gate, "gate");
            Objects.requireNonNull(hostMode, "hostMode");
            Objects.requireNonNull(legacySubject, "legacySubject");
            Objects.requireNonNull(modernSubject, "modernSubject");
            if (id.isBlank() || legacySubject.isBlank() || modernSubject.isBlank()) {
                throw new IllegalArgumentException("catalog strings must not be blank");
            }
            if (sourceLine < 384 || sourceLine > 402) {
                throw new IllegalArgumentException("sourceLine is outside the Diorite paragraph");
            }
        }
    }

    private static final List<Item> ITEMS = List.of(
        add("layer-pfaa-very-strong", 384, Disposition.REPRESENTED_PREEXISTING,
            HostMode.CLEAN_INSTALL_FALLBACK,
            "PFAAGeologica:veryStrongStone|veryStrongCobble", "gt6modern:diorite"),
        add("layer-mineralogy-diorite", 385, Disposition.MIGRATED_THIS_BATCH,
            HostMode.CLEAN_INSTALL_FALLBACK, "mineralogy:diorite", "gt6modern:diorite"),
        add("layer-diorite-primary", 386, Disposition.REPRESENTED_PREEXISTING,
            HostMode.GT_OWNED, "BlocksGT.Diorite", "gt6modern:diorite"),
        add("layer-diorite-sapphire", 387, Disposition.REPRESENTED_PREEXISTING,
            HostMode.GT_OWNED, "BlocksGT.Diorite", "gt6modern:diorite"),
        site("site-sapphire", 388, "MT.Sapphire", "gt6modern:sapphire"),
        site("site-green-sapphire", 389, "MT.GreenSapphire", "gt6modern:green_sapphire"),
        site("site-yellow-sapphire", 390, "MT.YellowSapphire", "gt6modern:yellow_sapphire"),
        site("site-orange-sapphire", 391, "MT.OrangeSapphire", "gt6modern:orange_sapphire"),
        site("site-blue-sapphire", 392, "MT.BlueSapphire", "gt6modern:blue_sapphire"),
        site("site-purple-sapphire", 393, "MT.PurpleSapphire", "gt6modern:purple_sapphire"),
        site("site-ruby", 394, "MT.Ruby", "gt6modern:ruby"),
        add("layer-diorite-nickel", 396, Disposition.REPRESENTED_PREEXISTING,
            HostMode.GT_OWNED, "BlocksGT.Diorite", "gt6modern:diorite"),
        site("site-garnierite", 397, "MT.OREMATS.Garnierite", "gt6modern:garnierite"),
        site("site-pentlandite", 398, "MT.OREMATS.Pentlandite", "gt6modern:pentlandite"),
        site("site-cobaltite", 399, "MT.OREMATS.Cobaltite", "gt6modern:cobaltite"),
        site("site-craponite", 400, "MT.Craponite", "gt6modern:craponite"),
        site("site-amethyst", 401, "MT.Amethyst", "gt6modern:amethyst"),
        new Item(
            "site-alexandrite",
            402,
            SourceKind.INLINE_SITE,
            Disposition.MIGRATED_THIS_BATCH,
            LegacyGate.HBM_ABSENT,
            HostMode.INHERITS_LAYER,
            "MT.Alexandrite",
            "gt6modern:alexandrite"
        )
    );

    private DioriteStoneLayerRemainderCatalog() {
    }

    public static List<Item> items() {
        return ITEMS;
    }

    public static long count(SourceKind kind) {
        return ITEMS.stream().filter(item -> item.kind() == kind).count();
    }

    public static long count(SourceKind kind, Disposition disposition) {
        return ITEMS.stream()
            .filter(item -> item.kind() == kind && item.disposition() == disposition)
            .count();
    }

    private static Item add(
        String id,
        int sourceLine,
        Disposition disposition,
        HostMode hostMode,
        String legacySubject,
        String modernSubject
    ) {
        return new Item(
            id,
            sourceLine,
            SourceKind.LAYER_ADD,
            disposition,
            LegacyGate.ALWAYS,
            hostMode,
            legacySubject,
            modernSubject
        );
    }

    private static Item site(
        String id,
        int sourceLine,
        String legacySubject,
        String modernSubject
    ) {
        return new Item(
            id,
            sourceLine,
            SourceKind.INLINE_SITE,
            Disposition.REPRESENTED_PREEXISTING,
            LegacyGate.ALWAYS,
            HostMode.INHERITS_LAYER,
            legacySubject,
            modernSubject
        );
    }
}
