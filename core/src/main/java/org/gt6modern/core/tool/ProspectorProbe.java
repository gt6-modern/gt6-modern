// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.tool;

import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure port of the legacy prospector probe semantics
 * (legacy-reference 3703e403,
 * {@code gregapi/block/ToolCompat.java} L367-L437: {@code prospectStone}).
 *
 * <p>Two scans run against a stone-like block:</p>
 * <ol>
 * <li>The front scan steps from the clicked face into the rock
 * ({@code quality} steps, legacy {@code tQuality = bind(1, 20, quality + 4)})
 * and reports the first blocked passage: lava, another fluid, an air pocket,
 * or — within the first four steps — a material change.</li>
 * <li>The trace scan samples {@code quality * quality} positions of a
 * {@code (1 + 2 * quality)}-sized cube deterministically seeded with
 * {@code new Random(x ^ y ^ z ^ side)} and returns the first ore material
 * found.</li>
 * </ol>
 *
 * <p>Findings are semantic; the platform layer renders localized messages.</p>
 */
public final class ProspectorProbe {
    /** Legacy front-scan quality bound: {@code UT.Code.bind(1, 20, q + 4)}. */
    public static final int MIN_QUALITY = 1;
    /** Maximum front-scan quality bound. */
    public static final int MAX_QUALITY = 20;
    /** Steps of source-material equality checking in the front scan. */
    private static final int MATERIAL_CHECK_STEPS = 4;

    /** Semantic result of the front scan. */
    public enum Finding {
        LAVA,
        FLUID,
        AIR_POCKET,
        MATERIAL_CHANGING,
        NONE
    }

    /** One sampled block position for the front scan. */
    public record Sample(boolean lava, boolean fluid, boolean airOrNoCollide,
        boolean sameAsSource) {
    }

    /** Functional sampler the platform provides for the front scan. */
    @FunctionalInterface
    public interface FrontSampler {
        Sample at(int x, int y, int z);
    }

    /** Functional ore sampler for the trace scan; {@code null} = no ore. */
    @FunctionalInterface
    public interface TraceSampler {
        MaterialId oreAt(int x, int y, int z);
    }

    private ProspectorProbe() {
    }

    /** Legacy {@code UT.Code.bind(1, 20, aQuality + 4)}. */
    public static int effectiveQuality(int toolQuality) {
        return Math.max(MIN_QUALITY, Math.min(MAX_QUALITY, toolQuality + 4));
    }

    /**
     * Exact port of the legacy front scan: starts one step behind the clicked
     * face and walks into the rock along the negative face normal.
     */
    public static Finding scanFront(
        int toolQuality,
        int x,
        int y,
        int z,
        int normalX,
        int normalY,
        int normalZ,
        FrontSampler sampler
    ) {
        int quality = effectiveQuality(toolQuality);
        for (int i = 0; i < quality; i++) {
            int tx = x - normalX * (i + 1);
            int ty = y - normalY * (i + 1);
            int tz = z - normalZ * (i + 1);
            Sample sample = sampler.at(tx, ty, tz);
            if (sample.lava()) {
                return Finding.LAVA;
            }
            if (sample.fluid()) {
                return Finding.FLUID;
            }
            if (sample.airOrNoCollide()) {
                return Finding.AIR_POCKET;
            }
            if (i < MATERIAL_CHECK_STEPS && !sample.sameAsSource()) {
                return Finding.MATERIAL_CHANGING;
            }
        }
        return Finding.NONE;
    }

    /**
     * Exact port of the legacy trace scan: deterministic seeded cube sampling
     * returning the first ore material found.
     */
    public static Optional<MaterialId> scanTraces(
        int toolQuality,
        int x,
        int y,
        int z,
        int sideOrdinal,
        TraceSampler sampler
    ) {
        int quality = effectiveQuality(toolQuality);
        Random random = new Random(x ^ y ^ z ^ sideOrdinal);
        int span = 1 + 2 * quality;
        int samples = quality * quality;
        for (int i = 0; i < samples; i++) {
            int tx = x - quality + random.nextInt(span);
            int ty = y - quality + random.nextInt(span);
            int tz = z - quality + random.nextInt(span);
            MaterialId ore = sampler.oreAt(tx, ty, tz);
            if (ore != null) {
                return Optional.of(ore);
            }
        }
        return Optional.empty();
    }
}
