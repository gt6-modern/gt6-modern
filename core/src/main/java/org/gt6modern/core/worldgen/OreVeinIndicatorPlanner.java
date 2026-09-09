// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/** WorldgenOresLarge L94-109, with signed modern build bounds. */
public final class OreVeinIndicatorPlanner {
    public enum Contact { LIQUID, TRANSPARENT, GROUND, BLOCKED }
    public interface Surface {
        Contact contact(int x, int y, int z);
        boolean replaceable(int x, int y, int z);
    }
    public record Indicator(int x, int y, int z, Optional<MaterialId> material) {
        public Indicator { Objects.requireNonNull(material, "material"); }
    }
    private OreVeinIndicatorPlanner() { }

    public static List<Indicator> plan(OreVeinPlacement vein, int chunkX, int chunkZ,
        int minimumY, int maximumY, Surface surface) {
        long seed = WorldgenHashing.mix64(vein.identitySeed() ^ 0x438b_91d7_a524_e603L
            ^ (long) chunkX * 0x632b_e59b_d9b4_e019L ^ (long) chunkZ * 0x9e37_79b9_7f4a_7c15L);
        return plan(vein, chunkX, chunkZ, minimumY, maximumY, new StableRandom(seed), surface);
    }

    public static List<Indicator> plan(OreVeinPlacement vein, int chunkX, int chunkZ,
        int minimumY, int maximumY, SurfaceRockPlacementPlanner.RollSource random, Surface surface) {
        Objects.requireNonNull(vein, "vein");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(surface, "surface");
        if (minimumY >= maximumY) throw new IllegalArgumentException("Empty build-height range");
        if (!vein.definition().indicatorRocks() || !vein.intersectsChunk(chunkX, chunkZ)) return List.of();
        var materials = vein.definition().materials();
        List<Optional<MaterialId>> roles = List.of(materials.top(), materials.bottom(), materials.between(), materials.spread());
        List<Indicator> result = new ArrayList<>();
        int attempts = 1 + random.nextInt(3);
        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = Math.addExact(Math.multiplyExact(chunkX, 16), random.nextInt(16));
            int z = Math.addExact(Math.multiplyExact(chunkZ, 16), random.nextInt(16));
            for (int y = Math.min(maximumY - 1, vein.baseY() + 25);
                y >= Math.max(minimumY, vein.baseY() - 10); y--) {
                Contact contact = surface.contact(x, y, z);
                if (contact == Contact.LIQUID || contact == Contact.BLOCKED) break;
                if (contact == Contact.TRANSPARENT) continue;
                if (y + 1 < maximumY && surface.replaceable(x, y + 1, z)) {
                    Optional<MaterialId> material = random.nextInt(3) != 0
                        ? roles.get(random.nextInt(4)) : Optional.empty();
                    result.add(new Indicator(x, y + 1, z, material));
                }
                break;
            }
        }
        return List.copyOf(result);
    }
}
