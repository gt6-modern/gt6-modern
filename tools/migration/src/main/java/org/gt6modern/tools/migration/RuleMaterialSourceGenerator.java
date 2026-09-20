// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/** Extracts the supplemental material semantics absent from material-catalog.tsv. */
public final class RuleMaterialSourceGenerator {
    private RuleMaterialSourceGenerator() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3 || (args.length == 3 && !args[2].equals("verify")))
            throw new IllegalArgumentException("Usage: legacy-root output-worktree [verify]");
        boolean verify = args.length == 3;
        Path legacy = Path.of(args[0]).resolve("src/main/java/gregapi/data");
        String tags = Files.readString(legacy.resolve("TD.java"));
        StringBuilder result = new StringBuilder("schemaVersion\t1\n");
        var tag = Pattern.compile("\\b(\\w+)\\s*=\\s*TagData.createTagData\\(").matcher(tags);
        while (tag.find()) result.append("tag\t").append(tag.group(1)).append("\t-\n");
        var arrays = Pattern.compile("\\b(\\w+)\\s*=\\s*new TagData\\[\\]\\s*\\{([^}]+)}").matcher(tags);
        while (arrays.find()) result.append("tags\t").append(arrays.group(1)).append('\t')
            .append(normalize(arrays.group(2))).append('\n');
        String any = Files.readString(legacy.resolve("ANY.java"));
        var anyNames = Pattern.compile("(?m)^\\s*(\\w+)\\s*=\\s*any\\(").matcher(any);
        while (anyNames.find()) result.append("any-name\t").append(anyNames.group(1)).append("\t-\n");
        for (String line : any.lines().toList()) {
            var member = Pattern.compile("^\\s*(\\w+)\\s*\\.(\\w+\\s*\\(.*);\\s*$").matcher(line);
            if (member.matches()) result.append("any-init\t").append(member.group(1)).append('\t')
                .append(normalize(member.group(2))).append('\n');
        }
        String material = Files.readString(legacy.resolve("MT.java"));
        int staticStart = material.indexOf("static {", material.indexOf("TitaniumAluminide"));
        int staticEnd = material.indexOf('\n', material.indexOf('}', staticStart));
        appendMutations(result, material.substring(staticStart, staticEnd), "early");
        int techStart = material.indexOf("static void init()", material.indexOf("public static class TECH"));
        int techEnd = material.indexOf("public static class", techStart);
        if (techEnd < 0) techEnd = material.length();
        appendMutations(result, material.substring(techStart, techEnd), "late");
        String prefixes = Files.readString(legacy.resolve("OP.java"));
        var byproduct = Pattern.compile(
            "(?m)^\\s*(\\w+)\\s*\\.mByProducts\\.add\\(OM\\.stack\\(([^;]+)\\)\\);\\s*$").matcher(prefixes);
        while (byproduct.find()) result.append("form-byproduct\t").append(byproduct.group(1)).append('\t')
            .append(normalize(byproduct.group(2))).append('\n');
        Path output = Path.of(args[1]).resolve(
            "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv");
        String data = result.toString();
        boolean changed = !Files.exists(output) || !Files.readString(output).equals(data);
        if (verify) {
            if (changed) throw new IllegalStateException("Stale or missing material rule source: " + output);
            System.out.println("material-rule-source verified");
            return;
        }
        Files.createDirectories(output.getParent());
        if (changed) Files.writeString(output, data, StandardCharsets.UTF_8);
        System.out.println("material-rule-source written: " + (changed ? 1 : 0));
    }

    private static void appendMutations(StringBuilder output, String source, String phase) {
        for (String raw : source.lines().toList()) {
            String line = raw.replaceFirst("//.*$", "");
            var mutation = Pattern.compile("^\\s*([A-Za-z_][\\w.]*)\\s*\\.(.*);\\s*$").matcher(line);
            if (!mutation.matches()) continue;
            String calls = mutation.group(2);
            if (!Pattern.compile("\\b(put|remove|setCrushing|setDensity|setSmelting|setSolidifying|setOreMultiplier|setGenerifying|heat|qual|steal|addAlloyingRecipe)\\s*\\(")
                    .matcher(calls).find()) continue;
            // The two Glowstone-loop calls are separately expanded after ANY initialization.
            String kind = calls.contains("tMat") ? "late-glowstone" : phase;
            output.append(kind).append('\t').append(mutation.group(1)).append('\t')
                .append(normalize(calls)).append('\n');
        }
    }

    private static String normalize(String text) { return text.trim().replaceAll("\\s+", " "); }
}
