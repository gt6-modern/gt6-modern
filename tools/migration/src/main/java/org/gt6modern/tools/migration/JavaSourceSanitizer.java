// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.tools.migration;

/** Small Java lexer utility that removes comments without changing source offsets. */
final class JavaSourceSanitizer {
    private JavaSourceSanitizer() {
    }

    static String stripComments(String source) {
        StringBuilder result = new StringBuilder(source.length());
        State state = State.CODE;
        boolean escaped = false;
        for (int index = 0; index < source.length(); index++) {
            char current = source.charAt(index);
            char next = index + 1 < source.length() ? source.charAt(index + 1) : '\0';
            switch (state) {
                case CODE -> {
                    if (current == '/' && next == '/') {
                        result.append("  ");
                        index++;
                        state = State.LINE_COMMENT;
                    } else if (current == '/' && next == '*') {
                        result.append("  ");
                        index++;
                        state = State.BLOCK_COMMENT;
                    } else {
                        result.append(current);
                        if (current == '"') {
                            state = State.STRING;
                            escaped = false;
                        } else if (current == '\'') {
                            state = State.CHARACTER;
                            escaped = false;
                        }
                    }
                }
                case LINE_COMMENT -> {
                    if (current == '\n' || current == '\r') {
                        result.append(current);
                        state = State.CODE;
                    } else {
                        result.append(' ');
                    }
                }
                case BLOCK_COMMENT -> {
                    if (current == '*' && next == '/') {
                        result.append("  ");
                        index++;
                        state = State.CODE;
                    } else if (current == '\n' || current == '\r') {
                        result.append(current);
                    } else {
                        result.append(' ');
                    }
                }
                case STRING -> {
                    result.append(current);
                    if (escaped) {
                        escaped = false;
                    } else if (current == '\\') {
                        escaped = true;
                    } else if (current == '"') {
                        state = State.CODE;
                    }
                }
                case CHARACTER -> {
                    result.append(current);
                    if (escaped) {
                        escaped = false;
                    } else if (current == '\\') {
                        escaped = true;
                    } else if (current == '\'') {
                        state = State.CODE;
                    }
                }
            }
        }
        return result.toString();
    }

    private enum State {
        CODE,
        LINE_COMMENT,
        BLOCK_COMMENT,
        STRING,
        CHARACTER
    }
}
