// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Restricted expression grammar for the pinned material declarations; never executes Java. */
final class RuleMaterialExpressions {
    private RuleMaterialExpressions() {}

    static List<String> split(String text, char separator) {
        List<String> result = new ArrayList<>();
        int start = 0, depth = 0;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && (i == 0 || text.charAt(i - 1) != '\\')) quoted = !quoted;
            if (quoted) continue;
            if (c == '(' || c == '{' || c == '[') depth++;
            if (c == ')' || c == '}' || c == ']') depth--;
            if (depth == 0 && c == separator) {
                result.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        if (start < text.length()) result.add(text.substring(start).trim());
        return result;
    }

    static int close(String text, int open) {
        int depth = 0;
        boolean quoted = false;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && (i == 0 || text.charAt(i - 1) != '\\')) quoted = !quoted;
            if (quoted) continue;
            if (c == '(') depth++;
            if (c == ')' && --depth == 0) return i;
        }
        throw new IllegalArgumentException("Unclosed expression: " + text);
    }

    record Call(String name, List<String> arguments) {}
    static List<Call> calls(String text) {
        List<Call> result = new ArrayList<>();
        int pos = 0;
        while (pos < text.length()) {
            while (pos < text.length() && (Character.isWhitespace(text.charAt(pos))
                    || text.charAt(pos) == '.')) pos++;
            if (pos == text.length() || text.charAt(pos) == ';') break;
            int open = text.indexOf('(', pos);
            if (open < 0) throw new IllegalArgumentException("Invalid call: " + text);
            int end = close(text, open);
            result.add(new Call(text.substring(pos, open).trim(), split(text.substring(open + 1, end), ',')));
            pos = end + 1;
        }
        return result;
    }

    static Number number(String text, Function<String, Number> resolve) {
        Parser parser = new Parser(text.replaceAll("\\s+", ""), resolve);
        Number value = parser.sum();
        if (parser.pos != parser.text.length()) throw new IllegalArgumentException("Unresolved number: " + text);
        return value;
    }

    private static final class Parser {
        final String text;
        final Function<String, Number> resolve;
        int pos;
        Parser(String text, Function<String, Number> resolve) { this.text = text; this.resolve = resolve; }
        Number sum() {
            Number value = product();
            while (pos < text.length() && (text.charAt(pos) == '+' || text.charAt(pos) == '-')) {
                char op = text.charAt(pos++);
                value = apply(value, product(), op);
            }
            return value;
        }
        Number product() {
            Number value = atom();
            while (pos < text.length() && "*/%".indexOf(text.charAt(pos)) >= 0) {
                char op = text.charAt(pos++);
                value = apply(value, atom(), op);
            }
            return value;
        }
        Number atom() {
            if (pos >= text.length()) throw new IllegalArgumentException("Missing numeric operand: " + text);
            if (text.charAt(pos) == '-') { pos++; return apply(0L, atom(), '-'); }
            if (text.charAt(pos) == '+') { pos++; return atom(); }
            if (text.charAt(pos) == '(') {
                pos++;
                Number value = sum();
                if (pos >= text.length() || text.charAt(pos++) != ')') throw new IllegalArgumentException(text);
                return value;
            }
            int start = pos;
            while (pos < text.length() && (Character.isJavaIdentifierPart(text.charAt(pos))
                    || text.charAt(pos) == '.')) pos++;
            String token = text.substring(start, pos);
            if (token.matches("\\d+[lL]?")) return Long.parseLong(token.replaceAll("[lL]$", ""));
            if (token.matches("\\d*\\.\\d+[dDfF]?")) return Double.parseDouble(token.replaceAll("[dDfF]$", ""));
            if (token.isEmpty()) throw new IllegalArgumentException("Unresolved numeric token: " + text);
            return resolve.apply(token);
        }
        static Number apply(Number a, Number b, char op) {
            if (a instanceof Double || b instanceof Double) {
                double x = a.doubleValue(), y = b.doubleValue();
                return switch (op) { case '+' -> x + y; case '-' -> x - y; case '*' -> x * y;
                    case '/' -> x / y; default -> x % y; };
            }
            long x = a.longValue(), y = b.longValue();
            return switch (op) { case '+' -> x + y; case '-' -> x - y; case '*' -> x * y;
                case '/' -> x / y; default -> x % y; };
        }
    }
}
