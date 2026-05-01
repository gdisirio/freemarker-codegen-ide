package org.chibios.freemarker.codefirst.ide.editor;

import java.util.HashSet;
import java.util.Set;

import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.rules.ICharacterScanner;
import org.eclipse.jface.text.rules.IRule;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.IWordDetector;
import org.eclipse.jface.text.rules.NumberRule;
import org.eclipse.jface.text.rules.RuleBasedScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.jface.text.rules.WordRule;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.chibios.freemarker.codefirst.ide.preferences.ColorManager;

/**
 * Token scanner for the default (code) partition of .ftlc files.
 * Highlights keywords, built-in operators, numbers, and identifiers.
 */
public class CodeFirstTokenScanner extends RuleBasedScanner {

    private static final Set<String> KEYWORDS = new HashSet<>();
    static {
        // Block directives
        KEYWORDS.add("if");
        KEYWORDS.add("elseif");
        KEYWORDS.add("else");
        KEYWORDS.add("endif");
        KEYWORDS.add("list");
        KEYWORDS.add("endlist");
        KEYWORDS.add("items");
        KEYWORDS.add("enditems");
        KEYWORDS.add("sep");
        KEYWORDS.add("endsep");
        KEYWORDS.add("macro");
        KEYWORDS.add("endmacro");
        KEYWORDS.add("function");
        KEYWORDS.add("endfunction");
        KEYWORDS.add("switch");
        KEYWORDS.add("endswitch");
        KEYWORDS.add("case");
        KEYWORDS.add("default");
        KEYWORDS.add("attempt");
        KEYWORDS.add("recover");
        KEYWORDS.add("endattempt");
        KEYWORDS.add("autoesc");
        KEYWORDS.add("endautoesc");
        KEYWORDS.add("noautoesc");
        KEYWORDS.add("endnoautoesc");

        // Simple directives
        KEYWORDS.add("emit");
        KEYWORDS.add("import");
        KEYWORDS.add("include");
        KEYWORDS.add("assign");
        KEYWORDS.add("local");
        KEYWORDS.add("global");
        KEYWORDS.add("return");
        KEYWORDS.add("break");
        KEYWORDS.add("continue");
        KEYWORDS.add("stop");
        KEYWORDS.add("flush");
        KEYWORDS.add("setting");
        KEYWORDS.add("nested");
        KEYWORDS.add("visit");
        KEYWORDS.add("recurse");
        KEYWORDS.add("fallback");
        KEYWORDS.add("read");
        KEYWORDS.add("readln");
        KEYWORDS.add("as");
        KEYWORDS.add("using");
        KEYWORDS.add("to");
        KEYWORDS.add("from");
        KEYWORDS.add("all");

        // Predefined stream targets
        KEYWORDS.add("stdin");
        KEYWORDS.add("stdout");
        KEYWORDS.add("stderr");

        // Boolean literals
        KEYWORDS.add("true");
        KEYWORDS.add("false");
    }

    public CodeFirstTokenScanner(ColorManager colorManager) {
        this(colorManager, ColorManager.DEFAULT);
    }

    /**
     * @param defaultColorKey color key used for unrecognised text (identifiers,
     *                        whitespace, punctuation). Use {@link ColorManager#INTERPOLATION}
     *                        when scanning inside {@code ${...}} so plain identifiers and
     *                        the {@code ${}} delimiters take on the interpolation color.
     */
    public CodeFirstTokenScanner(ColorManager colorManager, String defaultColorKey) {
        Color keywordColor = colorManager.getColor(ColorManager.KEYWORD);
        Color defaultColor = colorManager.getColor(defaultColorKey);
        Color numberColor = colorManager.getColor(ColorManager.NUMBER);
        Color operatorColor = colorManager.getColor(ColorManager.OPERATOR);
        Color builtinColor = colorManager.getColor(ColorManager.BUILTIN);

        IToken keywordToken = new Token(new TextAttribute(keywordColor, null, SWT.BOLD));
        IToken defaultToken = new Token(new TextAttribute(defaultColor));
        IToken numberToken = new Token(new TextAttribute(numberColor));
        IToken operatorToken = new Token(new TextAttribute(operatorColor));
        IToken builtinToken = new Token(new TextAttribute(builtinColor));

        setDefaultReturnToken(defaultToken);

        WordRule wordRule = new WordRule(new CodeFirstWordDetector(), defaultToken);
        for (String keyword : KEYWORDS) {
            wordRule.addWord(keyword, keywordToken);
        }

        // Slash-style closing tags: /if, /list, /macro, etc.
        WordRule slashEndRule = new WordRule(new SlashEndWordDetector(), defaultToken);
        slashEndRule.addWord("/if", keywordToken);
        slashEndRule.addWord("/list", keywordToken);
        slashEndRule.addWord("/items", keywordToken);
        slashEndRule.addWord("/sep", keywordToken);
        slashEndRule.addWord("/macro", keywordToken);
        slashEndRule.addWord("/function", keywordToken);
        slashEndRule.addWord("/switch", keywordToken);
        slashEndRule.addWord("/attempt", keywordToken);
        slashEndRule.addWord("/autoesc", keywordToken);
        slashEndRule.addWord("/noautoesc", keywordToken);

        NumberRule numberRule = new NumberRule(numberToken);

        setRules(new IRule[] {
            new BuiltinRule(builtinToken),
            wordRule,
            slashEndRule,
            numberRule,
            new OperatorRule(operatorToken),
        });
    }

    private static class CodeFirstWordDetector implements IWordDetector {
        @Override
        public boolean isWordStart(char c) {
            return Character.isLetter(c) || c == '_';
        }

        @Override
        public boolean isWordPart(char c) {
            return Character.isLetterOrDigit(c) || c == '_';
        }
    }

    private static class SlashEndWordDetector implements IWordDetector {
        @Override
        public boolean isWordStart(char c) {
            return c == '/';
        }

        @Override
        public boolean isWordPart(char c) {
            return Character.isLetter(c);
        }
    }

    /**
     * Matches FreeMarker built-in access: {@code ?name} where name is one or more
     * identifier characters. Plain {@code ?} or {@code ??} fall through to the
     * operator rule.
     */
    private static class BuiltinRule implements IRule {
        private final IToken token;

        BuiltinRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            int c = scanner.read();
            if (c != '?') {
                scanner.unread();
                return Token.UNDEFINED;
            }
            int next = scanner.read();
            if (next == ICharacterScanner.EOF || !isIdentifierPart((char) next)) {
                if (next != ICharacterScanner.EOF) {
                    scanner.unread();
                }
                scanner.unread();
                return Token.UNDEFINED;
            }
            while (true) {
                int c2 = scanner.read();
                if (c2 == ICharacterScanner.EOF || !isIdentifierPart((char) c2)) {
                    if (c2 != ICharacterScanner.EOF) {
                        scanner.unread();
                    }
                    return token;
                }
            }
        }

        private static boolean isIdentifierPart(char c) {
            return Character.isLetterOrDigit(c) || c == '_';
        }
    }

    /**
     * Matches one or more operator characters as a single token.
     * Covers arithmetic, comparison, logical, bitwise, and the ?/: operators.
     */
    private static class OperatorRule implements IRule {
        private static final String OP_CHARS = "+-*/%=<>!&|^~?:";

        private final IToken token;

        OperatorRule(IToken token) {
            this.token = token;
        }

        @Override
        public IToken evaluate(ICharacterScanner scanner) {
            int c = scanner.read();
            if (c == ICharacterScanner.EOF || OP_CHARS.indexOf((char) c) == -1) {
                scanner.unread();
                return Token.UNDEFINED;
            }
            while (true) {
                int next = scanner.read();
                if (next == ICharacterScanner.EOF || OP_CHARS.indexOf((char) next) == -1) {
                    if (next != ICharacterScanner.EOF) {
                        scanner.unread();
                    }
                    return token;
                }
            }
        }
    }
}
