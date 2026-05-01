package org.chibios.freemarker.codefirst.ide.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.rules.ICharacterScanner;
import org.eclipse.jface.text.rules.IPredicateRule;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.RuleBasedPartitionScanner;
import org.eclipse.jface.text.rules.Token;

/**
 * Partition scanner for FreeMarker code-first (.ftlc) files.
 * Splits the document into partition types: comments, strings, text blocks,
 * interpolations, and default (code).
 */
public class CodeFirstPartitionScanner extends RuleBasedPartitionScanner {

    public static final String PARTITIONING = "org.chibios.freemarker.codefirst.ide.partitioning";

    public static final String SINGLE_LINE_COMMENT = "__cf_single_line_comment";
    public static final String MULTI_LINE_COMMENT = "__cf_multi_line_comment";
    public static final String STRING_LITERAL = "__cf_string_literal";
    public static final String TEXT_BLOCK = "__cf_text_block";
    public static final String INTERPOLATION = "__cf_interpolation";

    public static final String[] PARTITION_TYPES = {
        SINGLE_LINE_COMMENT,
        MULTI_LINE_COMMENT,
        STRING_LITERAL,
        TEXT_BLOCK,
        INTERPOLATION
    };

    public static final String[] ALL_PARTITION_TYPES = {
        IDocument.DEFAULT_CONTENT_TYPE,
        SINGLE_LINE_COMMENT,
        MULTI_LINE_COMMENT,
        STRING_LITERAL,
        TEXT_BLOCK,
        INTERPOLATION
    };

    public CodeFirstPartitionScanner() {
        IToken singleLineComment = new Token(SINGLE_LINE_COMMENT);
        IToken multiLineComment = new Token(MULTI_LINE_COMMENT);
        IToken stringLiteral = new Token(STRING_LITERAL);
        IToken textBlock = new Token(TEXT_BLOCK);
        IToken interpolation = new Token(INTERPOLATION);

        setPredicateRules(new IPredicateRule[] {
            new SingleLineCommentRule(singleLineComment),
            new MultiLineCommentRule(multiLineComment),
            new TextBlockRule(textBlock),
            new StringLiteralRule(stringLiteral),
            new InterpolationRule(interpolation),
        });
    }

    /**
     * Matches // to end of line.
     */
    private static class SingleLineCommentRule implements IPredicateRule {
        private final IToken token;

        SingleLineCommentRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner, boolean resume) {
            if (resume) {
                return consumeToEOL(scanner);
            }
            int c = scanner.read();
            if (c == '/') {
                int c2 = scanner.read();
                if (c2 == '/') {
                    return consumeToEOL(scanner);
                }
                scanner.unread();
            }
            scanner.unread();
            return Token.UNDEFINED;
        }

        private IToken consumeToEOL(ICharacterScanner scanner) {
            while (true) {
                int c = scanner.read();
                if (c == ICharacterScanner.EOF || c == '\n') {
                    return token;
                }
                if (c == '\r') {
                    int next = scanner.read();
                    if (next != '\n' && next != ICharacterScanner.EOF) {
                        scanner.unread();
                    }
                    return token;
                }
            }
        }

        @Override
        public IToken getSuccessToken() { return token; }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            return evaluate(scanner, false);
        }
    }

    /**
     * Matches /* ... * / (block comments, not nestable).
     */
    private static class MultiLineCommentRule implements IPredicateRule {
        private final IToken token;

        MultiLineCommentRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner, boolean resume) {
            if (resume) {
                return consumeToEnd(scanner);
            }
            int c = scanner.read();
            if (c == '/') {
                int c2 = scanner.read();
                if (c2 == '*') {
                    return consumeToEnd(scanner);
                }
                scanner.unread();
            }
            scanner.unread();
            return Token.UNDEFINED;
        }

        private IToken consumeToEnd(ICharacterScanner scanner) {
            int prev = 0;
            while (true) {
                int c = scanner.read();
                if (c == ICharacterScanner.EOF) {
                    return token;
                }
                if (c == '/' && prev == '*') {
                    return token;
                }
                prev = c;
            }
        }

        @Override
        public IToken getSuccessToken() { return token; }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            return evaluate(scanner, false);
        }
    }

    /**
     * Matches triple-quoted text blocks: emit """..."""
     * We detect the """ sequence. The 'emit' keyword is handled by the code partition.
     */
    private static class TextBlockRule implements IPredicateRule {
        private final IToken token;

        TextBlockRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner, boolean resume) {
            if (resume) {
                return consumeToEnd(scanner);
            }
            int c1 = scanner.read();
            if (c1 == '"') {
                int c2 = scanner.read();
                if (c2 == '"') {
                    int c3 = scanner.read();
                    if (c3 == '"') {
                        return consumeToEnd(scanner);
                    }
                    scanner.unread();
                }
                scanner.unread();
            }
            scanner.unread();
            return Token.UNDEFINED;
        }

        private IToken consumeToEnd(ICharacterScanner scanner) {
            int quoteCount = 0;
            while (true) {
                int c = scanner.read();
                if (c == ICharacterScanner.EOF) {
                    return token;
                }
                if (c == '"') {
                    quoteCount++;
                    if (quoteCount == 3) {
                        return token;
                    }
                } else {
                    quoteCount = 0;
                }
            }
        }

        @Override
        public IToken getSuccessToken() { return token; }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            return evaluate(scanner, false);
        }
    }

    /**
     * Matches double-quoted string literals "...", handling escape sequences.
     */
    private static class StringLiteralRule implements IPredicateRule {
        private final IToken token;

        StringLiteralRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner, boolean resume) {
            if (resume) {
                return consumeToEnd(scanner);
            }
            int c = scanner.read();
            if (c == '"') {
                return consumeToEnd(scanner);
            }
            scanner.unread();
            return Token.UNDEFINED;
        }

        private IToken consumeToEnd(ICharacterScanner scanner) {
            boolean escaped = false;
            while (true) {
                int c = scanner.read();
                if (c == ICharacterScanner.EOF || c == '\n' || c == '\r') {
                    return token;
                }
                if (escaped) {
                    escaped = false;
                    continue;
                }
                if (c == '\\') {
                    escaped = true;
                    continue;
                }
                if (c == '"') {
                    return token;
                }
            }
        }

        @Override
        public IToken getSuccessToken() { return token; }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            return evaluate(scanner, false);
        }
    }

    /**
     * Matches ${...} interpolation expressions, handling nested braces.
     */
    private static class InterpolationRule implements IPredicateRule {
        private final IToken token;

        InterpolationRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner, boolean resume) {
            if (resume) {
                return consumeToEnd(scanner);
            }
            int c = scanner.read();
            if (c == '$') {
                int c2 = scanner.read();
                if (c2 == '{') {
                    return consumeToEnd(scanner);
                }
                scanner.unread();
            }
            scanner.unread();
            return Token.UNDEFINED;
        }

        private IToken consumeToEnd(ICharacterScanner scanner) {
            int depth = 1;
            boolean inString = false;
            boolean escaped = false;
            while (true) {
                int c = scanner.read();
                if (c == ICharacterScanner.EOF) {
                    return token;
                }
                if (inString) {
                    if (escaped) {
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == '"') {
                        inString = false;
                    }
                    continue;
                }
                if (c == '"') {
                    inString = true;
                } else if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        return token;
                    }
                }
            }
        }

        @Override
        public IToken getSuccessToken() { return token; }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            return evaluate(scanner, false);
        }
    }
}
