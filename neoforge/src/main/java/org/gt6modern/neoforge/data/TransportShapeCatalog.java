// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Locale;
import java.util.Map;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/**
 * P12-H02 C1-fourth: maps catalog transport blocks to the exact imported CC0
 * legacy METALLIC shape textures. Legacy visual truth (pinned 3703e403):
 * pipes render through the per-size materialicons shape
 * ({@code pipeTiny..pipeHuge, pipeNonuple, pipeQuadruple} — restrictive
 * variants share the base-size shape), while every electric wire/cable and
 * redstone wire renders through the single {@code OP.wire} block icon
 * (MultiTileEntityWireElectric#getIconIndexSide). Axles, laser fiber wires
 * and logistics wires use legacy dynamic block icons (Textures.BlockIcons
 * AXLES / FIBER_WIRE / LOGISTICS_WIRE) with no importable materialicons
 * shape, so they keep the iron placeholder until their dedicated batch.
 * Material-less catalog rows stay untinted grayscale per D136.
 */
public final class TransportShapeCatalog {
    private static final Map<String, String> PIPE_SHAPES = Map.ofEntries(
        Map.entry("tiny", "pipe_tiny"),
        Map.entry("small", "pipe_small"),
        Map.entry("medium", "pipe_medium"),
        Map.entry("large", "pipe_large"),
        Map.entry("huge", "pipe_huge"),
        Map.entry("nonuple", "pipe_nonuple"),
        Map.entry("quadruple", "pipe_quadruple")
    );

    private TransportShapeCatalog() {
    }

    /** Legacy shape texture (namespaced string) for the transport block, or null when uncovered. */
    public static String transportShapeTexture(String transportBlockPath) {
        var entry = CompleteTransportCatalog.loadDefault()
            .get(org.gt6modern.core.registry.NamespacedId.parse("gt6modern:" + transportBlockPath));
        if (entry.isEmpty()) {
            return null;
        }
        String shape = switch (entry.get().kind()) {
            case FLUID_PIPE, ITEM_PIPE -> pipeShape(entry.get().variant());
            case ELECTRIC_WIRE, ELECTRIC_CABLE, REDSTONE_WIRE -> "wire";
            case ROTATIONAL_AXLE, LASER_WIRE, LOGISTICS_WIRE -> null;
        };
        if (shape == null) {
            return null;
        }
        return "gt6modern:block/material/metallic/" + shape;
    }

    private static String pipeShape(String variant) {
        String normalized = variant.toLowerCase(Locale.ROOT);
        String restrictive = "restrictive_";
        if (normalized.startsWith(restrictive)) {
            normalized = normalized.substring(restrictive.length());
        }
        return PIPE_SHAPES.get(normalized);
    }

    /** Number of catalog transport entries that resolve to an imported shape. */
    public static int coveredCount() {
        return (int) CompleteTransportCatalog.loadDefault().entries().stream()
            .filter(entry -> transportShapeTexture(entry.id().path()) != null)
            .count();
    }
}
