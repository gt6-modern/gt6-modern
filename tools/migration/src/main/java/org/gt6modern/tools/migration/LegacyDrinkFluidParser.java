// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;

/** Pinned DrinksGT registration projection, independent of optional mod availability. */
final class LegacyDrinkFluidParser {
    record Effect(String legacyId, int durationTicks, int amplifier, int chancePercent) { }
    record Drink(String legacyFluid, int nutrition, float saturation, float hydration,
                 float temperatureKelvin, float temperatureEffect, List<Integer> trackers,
                 boolean eating, boolean alwaysDrinkable, boolean invisibleParticles, boolean rotten,
                 List<Effect> effects, boolean milk, boolean extinguish, boolean explosive,
                 int rebreathe, int sourceLine) { }

    private LegacyDrinkFluidParser() { }

    static List<Drink> parse(String source) {
        String clean = JavaSourceSanitizer.stripComments(source);
        var matcher = Pattern.compile("new\\s+FoodStatDrink\\s*\\(").matcher(clean);
        List<Drink> result = new ArrayList<>();
        while (matcher.find()) {
            int open = clean.indexOf('(', matcher.start());
            int close = closing(clean, open);
            List<String> args = arguments(clean.substring(open + 1, close));
            int action = args.indexOf("EnumAction.drink");
            if (action < 0) action = args.indexOf("EnumAction.eat");
            if ((action != 7 && action != 12 && action != 13) || args.size() < action + 4
                || (args.size() - action - 4) % 4 != 0) {
                throw new IllegalArgumentException("Unsupported FoodStatDrink constructor at " + matcher.start());
            }
            String first = args.getFirst();
            if (!first.startsWith("\"") && !first.startsWith("FL.create(")) {
                throw new IllegalArgumentException("Unsupported drink fluid expression: " + first);
            }
            var name = Pattern.compile("\"([^\"]+)\"").matcher(first);
            if (!name.find()) throw new IllegalArgumentException("Missing drink fluid name");
            List<Integer> trackers = new ArrayList<>();
            for (int index = 7; index < action; index++) trackers.add(integer(args.get(index)));
            while (trackers.size() < 6) trackers.add(0);
            List<Effect> effects = new ArrayList<>();
            for (int index = action + 4; index < args.size(); index += 4) {
                effects.add(new Effect(args.get(index).replaceAll("\\s+", ""),
                    integer(args.get(index + 1)), integer(args.get(index + 2)), integer(args.get(index + 3))));
            }
            int end = clean.indexOf(';', close);
            if (end < 0) throw new IllegalArgumentException("Unterminated drink declaration");
            String tail = clean.substring(close + 1, end).replaceAll("\\s+", "");
            var breathe = Pattern.compile("\\.setRebreathe\\((\\d+)\\)").matcher(tail);
            result.add(new Drink(name.group(1), integer(args.get(2)), number(args.get(3)),
                number(args.get(4)), number(args.get(5)), number(args.get(6)), List.copyOf(trackers),
                args.get(action).equals("EnumAction.eat"), bool(args.get(action + 1)), bool(args.get(action + 2)), bool(args.get(action + 3)),
                List.copyOf(effects), tail.contains(".setMilk()"), tail.contains(".setExtinguish()"),
                tail.contains(".setExplosive()"), breathe.find() ? Integer.parseInt(breathe.group(1)) : 0,
                1 + (int) clean.substring(0, matcher.start()).chars().filter(c -> c == '\n').count()));
        }
        return List.copyOf(result);
    }
    private static boolean bool(String value) {
        return switch (value) {
            case "T", "true" -> true;
            case "F", "false" -> false;
            default -> throw new IllegalArgumentException("Unsupported drink boolean: " + value);
        };
    }
    private static int integer(String value) {
        float parsed = number(value);
        if (parsed != (int) parsed) throw new IllegalArgumentException("Non-integer drink field: " + value);
        return (int) parsed;
    }
    private static float number(String expression) {
        String value = expression.replaceAll("\\s+", "").replace("C", "273").replaceAll("[fF]$", "");
        int plus = value.indexOf('+', 1);
        if (plus >= 0) return number(value.substring(0, plus)) + number(value.substring(plus + 1));
        int minus = value.indexOf('-', 1);
        if (minus >= 0) return number(value.substring(0, minus)) - number(value.substring(minus + 1));
        int times = value.indexOf('*');
        if (times >= 0) return number(value.substring(0, times)) * number(value.substring(times + 1));
        return Float.parseFloat(value);
    }
    private static List<String> arguments(String value) {
        List<String> result = new ArrayList<>();
        int start = 0;
        boolean quoted = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && quoted) { i++; continue; }
            if (c == '"') { quoted = !quoted; continue; }
            if (quoted) continue;
            if (c == '(') { i = closing(value, i); continue; }
            if (c == ',') { result.add(value.substring(start, i).strip()); start = i + 1; }
        }
        result.add(value.substring(start).strip());
        return result;
    }
    private static int closing(String value, int open) {
        int depth = 0;
        boolean quoted = false;
        for (int i = open; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && quoted) { i++; continue; }
            if (c == '"') { quoted = !quoted; continue; }
            if (quoted) continue;
            if (c == '(') depth++;
            if (c == ')' && --depth == 0) return i;
        }
        throw new IllegalArgumentException("Unclosed drink expression");
    }
}
