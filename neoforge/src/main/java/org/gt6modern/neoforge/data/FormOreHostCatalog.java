// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

/**
 * P12-H02 C1-second (T-H02-20): host mapping for the {@code form_ore_<host>}
 * catalog form blocks. Each block keeps a vanilla stone-family host (the same
 * designed presentation as the starter ore blocks) with the untinted gray
 * GT6 ore mask layered above it (D136: material-less blocks stay untinted
 * until the per-material block batch owns them).
 *
 * <p>D185: a host is a <em>texture set</em>, not one texture. Vanilla blocks
 * whose model is {@code cube_column} (basalt, ancient debris) ship
 * {@code *_top} + {@code *_side} and have <b>no</b> single {@code block/<name>}
 * texture; referencing the bare name yields a magenta missing-texture model at
 * runtime while every string-based assertion still passes. {@link HostTextures}
 * therefore carries the end/side split explicitly, and
 * {@code FormOreHostModelsTest} resolves each name against the real vanilla
 * resource jar instead of a hand-maintained allowlist.</p>
 */
public final class FormOreHostCatalog {

    /**
     * The two distinct vanilla textures a host cube needs.
     *
     * @param end  up and down faces ({@code cube_column} "end"); equals
     *             {@code side} for {@code cube_all} hosts
     * @param side north/south/east/west faces
     */
    public record HostTextures(String end, String side) {
        /** {@code cube_all} host: one texture on every face. */
        public static HostTextures all(String texture) {
            return new HostTextures(texture, texture);
        }

        /** {@code cube_column} host: dedicated end texture, dedicated side texture. */
        public static HostTextures column(String end, String side) {
            return new HostTextures(end, side);
        }

        /** The texture used for the {@code particle} slot. */
        public String particle() {
            return side;
        }
    }

    private static final Map<String, HostTextures> HOSTS = Map.ofEntries(
        Map.entry("andesite", HostTextures.all("minecraft:block/andesite")),
        // D185: vanilla basalt is cube_column(basalt_top, basalt_side); there is no
        // minecraft:block/basalt texture. The bare name used to be listed here (and
        // in the old test allowlist), so the defect was invisible to every assertion.
        Map.entry("basalt", HostTextures.column(
            "minecraft:block/basalt_top", "minecraft:block/basalt_side")),
        Map.entry("bedrock", HostTextures.all("minecraft:block/bedrock")),
        Map.entry("blackstone", HostTextures.all("minecraft:block/blackstone")),
        Map.entry("deepslate", HostTextures.all("minecraft:block/deepslate")),
        Map.entry("diorite", HostTextures.all("minecraft:block/diorite")),
        Map.entry("end", HostTextures.all("minecraft:block/end_stone")),
        Map.entry("endstone", HostTextures.all("minecraft:block/end_stone")),
        Map.entry("gravel", HostTextures.all("minecraft:block/gravel")),
        Map.entry("mud", HostTextures.all("minecraft:block/mud")),
        Map.entry("nether", HostTextures.all("minecraft:block/netherrack")),
        Map.entry("netherrack", HostTextures.all("minecraft:block/netherrack")),
        Map.entry("red_sand", HostTextures.all("minecraft:block/red_sand")),
        Map.entry("sand", HostTextures.all("minecraft:block/sand")),
        Map.entry("sandstone", HostTextures.all("minecraft:block/sandstone")),
        Map.entry("vanillagranite", HostTextures.all("minecraft:block/granite")),
        Map.entry("vanillastone", HostTextures.all("minecraft:block/stone")),
        Map.entry("darkprismarine", HostTextures.all("minecraft:block/dark_prismarine")),
        Map.entry("lightprismarine", HostTextures.all("minecraft:block/prismarine"))
    );

    /** Fallback host for legacy/modded stones without a vanilla counterpart. */
    private static final HostTextures DEFAULT_HOST =
        HostTextures.all("minecraft:block/stone");

    public static final String ORE_MASK_TEXTURE =
        "gt6modern:block/material/metallic/ore";

    private FormOreHostCatalog() {
    }

    public static boolean isFormOreBlock(String formBlockPath) {
        return formBlockPath.startsWith("form_ore_");
    }

    /** Vanilla host texture set for the block's host token (total, never null). */
    public static HostTextures hostTextures(String formBlockPath) {
        String token = formBlockPath.substring("form_ore_".length());
        return HOSTS.getOrDefault(token, DEFAULT_HOST);
    }
}
