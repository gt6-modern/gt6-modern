// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.ArrayList;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.data.MaterialFamilyTextures;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;

/** Read-only baked vessel faces from the existing shape and thermal snapshot. */
public final class ToolMoldMesh {
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private ToolMoldMesh() {}
    /** Full source surfaces, including the distinct vessel/content texture contracts. */
    public static List<BakedQuad> bakeTextured(boolean basin, int shape, MaterialId vessel,
            MoldState.Snapshot state, Function<String, TextureAtlasSprite> sprites) {
        return mesh(basin, shape, vessel, state, (material, molten, contents) -> {
            if (contents) {
                var surface = contentSurface(material, molten);
                return new Sprites(sprites.apply(surface.texture()),
                    surface.overlay() == null ? null : sprites.apply(surface.overlay()), surface.emissive());
            }
            var appearance = CompleteMaterialAppearance.display(material);
            String base = MaterialFamilyTextures.blockLocation(
                appearance.textureSet(), "blocksolid");
            String overlay = MaterialFamilyTextures.blockLocation(
                appearance.textureSet(), "blocksolid_overlay");
            return new Sprites(sprites.apply(base), sprites.apply(overlay),
                RuleMaterialProfiles.require(material).hasProperty("GLOWING"));
        });
    }
    public static List<BakedQuad> bake(boolean basin, int shape, MaterialId vessel,
            MoldState.Snapshot state, BiFunction<MaterialId, Boolean, TextureAtlasSprite> sprites) {
        return mesh(basin, shape, vessel, state, (material, molten, contents) ->
            new Sprites(sprites.apply(material, molten), null,
                !contents && RuleMaterialProfiles.require(material).hasProperty("GLOWING")));
    }
    private record Sprites(TextureAtlasSprite base, TextureAtlasSprite overlay, boolean emissive) {}
    @FunctionalInterface private interface SpriteLookup {
        Sprites get(MaterialId material, boolean molten, boolean contents);
    }
    private static List<BakedQuad> mesh(boolean basin, int shape, MaterialId vessel,
            MoldState.Snapshot state, SpriteLookup sprites) {
        var quads = new ArrayList<BakedQuad>();
        var shell = sprites.get(vessel, false, false);
        int color = CompleteMaterialAppearance.display(vessel).argb();
        if (basin) {
            box(quads, shell, color, 0, 0, 0, 1, 16, 16, Direction.WEST, Direction.EAST, Direction.UP);
            box(quads, shell, color, 0, 0, 0, 16, 16, 1, Direction.NORTH, Direction.SOUTH, Direction.UP);
            box(quads, shell, color, 15, 0, 0, 16, 16, 16, Direction.WEST, Direction.EAST, Direction.UP);
            box(quads, shell, color, 0, 0, 15, 16, 16, 16, Direction.NORTH, Direction.SOUTH, Direction.UP);
            box(quads, shell, color, 0, 0, 0, 16, 1, 16, Direction.DOWN, Direction.UP);
        } else {
            box(quads, shell, color, 0, 0, 0, 16, 1, 16, Direction.DOWN, Direction.UP);
            box(quads, shell, color, 14, 0, 0, 16, 4.016F, 16, Direction.WEST, Direction.EAST, Direction.UP);
            box(quads, shell, color, 0, 0, 14, 16, 4, 16, Direction.NORTH, Direction.SOUTH, Direction.UP);
            box(quads, shell, color, 0, 0, 0, 2, 4.016F, 16, Direction.WEST, Direction.EAST, Direction.UP);
            box(quads, shell, color, 0, 0, 0, 16, 4, 2, Direction.NORTH, Direction.SOUTH, Direction.UP);
            Direction[] horizontal = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
            for (float z : new float[]{0, 14}) {
                box(quads, shell, color, 6, 4, z, 7, 6, z + 2, horizontal);
                box(quads, shell, color, 9, 4, z, 10, 6, z + 2, horizontal);
                box(quads, shell, color, 6, 6, z, 10, 7, z + 2, Direction.values());
            }
            for (float x : new float[]{0, 14}) {
                box(quads, shell, color, x, 4, 6, x + 2, 6, 7, horizontal);
                box(quads, shell, color, x, 4, 9, x + 2, 6, 10, horizontal);
                box(quads, shell, color, x, 6, 6, x + 2, 7, 10, Direction.values());
            }
            for (int cell = 0; cell < 25; cell++) {
                if ((shape & (1 << cell)) != 0) continue;
                int x = cell / 5, z = cell % 5;
                var sides = new ArrayList<Direction>();
                sides.add(Direction.UP);
                if (x < 4 && (shape & (1 << (cell + 5))) != 0) sides.add(Direction.EAST);
                if (x > 0 && (shape & (1 << (cell - 5))) != 0) sides.add(Direction.WEST);
                if (z < 4 && (shape & (1 << (cell + 1))) != 0) sides.add(Direction.SOUTH);
                if (z > 0 && (shape & (1 << (cell - 1))) != 0) sides.add(Direction.NORTH);
                box(quads, shell, color, 2 + x * 2.4F, 0, 2 + z * 2.4F,
                    2 + (x + 1) * 2.4F, 3, 2 + (z + 1) * 2.4F, sides.toArray(Direction[]::new));
            }
        }
        var contents = state.content().or(() -> state.output());
        if (contents.isPresent() && !state.destroyed()) {
            MaterialId material = contents.get().materialId();
            boolean molten = state.content().isPresent()
                && state.temperatureKelvin() >= RuleMaterialProfiles.require(material).meltingPointKelvin();
            float top = basin ? 15 : (molten ? 3 : 2) - .08F;
            var surface = contentSurface(material, molten);
            box(quads, sprites.get(material, molten, true), surface.argb(), surface.emissive(), basin ? 0 : 1, 1, basin ? 0 : 1,
                basin ? 16 : 15, top, basin ? 16 : 15, Direction.UP);
        }
        return List.copyOf(quads);
    }

    private record Surface(String texture, String overlay, int argb, boolean emissive) {}

    /** Current-main equivalent of the approved top-only solid/molten surface contract. */
    private static Surface contentSurface(MaterialId material, boolean molten) {
        if (material.equals(MaterialId.gt6Modern("any/quartz"))) {
            return contentSurface(MaterialId.gt6Modern("milky_quartz"), molten);
        }
        if (material.equals(MaterialId.gt6Modern("any/w"))) {
            return contentSurface(MaterialId.gt6Modern("tungsten"), molten);
        }
        var entry = MATERIALS.get(material).orElse(null);
        var appearance = CompleteMaterialAppearance.display(material);
        if (entry == null) return familySurface(appearance, false, false);
        String symbol = entry.legacySymbol();
        if (molten) {
            String copied = switch (symbol) {
                case "MT.H2O", "MT.Steam", "MT.FreshWater", "MT.DistWater", "MT.Ice", "MT.Snow" -> "water_still";
                case "MT.Glowstone" -> "glowstone";
                case "MT.Lava", "MT.Obsidian" -> "lava_still";
                default -> null;
            };
            if (copied != null) return copied("minecraft:block/" + copied, 0xffffffff,
                !copied.equals("water_still"));
            return familySurface(new CompleteMaterialAppearance.Appearance(
                appearance.textureSet(), liquidColor(entry.propertyCallExpressions(), appearance.argb())), true, true);
        }
        String vanilla = switch (symbol) {
            case "MT.H2O", "MT.Steam", "MT.FreshWater", "MT.DistWater", "MT.Ice" -> "packed_ice";
            case "MT.Snow" -> "snow";
            case "MT.Glowstone" -> "glowstone";
            case "MT.Lava", "MT.Obsidian" -> "obsidian";
            case "MT.Coal", "MT.Charcoal" -> "coal_block";
            case "MT.Lapis" -> "lapis_block";
            case "MT.Diamond" -> "diamond_block";
            case "MT.Emerald" -> "emerald_block";
            case "MT.Sand" -> "sand";
            case "MT.RedSand" -> "red_sand";
            case "MT.SoulSand" -> "soul_sand";
            case "MT.Stone" -> "smooth_stone";
            case "MT.Glass" -> "glass";
            case "MT.Ceramic" -> "terracotta";
            case "MT.Au" -> "gold_block";
            case "MT.Fe" -> "iron_block";
            case "MT.Redstone" -> "redstone_block";
            case "MT.Endstone" -> "end_stone";
            case "MT.Netherrack" -> "netherrack";
            case "MT.NetherBrick" -> "nether_bricks";
            case "MT.Bedrock" -> "bedrock";
            case "MT.Clay" -> "clay";
            case "MT.Brick" -> "bricks";
            default -> null;
        };
        if (vanilla != null) return copied("minecraft:block/" + vanilla, 0xffffffff, vanilla.equals("glowstone"));
        if (symbol.equals("MT.NetherQuartz")) return copied("minecraft:block/quartz_block_top", 0xffffffff, false);
        String stone = switch (symbol) {
            case "MT.STONES.GraniteBlack" -> "granite.black";
            case "MT.STONES.GraniteRed" -> "granite.red";
            case "MT.STONES.Basalt" -> "basalt";
            case "MT.STONES.Marble" -> "marble";
            case "MT.STONES.Limestone" -> "limestone";
            case "MT.STONES.Granite" -> "granite";
            case "MT.STONES.Diorite" -> "diorite";
            case "MT.STONES.Andesite" -> "andesite";
            case "MT.STONES.Komatiite" -> "komatiite";
            case "MT.STONES.Greenschist" -> "greenschist";
            case "MT.STONES.Blueschist" -> "blueschist";
            case "MT.STONES.Kimberlite" -> "kimberlite";
            case "MT.STONES.Quartzite" -> "quartzite";
            case "MT.PrismarineLight" -> "prismarine.light";
            case "MT.PrismarineDark" -> "prismarine.dark";
            case "MT.STONES.Slate" -> "slate";
            case "MT.STONES.Shale" -> "shale";
            default -> null;
        };
        if (stone != null) return copied("gt6modern:block/legacy/stone_hosts/gt.stone." + stone + "/smooth",
            0xffffffff, false);
        String icon = switch (symbol) {
            case "MT.UNUSED.Mud" -> "mud";
            case "MT.ClayBrown" -> "clay_brown";
            case "MT.Peat" -> "turf";
            case "MT.ClayRed" -> "clay_red";
            case "MT.Bentonite" -> "clay_yellow";
            case "MT.Palygorskite" -> "clay_blue";
            case "MT.Kaolinite" -> "clay_white";
            case "MT.Concrete" -> "concrete";
            case "MT.ConstructionFoam" -> "cfoam_hardened";
            case "MT.Asphalt" -> "asphalt";
            default -> null;
        };
        if (icon != null) return copied("gt6modern:block/legacy/standalone/iconsets/" + icon,
            symbol.equals("MT.Asphalt") ? 0xff202020
                : symbol.equals("MT.Concrete") || symbol.equals("MT.ConstructionFoam") ? 0xffc0c0c0 : 0xffffffff,
            false);
        return familySurface(appearance, false, RuleMaterialProfiles.require(material).hasProperty("GLOWING"));
    }

    private static Surface familySurface(CompleteMaterialAppearance.Appearance appearance,
            boolean molten, boolean emissive) {
        String shape = molten ? "molten" : "blocksolid";
        String texture = MaterialFamilyTextures.blockLocation(appearance.textureSet(), shape);
        String overlay = MaterialFamilyTextures.blockLocation(
            appearance.textureSet(), shape + "_overlay");
        return new Surface(texture, overlay, appearance.argb(), emissive || molten);
    }

    private static Surface copied(String texture, int color, boolean emissive) {
        return new Surface(texture, null, color, emissive);
    }

    private static int liquidColor(List<String> calls, int fallback) {
        int color = fallback;
        for (String call : calls) {
            if (!call.startsWith("setRGBa(") && !call.startsWith("setRGBaLiquid(")) continue;
            int open = call.indexOf('(');
            String[] channels = call.substring(open + 1, call.length() - 1).split(",");
            if (channels.length != 4) continue;
            try {
                int red = channel(channels[0]);
                int green = channel(channels[1]);
                int blue = channel(channels[2]);
                int alpha = channel(channels[3]);
                color = alpha << 24 | red << 16 | green << 8 | blue;
            } catch (NumberFormatException ignored) {
                // The current catalog keeps resolved numeric color calls; retain the reviewed fallback if not.
            }
        }
        return color;
    }

    private static int channel(String value) {
        return Math.max(0, Math.min(255, Integer.parseInt(value.trim().replaceAll("[Ll]$", ""))));
    }
    private static void box(List<BakedQuad> quads, Sprites sprite, int color,
            float x1, float y1, float z1, float x2, float y2, float z2, Direction... faces) {
        box(quads, sprite, color, sprite.emissive(), x1, y1, z1, x2, y2, z2, faces);
    }
    private static void box(List<BakedQuad> quads, Sprites sprite, int color, boolean emissive,
            float x1, float y1, float z1, float x2, float y2, float z2, Direction... faces) {
        for (Direction direction : faces) {
            quads.add(face(direction, x1 / 16, y1 / 16, z1 / 16,
                x2 / 16, y2 / 16, z2 / 16, color, sprite.base(), emissive));
            if (sprite.overlay() != null) quads.add(face(direction, x1 / 16, y1 / 16, z1 / 16,
                x2 / 16, y2 / 16, z2 / 16, -1, sprite.overlay(), emissive));
        }
    }
    private static BakedQuad face(Direction direction, float x1, float y1, float z1,
            float x2, float y2, float z2, int color, TextureAtlasSprite sprite, boolean emissive) {
        float[][] vertices = switch (direction) {
            case DOWN -> new float[][]{{x1,y1,z2},{x1,y1,z1},{x2,y1,z1},{x2,y1,z2}};
            case UP -> new float[][]{{x1,y2,z1},{x1,y2,z2},{x2,y2,z2},{x2,y2,z1}};
            case NORTH -> new float[][]{{x2,y1,z1},{x1,y1,z1},{x1,y2,z1},{x2,y2,z1}};
            case SOUTH -> new float[][]{{x1,y1,z2},{x2,y1,z2},{x2,y2,z2},{x1,y2,z2}};
            case WEST -> new float[][]{{x1,y1,z1},{x1,y1,z2},{x1,y2,z2},{x1,y2,z1}};
            case EAST -> new float[][]{{x2,y1,z2},{x2,y1,z1},{x2,y2,z1},{x2,y2,z2}};
        };
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(direction);
        builder.setSprite(sprite);
        builder.setShade(!emissive);
        builder.setHasAmbientOcclusion(false);
        for (float[] vertex : vertices) {
            float u = direction.getAxis() == Direction.Axis.X ? vertex[2] : vertex[0];
            float v = direction.getAxis() == Direction.Axis.Y ? vertex[2] : 1 - vertex[1];
            builder.addVertex(vertex[0], vertex[1], vertex[2])
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v))
                .setLight(emissive ? 0x00f000f0 : 0)
                .setNormal(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        }
        return builder.bakeQuad();
    }
}
