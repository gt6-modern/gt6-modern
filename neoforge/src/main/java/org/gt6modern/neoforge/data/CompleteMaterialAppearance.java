// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.fluid.FluidPhase;

/**
 * Resolves only the visual arguments of the reviewed, pinned MT factory data.
 * This is not a Java interpreter: unrelated gameplay calls are never executed.
 * Unknown color or texture expressions fail closed instead of becoming metallic.
 */
public final class CompleteMaterialAppearance {
    public enum Face { DOWN, UP, NORTH, SOUTH, WEST, EAST }

    public record Surface(String baseTexture, Map<Face, String> faceOverrides,
                          java.util.Optional<String> overlayTexture, int argb, boolean emissive) {
        public Surface { faceOverrides = Map.copyOf(faceOverrides); }
        public String texture(Face face) { return faceOverrides.getOrDefault(face, baseTexture); }
    }

    /** No-argument source surface calls used by solidified/molten contents. */
    public static Surface smooth(MaterialId id) { return surface(id, false); }
    public static Surface molten(MaterialId id) { return surface(id, true); }

    private static Surface surface(MaterialId id, boolean molten) {
        var entry = CATALOG.get(id).orElse(null);
        if (entry == null) {
            var target = TECHNICAL_LOOKS.get(id);
            if (target == null) return familySurface(display(id), "blocksolid", false);
            // ANY.stealLooks copies texture families and phase colors, never cached surfaces.
            return familySurface(molten ? liquidAppearance(target) : require(target),
                molten ? "molten" : "blocksolid", molten
                    || org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(id).hasProperty("GLOWING"));
        }
        String symbol = entry.legacySymbol();
        // LoaderItemList.java:718–748. These are copied block colors, not material tints.
        if (molten) {
            String copied = switch (symbol) {
                case "MT.H2O", "MT.Steam", "MT.FreshWater", "MT.DistWater", "MT.Ice", "MT.Snow" -> "water_still";
                case "MT.Glowstone" -> "glowstone";
                case "MT.Lava", "MT.Obsidian" -> "lava_still";
                default -> null;
            };
            if (copied != null) return copied("minecraft:block/" + copied, 0xffffffff, !copied.equals("water_still"));
            return familySurface(liquidAppearance(id), "molten", true);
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
        if (symbol.equals("MT.NetherQuartz")) return new Surface("minecraft:block/quartz_block_side",
            Map.of(Face.UP, "minecraft:block/quartz_block_top", Face.DOWN, "minecraft:block/quartz_block_bottom"),
            java.util.Optional.empty(), 0xffffffff, false);
        // BlockStones.java:198–199, exact Loader_Rocks registrations.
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
        if (stone != null) return copied("gt6modern:block/legacy/stone_hosts/gt.stone." + stone + "/smooth", 0xffffffff, false);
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
                : symbol.equals("MT.Concrete") || symbol.equals("MT.ConstructionFoam") ? 0xffc0c0c0 : 0xffffffff, false);
        return familySurface(require(id), "blocksolid",
            org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(id).hasProperty("GLOWING"));
    }

    private static Surface copied(String texture, int color, boolean emissive) {
        return new Surface(texture, Map.of(), java.util.Optional.empty(), color, emissive);
    }

    private static Appearance liquidAppearance(MaterialId id) {
        var entry = CATALOG.get(id).orElseThrow();
        Appearance liquid = factory(entry.factory(), entry.factoryArgumentExpressions(), 0);
        for (String call : entry.propertyCallExpressions()) {
            liquid = applyVisualCall(liquid, call.startsWith("setRGBaLiquid(")
                ? "setRGBa(" + call.substring("setRGBaLiquid(".length()) : call, Map.of());
        }
        return liquid;
    }

    private static Surface familySurface(Appearance value, String form, boolean emissive) {
        String path = "gt6modern:block/material_family/"
            + value.textureSet().toLowerCase(java.util.Locale.ROOT) + "/" + form;
        return new Surface(path, Map.of(), java.util.Optional.of(path + "_overlay"), value.argb(), emissive);
    }

    public record Appearance(String textureSet, int argb) {
        public Appearance {
            if (!textureSet.matches("[A-Z_]+")) {
                throw new IllegalArgumentException("Invalid texture set: " + textureSet);
            }
        }
    }

    private record Parameter(String type, String name) {
        boolean variadic() { return type.contains("..."); }
    }

    private record Factory(List<Parameter> parameters, String body) {
        int fixedCount() {
            return parameters.size() - (!parameters.isEmpty()
                && parameters.getLast().variadic() ? 1 : 0);
        }
    }

    private static final MaterialCatalog CATALOG = MaterialCatalog.loadDefault();
    // Exact current E04 consumers: ANY.java:131,133, not an arbitrary ANY member.
    private static final Map<MaterialId, MaterialId> TECHNICAL_LOOKS = Map.of(
        MaterialId.gt6Modern("any/quartz"), MaterialId.gt6Modern("milky_quartz"),
        MaterialId.gt6Modern("any/w"), MaterialId.gt6Modern("tungsten"));
    private static final Map<String, List<Factory>> FACTORIES = new ConcurrentHashMap<>();
    private static final Map<MaterialId, Appearance> CACHE = new ConcurrentHashMap<>();
    private static final Pattern NUMBER = Pattern.compile("-?[0-9]+(?:\\.[0-9]+)?[LlFfDd]?");

    private CompleteMaterialAppearance() {
    }

    /** Invalid user-supplied component identities stay visible without changing the stack. */
    public static Appearance display(MaterialId id) {
        return CATALOG.get(id).isEmpty() && !TECHNICAL_LOOKS.containsKey(id)
            ? new Appearance("NONE", 0xffff00ff) : require(id);
    }

    public static Appearance require(MaterialId id) {
        var target = TECHNICAL_LOOKS.get(id);
        if (target != null) return require(target);
        return CACHE.computeIfAbsent(id, materialId -> {
            var entry = CATALOG.get(materialId).orElseThrow(() ->
                new IllegalArgumentException("Unknown material appearance: " + materialId));
            Appearance result = factory(entry.factory(), entry.factoryArgumentExpressions(), 0);
            for (String property : entry.propertyCallExpressions()) {
                result = applyVisualCall(result, property, Map.of());
            }
            return result;
        });
    }

    /** Exact phase tint/family used by FL material factory calls; no surface semantics. */
    public static Appearance fluidAppearance(MaterialId id, FluidPhase phase) {
        var entry = CATALOG.get(id).orElseThrow(() ->
            new IllegalArgumentException("Unknown fluid material appearance: " + id));
        Appearance result = factory(entry.factory(), entry.factoryArgumentExpressions(), 0);
        String phaseCall = switch (phase) {
            case LIQUID -> "setRGBaLiquid(";
            case GAS -> "setRGBaGas(";
            case PLASMA -> "setRGBaPlasma(";
            case SOLID -> "setRGBaSolid(";
        };
        for (String call : entry.propertyCallExpressions()) {
            if (call.startsWith("setRGBa(") || call.startsWith("setTextures(")) {
                result = applyVisualCall(result, call, Map.of());
            } else if (call.startsWith(phaseCall)) {
                result = applyVisualCall(result,
                    "setRGBa(" + call.substring(phaseCall.length()), Map.of());
            }
        }
        return result;
    }

    private static Appearance factory(String name, List<String> arguments, int depth) {
        if (depth > 32) throw new IllegalArgumentException("Cyclic visual factory: " + name);
        // OreDictMaterial.java:242,252; MT.java:56 creates the default material.
        if (name.equals("create") && arguments.size() == 2) {
            return new Appearance("NONE", 0xffffffff);
        }
        List<Factory> candidates = FACTORIES.computeIfAbsent(name, key ->
            CATALOG.factoryProfiles(key).stream().map(profile -> parseFactory(profile.normalizedSource()))
                .sorted(Comparator.comparingInt(Factory::fixedCount).reversed()).toList());
        Factory selected = candidates.stream().filter(candidate -> matches(candidate, arguments))
            .findFirst().orElseThrow(() -> new IllegalArgumentException(
                "Unresolved visual factory overload: " + name + arguments));
        Map<String, String> bound = new HashMap<>();
        for (int index = 0; index < selected.fixedCount(); index++) {
            bound.put(selected.parameters().get(index).name(), arguments.get(index));
        }
        if (selected.fixedCount() < selected.parameters().size()) {
            bound.put(selected.parameters().getLast().name(),
                String.join(",", arguments.subList(selected.fixedCount(), arguments.size())));
        }
        String body = selected.body();
        // The wood/stone factories assign create(...) to rMaterial before
        // attaching ore-dictionary behavior; their visual inputs are unchanged.
        var assignment = Pattern.compile("OreDictMaterial\\s+rMaterial\\s*=\\s*([a-zA-Z_]+)\\s*\\(")
            .matcher(body);
        var returned = Pattern.compile("\\breturn\\s+([a-zA-Z_]+)\\s*\\(").matcher(body);
        String callee;
        int open;
        if (assignment.find()) {
            callee = assignment.group(1);
            open = assignment.end() - 1;
        } else if (returned.find()) {
            callee = returned.group(1);
            open = returned.end() - 1;
        } else {
            throw new IllegalArgumentException("Unresolved factory body: " + name);
        }
        int close = closing(body, open);
        List<String> forwarded = split(body.substring(open + 1, close)).stream()
            .map(argument -> substitute(argument, bound)).flatMap(value -> split(value).stream()).toList();
        Appearance result = factory(callee, forwarded, depth + 1);
        var visual = Pattern.compile("\\.(setRGBa|setTextures)\\s*\\(").matcher(body.substring(close + 1));
        String tail = body.substring(close + 1);
        while (visual.find()) {
            int end = closing(tail, visual.end() - 1);
            result = applyVisualCall(result, tail.substring(visual.start() + 1, end + 1), bound);
        }
        return result;
    }

    private static Appearance applyVisualCall(Appearance appearance, String call, Map<String, String> bound) {
        if (call.startsWith("setTextures(")) {
            String set = substitute(call.substring(12, call.length() - 1), bound).trim();
            if (!set.startsWith("SET_")) throw new IllegalArgumentException("Unresolved texture expression: " + set);
            return new Appearance(set.substring(4), appearance.argb());
        }
        if (call.startsWith("setRGBa(")) {
            List<String> values = split(call.substring(8, call.length() - 1));
            if (values.size() != 4) throw new IllegalArgumentException("Unresolved RGBA expression: " + call);
            int red = channel(substitute(values.get(0), bound));
            int green = channel(substitute(values.get(1), bound));
            int blue = channel(substitute(values.get(2), bound));
            int alpha = channel(substitute(values.get(3), bound));
            return new Appearance(appearance.textureSet(), alpha << 24 | red << 16 | green << 8 | blue);
        }
        return appearance;
    }

    private static int channel(String value) {
        if (!value.matches("-?[0-9]+[Ll]?")) {
            throw new IllegalArgumentException("Unresolved material color: " + value);
        }
        // UT.Code.bind8 clamps the legacy long input into [0,255].
        return (int) Math.max(0, Math.min(255, Long.parseLong(value.replaceAll("[Ll]$", ""))));
    }

    private static Factory parseFactory(String source) {
        int open = source.indexOf('(');
        int close = closing(source, open);
        List<Parameter> parameters = split(source.substring(open + 1, close)).stream().map(parameter -> {
            int space = parameter.lastIndexOf(' ');
            return new Parameter(parameter.substring(0, space).trim(), parameter.substring(space + 1).trim());
        }).toList();
        return new Factory(parameters, source.substring(source.indexOf('{', close) + 1));
    }

    private static boolean matches(Factory factory, List<String> arguments) {
        int fixed = factory.fixedCount();
        if (arguments.size() < fixed || (fixed == factory.parameters().size() && arguments.size() != fixed)) {
            return false;
        }
        for (int index = 0; index < fixed; index++) {
            Parameter parameter = factory.parameters().get(index);
            String value = arguments.get(index);
            if (parameter.type().equals("TextureSet[]") && !value.startsWith("SET_")) return false;
            if (parameter.name().matches("a[RGBA]")) {
                if (!NUMBER.matcher(value).matches()) return false;
            }
            if (parameter.type().equals("String") && (value.startsWith("SET_") || NUMBER.matcher(value).matches())) {
                return false;
            }
            if (parameter.type().startsWith("TagData") && (value.startsWith("SET_") || NUMBER.matcher(value).matches())) {
                return false;
            }
        }
        return true;
    }

    private static String substitute(String expression, Map<String, String> values) {
        String result = expression.trim();
        for (var entry : values.entrySet()) {
            result = result.replaceAll("\\b" + Pattern.quote(entry.getKey()) + "\\b",
                java.util.regex.Matcher.quoteReplacement(entry.getValue()));
        }
        return result;
    }

    private static int closing(String source, int open) {
        int depth = 0;
        boolean quoted = false;
        for (int index = open; index < source.length(); index++) {
            char character = source.charAt(index);
            if (character == '"' && (index == 0 || source.charAt(index - 1) != '\\')) quoted = !quoted;
            if (quoted) continue;
            if (character == '(') depth++;
            if (character == ')' && --depth == 0) return index;
        }
        throw new IllegalArgumentException("Unclosed visual expression: " + source);
    }

    private static List<String> split(String source) {
        if (source.isBlank()) return List.of();
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        boolean quoted = false;
        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index);
            if (character == '"' && (index == 0 || source.charAt(index - 1) != '\\')) quoted = !quoted;
            if (quoted) continue;
            if (character == '(' || character == '[' || character == '{') depth++;
            if (character == ')' || character == ']' || character == '}') depth--;
            if (character == ',' && depth == 0) {
                result.add(source.substring(start, index).trim());
                start = index + 1;
            }
        }
        result.add(source.substring(start).trim());
        return List.copyOf(result);
    }
}
