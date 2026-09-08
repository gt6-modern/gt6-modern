// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** F04-only projection of pinned alloy configurations, including MT.init extra recipes. */
public final class AlloyRuleSourceGenerator {
    public static final String OUTPUT =
        "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/alloy-rules.tsv";
    private static final String SOURCE = "src/main/java/gregapi/data/MT.java";
    private static final Pattern DECLARATION = Pattern.compile("^\\s*([A-Za-z0-9_]+)\\s*=");
    private static final Pattern ALLOY = Pattern.compile("\\.(setAloy|uumAloy)\\s*\\(");
    private static final Pattern EXTRA = Pattern.compile(
        "([A-Za-z0-9_.]+)\\s*\\.addAlloyingRecipe\\s*\\(\\s*new OreDictConfigurationComponent\\s*\\(");
    private static final Pattern MEMBER_LOOP = Pattern.compile(
        "\\s*for\\s*\\(OreDictMaterial\\s+(\\w+)\\s*:\\s*ANY\\.(\\w+)\\.mToThis\\)"
            + "\\s*if\\s*\\(\\1\\s*!=\\s*(\\w+)\\)\\s*\\{\\s*");
    private record SourceLine(String text, int number, Map<String, MaterialId> bindings) {}

    private AlloyRuleSourceGenerator() {}

    /** args: generate|verify, legacy checkout directory, modern repository directory. */
    public static void main(String[] args) throws IOException {
        if (args.length != 3 || !(args[0].equals("generate") || args[0].equals("verify"))) {
            throw new IllegalArgumentException("Expected generate|verify legacy-root repo-root");
        }
        String generated = project(Files.readString(Path.of(args[1]).resolve(SOURCE)),
            MaterialCatalog.loadDefault());
        Path output = Path.of(args[2]).resolve(OUTPUT);
        if (args[0].equals("verify")) {
            if (!Files.readString(output).equals(generated)) {
                throw new IllegalStateException("Alloy source projection is stale: " + output);
            }
        } else {
            boolean changed = !Files.exists(output) || !Files.readString(output).equals(generated);
            if (changed) {
                Files.createDirectories(output.getParent());
                Files.writeString(output, generated, StandardCharsets.UTF_8);
            }
            System.out.println("Alloy rules written: " + (changed ? 1 : 0));
        }
    }

    static String project(String rawSource, MaterialCatalog materials) {
        String[] lines = JavaSourceSanitizer.stripComments(rawSource).split("\\R", -1);
        StringBuilder result = new StringBuilder("schemaVersion\t1\n");
        int projected = 0;
        for (SourceLine sourceLine : expandMemberLoops(lines, materials)) {
            int index = sourceLine.number() - 1;
            String line = sourceLine.text();
            var direct = ALLOY.matcher(line);
            var extra = EXTRA.matcher(line);
            if (direct.find()) {
                var declaration = DECLARATION.matcher(line);
                if (!declaration.find()) throw unsupported(index, line);
                int open = line.indexOf('(', direct.start());
                List<String> args = arguments(line, open);
                append(result, materials, declaration.group(1), args, index + 1, sourceLine.bindings());
                projected++;
            } else if (extra.find()) {
                int open = line.indexOf('(', line.indexOf("OreDictConfigurationComponent", extra.start()));
                List<String> args = arguments(line, open);
                List<String> flattened = new ArrayList<>();
                flattened.add(args.getFirst());
                for (String stack : args.subList(1, args.size())) {
                    if (!stack.trim().startsWith("OM.stack(")) throw unsupported(index, line);
                    List<String> component = arguments(stack, stack.indexOf('('));
                    if (component.size() != 2) throw unsupported(index, line);
                    flattened.addAll(component);
                }
                append(result, materials, extra.group(1), flattened, index + 1, sourceLine.bindings());
                projected++;
            } else if (line.contains(".alloyElectrolyzer(") || line.contains(".alloyCentrifuge(")
                       || line.contains(".alloySimple(")) {
                // The pinned SiC chain uses uumMcfg(...).alloyElectrolyzer(3000,3100).
                var declaration = DECLARATION.matcher(line);
                var composition = Pattern.compile("\\.(?:uumMcfg|setMcfg)\\s*\\(").matcher(line);
                if (!declaration.find() || !composition.find()) throw unsupported(index, line);
                append(result, materials, declaration.group(1),
                    arguments(line, line.indexOf('(', composition.start())), index + 1, sourceLine.bindings());
                projected++;
            } else if (line.contains("addAlloyingRecipe(")) {
                throw unsupported(index, line);
            }
        }
        if (projected == 0) throw new IllegalStateException("No alloy configurations found");
        return result.toString();
    }

    private static List<SourceLine> expandMemberLoops(String[] lines, MaterialCatalog materials) {
        List<SourceLine> result = new ArrayList<>();
        for (int index = 0; index < lines.length; index++) {
            var loop = MEMBER_LOOP.matcher(lines[index]);
            if (!loop.matches()) {
                result.add(new SourceLine(lines[index], index + 1, Map.of()));
                continue;
            }
            int end = index + 1;
            while (end < lines.length && !lines[end].trim().equals("}")) {
                if (lines[end].contains("{") || lines[end].contains("}")) throw unsupported(end, lines[end]);
                end++;
            }
            if (end == lines.length) throw unsupported(index, lines[index]);
            MaterialId excluded = resolve(materials, loop.group(3), Map.of());
            // D135: shared ANY membership has deterministic modern order; the old HashSet had none.
            for (var member : RuleMaterialProfiles.members(loop.group(2))) {
                if (member.materialId().equals(excluded)) continue;
                Map<String, MaterialId> bindings = Map.of(loop.group(1), member.materialId());
                for (int body = index + 1; body < end; body++) {
                    result.add(new SourceLine(lines[body], body + 1, bindings));
                }
            }
            index = end;
        }
        return List.copyOf(result);
    }

    private static List<String> arguments(String source, int open) {
        return LegacyRecipeCatalogGenerator.splitArguments(source.substring(open + 1,
            LegacyRecipeCatalogGenerator.closeParen(source, open)));
    }

    private static void append(StringBuilder output, MaterialCatalog materials, String product,
                               List<String> args, int line, Map<String, MaterialId> bindings) {
        if (args.size() < 3 || args.size() % 2 != 1) throw unsupported(line - 1, args.toString());
        long divider = Long.parseLong(args.getFirst().trim());
        long total = 0;
        List<String> components = new ArrayList<>();
        for (int index = 1; index < args.size(); index += 2) {
            long amount = units(args.get(index + 1));
            total = Math.addExact(total, amount);
            components.add(resolve(materials, args.get(index), bindings) + "=" + amount);
        }
        if (divider == 0) divider = total / MaterialAmount.UNITS_PER_WHOLE;
        if (divider <= 0) throw unsupported(line - 1, args.toString());
        output.append(resolve(materials, product, bindings)).append('\t').append(divider).append('\t')
            .append(line).append('\t').append(String.join(";", components)).append('\n');
    }

    private static MaterialId resolve(MaterialCatalog materials, String symbol, Map<String, MaterialId> bindings) {
        String name = symbol.trim();
        if (bindings.containsKey(name)) return bindings.get(name);
        return materials.resolveLegacySymbol(name)
            .or(() -> materials.resolveLegacySymbol("MT." + name))
            .orElseThrow(() -> new IllegalStateException("Unresolved alloy material: " + name)).id();
    }

    private static long units(String source) {
        String expression = source.replace(" ", "");
        if (expression.equals("U")) return MaterialAmount.UNITS_PER_WHOLE;
        if (!expression.matches("[0-9]+\\*U")) {
            throw new IllegalArgumentException("Unsupported exact alloy amount: " + source);
        }
        return Math.multiplyExact(Long.parseLong(expression.substring(0, expression.length() - 2)),
            MaterialAmount.UNITS_PER_WHOLE);
    }

    private static IllegalArgumentException unsupported(int index, String source) {
        return new IllegalArgumentException("Unprojected alloy call at MT.java:" + (index + 1) + ": " + source);
    }
}
