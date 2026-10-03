// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the static material declarations in the pinned GT6 {@code MT.java} without loading GT6.
 * The parser is deliberately narrow and fail-closed: an unfamiliar declaration shape is rejected.
 */
final class LegacyMaterialParser {
    private static final Pattern DECLARATION = Pattern.compile(
        "\\bpublic\\s+static\\s+final\\s+OreDictMaterial\\b(?!\\s*\\[)"
    );
    private static final Pattern NESTED_CLASS = Pattern.compile(
        "\\bpublic\\s+static\\s+class\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\{"
    );
    private static final Pattern ASSIGNMENT = Pattern.compile(
        "^\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*(.+?)\\s*$",
        Pattern.DOTALL
    );
    private static final Pattern FACTORY = Pattern.compile(
        "^\\s*([a-z][A-Za-z0-9_]*)\\s*\\("
    );
    private static final Pattern SIMPLE_REFERENCE = Pattern.compile(
        "(?:MT\\.)?(?:(TECH|OREMATS|STONES|WOODS|UNUSED)\\.)?([A-Za-z_][A-Za-z0-9_]*)"
    );
    private static final Pattern EXTERNAL_REFERENCE = Pattern.compile(
        "[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+"
    );
    private static final Pattern METHOD_START = Pattern.compile(
        "\\b(?:public\\s+|protected\\s+|private\\s+)?static\\s+OreDictMaterial\\s+"
            + "([a-z][A-Za-z0-9_]*)\\s*\\("
    );
    private static final Pattern CHAINED_FACTORY = Pattern.compile(
        "^\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*([a-z][A-Za-z0-9_]*\\s*\\(.*)$",
        Pattern.DOTALL
    );

    private LegacyMaterialParser() {
    }

    static ParsedCatalog parse(Path sourceFile) throws IOException {
        return parse(Files.readString(sourceFile, StandardCharsets.UTF_8));
    }

    static ParsedCatalog parse(String original) {
        String sanitized = JavaSourceSanitizer.stripComments(original);
        List<String> originalLines = original.lines().toList();
        List<ClassRange> classRanges = classRanges(sanitized);
        Map<String, HelperDefinition> helpers = helperDefinitions(sanitized, originalLines);
        List<DefinitionDraft> definitions = new ArrayList<>();
        List<AliasDraft> aliases = new ArrayList<>();
        Set<String> pendingSymbols = new LinkedHashSet<>();

        Matcher declarations = DECLARATION.matcher(sanitized);
        while (declarations.find()) {
            int bodyStart = declarations.end();
            int bodyEnd = findTopLevelTerminator(sanitized, bodyStart, ';');
            if (bodyEnd < 0) {
                throw new IllegalArgumentException(
                    "Unterminated OreDictMaterial declaration at line " + lineAt(sanitized, declarations.start())
                );
            }
            String section = sectionAt(classRanges, declarations.start());
            List<Slice> variables = splitTopLevel(sanitized, bodyStart, bodyEnd, ',');
            for (Slice variable : variables) {
                if (variable.text().isBlank()) {
                    continue;
                }
                Matcher assignment = ASSIGNMENT.matcher(variable.text());
                if (!assignment.matches()) {
                    String bareSymbol = variable.text().strip();
                    if (bareSymbol.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                        pendingSymbols.add(qualified(section, bareSymbol));
                        continue;
                    }
                    throw new IllegalArgumentException("Unsupported material declaration at line "
                        + lineAt(sanitized, variable.absoluteStart()) + ": " + normalize(variable.text()));
                }
                String symbol = assignment.group(1);
                String expression = assignment.group(2).strip();
                int expressionOffset = variable.absoluteStart() + assignment.start(2);
                int line = lineAt(sanitized, expressionOffset);
                String sourceLine = line <= originalLines.size() ? originalLines.get(line - 1).strip() : "";
                Matcher factory = FACTORY.matcher(expression);
                Matcher chained = CHAINED_FACTORY.matcher(expression);
                String canonicalSymbol = symbol;
                if (!factory.find() && chained.matches()) {
                    canonicalSymbol = chained.group(1);
                    expression = chained.group(2).strip();
                    factory = FACTORY.matcher(expression);
                    if (!factory.find()) {
                        throw new IllegalArgumentException("Malformed chained factory at line " + line);
                    }
                    aliases.add(new AliasDraft(
                        qualified(section, symbol), section, symbol, canonicalSymbol, line, sourceLine
                    ));
                }
                if (factory.find(0)) {
                    definitions.add(parseDefinition(
                        section,
                        canonicalSymbol,
                        expression,
                        expressionOffset,
                        line,
                        sourceLine,
                        factory.group(1),
                        helpers
                    ));
                } else {
                    aliases.add(new AliasDraft(
                        qualified(section, symbol),
                        section,
                        symbol,
                        normalize(expression),
                        line,
                        sourceLine
                    ));
                }
            }
            declarations.region(bodyEnd + 1, sanitized.length());
        }

        Map<String, DefinitionDraft> bySymbol = new LinkedHashMap<>();
        for (DefinitionDraft definition : definitions) {
            if (bySymbol.put(definition.qualifiedSymbol(), definition) != null) {
                throw new IllegalArgumentException(
                    "Duplicate canonical material symbol: " + definition.qualifiedSymbol()
                );
            }
        }
        for (String pending : pendingSymbols) {
            if (!bySymbol.containsKey(pending)) {
                throw new IllegalArgumentException("Unresolved bare material declaration: " + pending);
            }
        }

        Map<String, LinkedHashSet<String>> aliasesByTarget = new HashMap<>();
        List<AliasResolution> resolvedAliases = new ArrayList<>();
        for (AliasDraft alias : aliases) {
            String target = resolveReference(alias.expression(), alias.section(), bySymbol.keySet());
            if (target != null) {
                aliasesByTarget.computeIfAbsent(target, ignored -> new LinkedHashSet<>())
                    .add(alias.qualifiedSymbol());
                resolvedAliases.add(new AliasResolution(
                    alias.qualifiedSymbol(), target, "CANONICAL_ALIAS", alias.line(), alias.sourceLine()
                ));
            } else if (EXTERNAL_REFERENCE.matcher(alias.expression()).matches()) {
                resolvedAliases.add(new AliasResolution(
                    alias.qualifiedSymbol(), alias.expression(), "PHASE_13_COMPAT",
                    alias.line(), alias.sourceLine()
                ));
            } else {
                throw new IllegalArgumentException(
                    "Unresolved material alias " + alias.qualifiedSymbol() + " = " + alias.expression()
                );
            }
        }

        List<ParsedMaterial> materials = definitions.stream().map(definition -> new ParsedMaterial(
            definition.qualifiedSymbol(),
            definition.section(),
            definition.symbol(),
            definition.factory(),
            definition.legacyId(),
            definition.oreDictionaryName(),
            definition.factoryArguments(),
            definition.propertyCalls(),
            List.copyOf(aliasesByTarget.getOrDefault(
                definition.qualifiedSymbol(), new LinkedHashSet<>()
            )),
            definition.line(),
            definition.sourceLine(),
            definition.normalizedExpression()
        )).sorted(Comparator.comparing(ParsedMaterial::qualifiedSymbol)).toList();
        resolvedAliases.sort(Comparator.comparing(AliasResolution::alias));
        return new ParsedCatalog(materials, List.copyOf(resolvedAliases), factoryProfiles(sanitized));
    }

    private static DefinitionDraft parseDefinition(
        String section,
        String symbol,
        String expression,
        int expressionOffset,
        int line,
        String sourceLine,
        String factory,
        Map<String, HelperDefinition> helpers
    ) {
        int open = expression.indexOf('(', expression.indexOf(factory) + factory.length());
        int close = findMatching(expression, open, '(', ')');
        if (close < 0) {
            throw new IllegalArgumentException("Unterminated material factory at line " + line);
        }
        List<String> arguments = splitTopLevel(expression, open + 1, close, ',').stream()
            .map(slice -> normalize(slice.text()))
            .filter(value -> !value.isBlank())
            .toList();
        String legacyId;
        String oreDictionaryName;
        String semanticFactory = factory;
        int semanticLine = line;
        String semanticSourceLine = sourceLine;
        List<PropertyCall> inheritedCalls = List.of();
        if (factory.equals("unknown") && !arguments.isEmpty()
                && arguments.getFirst().matches("\\d+")) {
            legacyId = arguments.getFirst();
            oreDictionaryName = unknownElementName(Integer.parseInt(legacyId));
        } else if (!arguments.isEmpty() && arguments.getFirst().matches("-?\\d+")) {
            legacyId = arguments.getFirst();
            oreDictionaryName = arguments.size() > 1 && arguments.get(1).startsWith("\"")
                ? requireStringLiteral(arguments, 1, line)
                : symbol;
        } else if (arguments.isEmpty() && helpers.containsKey(factory)) {
            HelperDefinition helper = helpers.get(factory);
            semanticFactory = helper.factory();
            legacyId = helper.legacyId();
            oreDictionaryName = helper.oreDictionaryName();
            arguments = helper.factoryArguments();
            inheritedCalls = helper.propertyCalls();
            semanticLine = helper.line();
            semanticSourceLine = helper.sourceLine();
        } else if (arguments.isEmpty()) {
            throw new IllegalArgumentException(
                "Unknown zero-argument material helper '" + factory + "' at line " + line
                    + "; parsed helper count=" + helpers.size()
            );
        } else {
            legacyId = factory + ":" + qualified(section, symbol);
            oreDictionaryName = requireStringLiteral(arguments, 0, line);
        }

        List<PropertyCall> calls = new ArrayList<>(inheritedCalls);
        int cursor = close + 1;
        while (cursor < expression.length()) {
            while (cursor < expression.length() && Character.isWhitespace(expression.charAt(cursor))) {
                cursor++;
            }
            if (cursor >= expression.length()) {
                break;
            }
            if (expression.charAt(cursor) != '.') {
                throw new IllegalArgumentException(
                    "Unexpected material expression tail at line " + line + ": "
                        + normalize(expression.substring(cursor))
                );
            }
            cursor++;
            int nameStart = cursor;
            while (cursor < expression.length()
                    && Character.isJavaIdentifierPart(expression.charAt(cursor))) {
                cursor++;
            }
            String name = expression.substring(nameStart, cursor);
            while (cursor < expression.length() && Character.isWhitespace(expression.charAt(cursor))) {
                cursor++;
            }
            if (name.isEmpty() || cursor >= expression.length() || expression.charAt(cursor) != '(') {
                throw new IllegalArgumentException("Malformed property call at line " + line);
            }
            int propertyClose = findMatching(expression, cursor, '(', ')');
            if (propertyClose < 0) {
                throw new IllegalArgumentException("Unterminated property call at line " + line);
            }
            List<String> propertyArguments = splitTopLevel(
                expression, cursor + 1, propertyClose, ','
            ).stream().map(slice -> normalize(slice.text()))
                .filter(value -> !value.isBlank()).toList();
            calls.add(new PropertyCall(name, propertyArguments));
            cursor = propertyClose + 1;
        }

        return new DefinitionDraft(
            qualified(section, symbol), section, symbol, semanticFactory, legacyId, oreDictionaryName,
            List.copyOf(arguments), List.copyOf(calls), semanticLine, semanticSourceLine,
            normalize(expression),
            expressionOffset
        );
    }

    private static Map<String, HelperDefinition> helperDefinitions(
        String source,
        List<String> originalLines
    ) {
        Map<String, HelperDefinition> helpers = new HashMap<>();
        Matcher matcher = METHOD_START.matcher(source);
        while (matcher.find()) {
            String name = matcher.group(1);
            int parametersOpen = matcher.end() - 1;
            int parametersClose = findMatching(source, parametersOpen, '(', ')');
            if (parametersClose < 0) {
                throw new IllegalArgumentException("Unterminated material helper parameters: " + name);
            }
            int bodyOpen = parametersClose + 1;
            while (bodyOpen < source.length() && Character.isWhitespace(source.charAt(bodyOpen))) {
                bodyOpen++;
            }
            if (bodyOpen >= source.length() || source.charAt(bodyOpen) != '{') {
                continue;
            }
            int bodyClose = findMatching(source, bodyOpen, '{', '}');
            if (bodyClose < 0) {
                throw new IllegalArgumentException("Unterminated material helper body: " + name);
            }
            String body = source.substring(bodyOpen + 1, bodyClose).strip();
            if (!body.startsWith("return ")) {
                matcher.region(bodyClose + 1, source.length());
                continue;
            }
            int semicolon = findTopLevelTerminator(body, "return ".length(), ';');
            if (semicolon < 0) {
                throw new IllegalArgumentException("Unterminated material helper return: " + name);
            }
            String expression = body.substring("return ".length(), semicolon).strip();
            Matcher factory = FACTORY.matcher(expression);
            if (!factory.find()) {
                matcher.region(bodyClose + 1, source.length());
                continue;
            }
            int open = expression.indexOf('(', factory.end() - 1);
            int close = findMatching(expression, open, '(', ')');
            if (close < 0) {
                throw new IllegalArgumentException("Unterminated helper factory: " + name);
            }
            List<String> arguments = splitTopLevel(expression, open + 1, close, ',').stream()
                .map(slice -> normalize(slice.text()))
                .filter(value -> !value.isBlank())
                .toList();
            if (arguments.size() < 2 || !arguments.getFirst().matches("-?\\d+")
                    || !arguments.get(1).startsWith("\"")) {
                matcher.region(bodyClose + 1, source.length());
                continue;
            }
            int line = lineAt(source, bodyOpen + 1 + body.indexOf(expression));
            List<PropertyCall> calls = parsePropertyCalls(expression, close + 1, line);
            HelperDefinition helper = new HelperDefinition(
                factory.group(1),
                arguments.getFirst(),
                requireStringLiteral(arguments, 1, line),
                List.copyOf(arguments),
                calls,
                line,
                line <= originalLines.size() ? originalLines.get(line - 1).strip() : ""
            );
            if (helpers.put(name, helper) != null) {
                throw new IllegalArgumentException("Duplicate material helper: " + name);
            }
            matcher.region(bodyClose + 1, source.length());
        }
        return Map.copyOf(helpers);
    }

    private static List<FactoryProfile> factoryProfiles(String source) {
        List<FactoryProfile> profiles = new ArrayList<>();
        Matcher matcher = METHOD_START.matcher(source);
        while (matcher.find()) {
            int parametersOpen = matcher.end() - 1;
            int parametersClose = findMatching(source, parametersOpen, '(', ')');
            if (parametersClose < 0) {
                throw new IllegalArgumentException("Unterminated material helper parameters");
            }
            int bodyOpen = parametersClose + 1;
            while (bodyOpen < source.length() && Character.isWhitespace(source.charAt(bodyOpen))) {
                bodyOpen++;
            }
            if (bodyOpen >= source.length() || source.charAt(bodyOpen) != '{') {
                continue;
            }
            int bodyClose = findMatching(source, bodyOpen, '{', '}');
            if (bodyClose < 0) {
                throw new IllegalArgumentException("Unterminated material helper body: " + matcher.group(1));
            }
            profiles.add(new FactoryProfile(
                matcher.group(1),
                lineAt(source, matcher.start()),
                normalize(source.substring(matcher.start(), bodyClose + 1))
            ));
            matcher.region(bodyClose + 1, source.length());
        }
        return profiles.stream()
            .sorted(Comparator.comparing(FactoryProfile::factory).thenComparingInt(FactoryProfile::line))
            .toList();
    }

    private static List<PropertyCall> parsePropertyCalls(String expression, int start, int line) {
        List<PropertyCall> calls = new ArrayList<>();
        int cursor = start;
        while (cursor < expression.length()) {
            while (cursor < expression.length() && Character.isWhitespace(expression.charAt(cursor))) {
                cursor++;
            }
            if (cursor >= expression.length()) {
                break;
            }
            if (expression.charAt(cursor) != '.') {
                break;
            }
            cursor++;
            int nameStart = cursor;
            while (cursor < expression.length()
                    && Character.isJavaIdentifierPart(expression.charAt(cursor))) {
                cursor++;
            }
            String callName = expression.substring(nameStart, cursor);
            while (cursor < expression.length() && Character.isWhitespace(expression.charAt(cursor))) {
                cursor++;
            }
            if (callName.isEmpty() || cursor >= expression.length() || expression.charAt(cursor) != '(') {
                throw new IllegalArgumentException("Malformed helper property call at line " + line);
            }
            int close = findMatching(expression, cursor, '(', ')');
            if (close < 0) {
                throw new IllegalArgumentException("Unterminated helper property call at line " + line);
            }
            List<String> arguments = splitTopLevel(expression, cursor + 1, close, ',').stream()
                .map(slice -> normalize(slice.text()))
                .filter(value -> !value.isBlank()).toList();
            calls.add(new PropertyCall(callName, arguments));
            cursor = close + 1;
        }
        return List.copyOf(calls);
    }

    private static String requireStringLiteral(List<String> arguments, int index, int line) {
        if (index >= arguments.size()) {
            throw new IllegalArgumentException("Missing material name at line " + line);
        }
        String value = arguments.get(index);
        if (value.length() < 2 || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
            throw new IllegalArgumentException("Material name is not a string literal at line " + line);
        }
        return unescapeJava(value.substring(1, value.length() - 1));
    }

    private static String unescapeJava(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (!escaped) {
                if (current == '\\') {
                    escaped = true;
                } else {
                    result.append(current);
                }
            } else {
                result.append(switch (current) {
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    case 't' -> '\t';
                    default -> current;
                });
                escaped = false;
            }
        }
        if (escaped) {
            result.append('\\');
        }
        return result.toString();
    }

    private static String resolveReference(
        String expression,
        String section,
        Set<String> canonicalSymbols
    ) {
        Matcher reference = SIMPLE_REFERENCE.matcher(expression);
        if (!reference.matches()) {
            return null;
        }
        String explicitSection = reference.group(1);
        String symbol = reference.group(2);
        if (explicitSection != null) {
            String qualified = qualified(explicitSection, symbol);
            return canonicalSymbols.contains(qualified) ? qualified : null;
        }
        String local = qualified(section, symbol);
        if (canonicalSymbols.contains(local)) {
            return local;
        }
        String root = qualified("ROOT", symbol);
        return canonicalSymbols.contains(root) ? root : null;
    }

    private static List<ClassRange> classRanges(String source) {
        List<ClassRange> ranges = new ArrayList<>();
        Matcher matcher = NESTED_CLASS.matcher(source);
        while (matcher.find()) {
            int open = matcher.end() - 1;
            int close = findMatching(source, open, '{', '}');
            if (close < 0) {
                throw new IllegalArgumentException("Unterminated nested material class " + matcher.group(1));
            }
            ranges.add(new ClassRange(matcher.group(1), open, close));
        }
        return List.copyOf(ranges);
    }

    private static String sectionAt(List<ClassRange> ranges, int offset) {
        return ranges.stream()
            .filter(range -> offset > range.start() && offset < range.end())
            .min(Comparator.comparingInt(range -> range.end() - range.start()))
            .map(ClassRange::name)
            .orElse("ROOT");
    }

    private static String qualified(String section, String symbol) {
        return section.equals("ROOT") ? "MT." + symbol : "MT." + section + "." + symbol;
    }

    private static int findTopLevelTerminator(String source, int start, char terminator) {
        int parentheses = 0;
        int brackets = 0;
        int braces = 0;
        boolean string = false;
        boolean character = false;
        boolean escaped = false;
        for (int index = start; index < source.length(); index++) {
            char current = source.charAt(index);
            if (string || character) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if ((string && current == '"') || (character && current == '\'')) {
                    string = false;
                    character = false;
                }
                continue;
            }
            if (current == '"') {
                string = true;
            } else if (current == '\'') {
                character = true;
            } else if (current == '(') {
                parentheses++;
            } else if (current == ')') {
                parentheses--;
            } else if (current == '[') {
                brackets++;
            } else if (current == ']') {
                brackets--;
            } else if (current == '{') {
                braces++;
            } else if (current == '}') {
                braces--;
            } else if (current == terminator && parentheses == 0 && brackets == 0 && braces == 0) {
                return index;
            }
        }
        return -1;
    }

    private static int findMatching(String source, int open, char opening, char closing) {
        int depth = 0;
        boolean string = false;
        boolean character = false;
        boolean escaped = false;
        for (int index = open; index < source.length(); index++) {
            char current = source.charAt(index);
            if (string || character) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if ((string && current == '"') || (character && current == '\'')) {
                    string = false;
                    character = false;
                }
                continue;
            }
            if (current == '"') {
                string = true;
            } else if (current == '\'') {
                character = true;
            } else if (current == opening) {
                depth++;
            } else if (current == closing && --depth == 0) {
                return index;
            }
        }
        return -1;
    }

    private static List<Slice> splitTopLevel(
        String source,
        int start,
        int end,
        char delimiter
    ) {
        List<Slice> values = new ArrayList<>();
        int valueStart = start;
        int parentheses = 0;
        int brackets = 0;
        int braces = 0;
        boolean string = false;
        boolean character = false;
        boolean escaped = false;
        for (int index = start; index < end; index++) {
            char current = source.charAt(index);
            if (string || character) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if ((string && current == '"') || (character && current == '\'')) {
                    string = false;
                    character = false;
                }
                continue;
            }
            if (current == '"') {
                string = true;
            } else if (current == '\'') {
                character = true;
            } else if (current == '(') {
                parentheses++;
            } else if (current == ')') {
                parentheses--;
            } else if (current == '[') {
                brackets++;
            } else if (current == ']') {
                brackets--;
            } else if (current == '{') {
                braces++;
            } else if (current == '}') {
                braces--;
            } else if (current == delimiter && parentheses == 0 && brackets == 0 && braces == 0) {
                values.add(new Slice(source.substring(valueStart, index), valueStart));
                valueStart = index + 1;
            }
        }
        values.add(new Slice(source.substring(valueStart, end), valueStart));
        return List.copyOf(values);
    }

    private static int lineAt(String source, int offset) {
        int line = 1;
        for (int index = 0; index < offset; index++) {
            if (source.charAt(index) == '\n') {
                line++;
            }
        }
        return line;
    }

    static String normalize(String value) {
        return value.strip().replaceAll("\\s+", " ");
    }

    static String unknownElementName(int legacyId) {
        int protons = legacyId / 10;
        if (protons < 100 || protons > 999) {
            throw new IllegalArgumentException("Unsupported synthetic element ID: " + legacyId);
        }
        String[] hundreds = {"", "Un", "Bi", "Tri", "Quad", "Pent", "Hex", "Sept", "Oct", "Enn"};
        String[] tens = {"nil", "un", "bi", "tri", "quad", "pent", "hex", "sept", "oct", "enn"};
        String[] ones = {
            "nilium", "unium", "bium", "trium", "quadium",
            "pentium", "hexium", "septium", "octium", "ennium"
        };
        return hundreds[protons / 100] + tens[(protons / 10) % 10] + ones[protons % 10];
    }

    record PropertyCall(String name, List<String> arguments) {
        PropertyCall {
            arguments = List.copyOf(arguments);
        }
    }

    record ParsedMaterial(
        String qualifiedSymbol,
        String section,
        String symbol,
        String factory,
        String legacyId,
        String oreDictionaryName,
        List<String> factoryArguments,
        List<PropertyCall> propertyCalls,
        List<String> aliases,
        int line,
        String sourceLine,
        String normalizedExpression
    ) {
        ParsedMaterial {
            factoryArguments = List.copyOf(factoryArguments);
            propertyCalls = List.copyOf(propertyCalls);
            aliases = List.copyOf(aliases);
        }
    }

    record AliasResolution(
        String alias,
        String target,
        String resolution,
        int line,
        String sourceLine
    ) {
    }

    record ParsedCatalog(
        List<ParsedMaterial> materials,
        List<AliasResolution> aliases,
        List<FactoryProfile> factoryProfiles
    ) {
        ParsedCatalog {
            materials = List.copyOf(materials);
            aliases = List.copyOf(aliases);
            factoryProfiles = List.copyOf(factoryProfiles);
        }
    }

    record FactoryProfile(String factory, int line, String normalizedSource) {
    }

    private record DefinitionDraft(
        String qualifiedSymbol,
        String section,
        String symbol,
        String factory,
        String legacyId,
        String oreDictionaryName,
        List<String> factoryArguments,
        List<PropertyCall> propertyCalls,
        int line,
        String sourceLine,
        String normalizedExpression,
        int expressionOffset
    ) {
    }

    private record AliasDraft(
        String qualifiedSymbol,
        String section,
        String symbol,
        String expression,
        int line,
        String sourceLine
    ) {
    }

    private record Slice(String text, int absoluteStart) {
    }

    private record ClassRange(String name, int start, int end) {
    }

    private record HelperDefinition(
        String factory,
        String legacyId,
        String oreDictionaryName,
        List<String> factoryArguments,
        List<PropertyCall> propertyCalls,
        int line,
        String sourceLine
    ) {
    }
}
