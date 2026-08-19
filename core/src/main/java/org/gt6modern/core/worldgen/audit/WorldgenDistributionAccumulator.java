// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import org.gt6modern.core.registry.NamespacedId;

/** Order-independent position/count accumulator for bounded world scans. */
public final class WorldgenDistributionAccumulator {
    private final WorldgenAuditMode mode;
    private final long seed;
    private final NamespacedId dimensionId;
    private final String configurationDigest;
    private final WorldgenAuditBounds bounds;
    private final int yBandWidth;
    private final TreeMap<BlockCoordinate, OreObservation> observations =
        new TreeMap<>();
    private final TreeSet<WorldgenVeinIdentity> veins = new TreeSet<>();

    public WorldgenDistributionAccumulator(
        WorldgenAuditMode mode,
        long seed,
        NamespacedId dimensionId,
        String configurationDigest,
        WorldgenAuditBounds bounds,
        int yBandWidth
    ) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.seed = seed;
        this.dimensionId = Objects.requireNonNull(dimensionId, "dimensionId");
        this.configurationDigest = Objects.requireNonNull(
            configurationDigest,
            "configurationDigest"
        );
        this.bounds = Objects.requireNonNull(bounds, "bounds");
        if (!configurationDigest.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Worldgen configuration digest must be lowercase SHA-256"
            );
        }
        if (yBandWidth <= 0) {
            throw new IllegalArgumentException("Worldgen Y-band width must be positive");
        }
        this.yBandWidth = yBandWidth;
    }

    public void recordOre(
        int x,
        int y,
        int z,
        NamespacedId blockId,
        NamespacedId biomeId
    ) {
        Objects.requireNonNull(blockId, "blockId");
        Objects.requireNonNull(biomeId, "biomeId");
        if (!bounds.containsBlock(x, y, z)) {
            throw new IllegalArgumentException(
                "Ore observation is outside the declared audit bounds"
            );
        }
        BlockCoordinate coordinate = new BlockCoordinate(x, y, z);
        OreObservation previous = observations.putIfAbsent(
            coordinate,
            new OreObservation(blockId, biomeId)
        );
        if (previous != null) {
            throw new IllegalArgumentException(
                "Duplicate ore observation at " + x + "," + y + "," + z
            );
        }
    }

    public void recordVein(WorldgenVeinIdentity vein) {
        veins.add(Objects.requireNonNull(vein, "vein"));
    }

    public WorldgenDistributionSnapshot snapshot() {
        TreeMap<CountKey, Long> totals = new TreeMap<>();
        observations.forEach((coordinate, observation) -> {
            CountKey key = new CountKey(
                observation.blockId(),
                WorldgenYBand.containing(coordinate.y(), yBandWidth),
                observation.biomeId()
            );
            totals.merge(key, 1L, Math::addExact);
        });

        List<WorldgenOreCount> counts = new ArrayList<>(totals.size());
        totals.forEach((key, count) -> counts.add(new WorldgenOreCount(
            key.blockId(),
            key.yBand(),
            key.biomeId(),
            count
        )));
        return new WorldgenDistributionSnapshot(
            WorldgenDistributionSnapshot.CURRENT_SCHEMA_VERSION,
            mode,
            seed,
            dimensionId,
            configurationDigest,
            bounds,
            yBandWidth,
            counts,
            List.copyOf(veins),
            observations.size(),
            deterministicDigest()
        );
    }

    private String deterministicDigest() {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Java runtime has no SHA-256 provider", exception);
        }
        update(digest, "schema=1\n");
        update(digest, "mode=" + mode.serializedName() + "\n");
        update(digest, "seed=" + seed + "\n");
        update(digest, "dimension=" + dimensionId + "\n");
        update(digest, "config=" + configurationDigest + "\n");
        update(digest, "bounds=" + bounds + "\n");
        update(digest, "y_band_width=" + yBandWidth + "\n");
        for (WorldgenVeinIdentity vein : veins) {
            update(
                digest,
                "vein=" + vein.regionX() + ',' + vein.regionZ() + ','
                    + vein.definitionId() + ','
                    + Long.toUnsignedString(vein.identitySeed()) + "\n"
            );
        }
        for (Map.Entry<BlockCoordinate, OreObservation> entry : observations.entrySet()) {
            BlockCoordinate coordinate = entry.getKey();
            OreObservation observation = entry.getValue();
            update(
                digest,
                "ore=" + coordinate.x() + ',' + coordinate.y() + ',' + coordinate.z()
                    + ',' + observation.blockId() + ',' + observation.biomeId() + "\n"
            );
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void update(MessageDigest digest, String value) {
        digest.update(value.getBytes(StandardCharsets.UTF_8));
    }

    private record BlockCoordinate(int x, int y, int z)
            implements Comparable<BlockCoordinate> {
        @Override
        public int compareTo(BlockCoordinate other) {
            int xOrder = Integer.compare(x, other.x);
            if (xOrder != 0) {
                return xOrder;
            }
            int yOrder = Integer.compare(y, other.y);
            return yOrder != 0 ? yOrder : Integer.compare(z, other.z);
        }
    }

    private record OreObservation(NamespacedId blockId, NamespacedId biomeId) {
    }

    private record CountKey(
        NamespacedId blockId,
        WorldgenYBand yBand,
        NamespacedId biomeId
    ) implements Comparable<CountKey> {
        @Override
        public int compareTo(CountKey other) {
            int blockOrder = blockId.compareTo(other.blockId);
            if (blockOrder != 0) {
                return blockOrder;
            }
            int bandOrder = yBand.compareTo(other.yBand);
            return bandOrder != 0 ? bandOrder : biomeId.compareTo(other.biomeId);
        }
    }
}
