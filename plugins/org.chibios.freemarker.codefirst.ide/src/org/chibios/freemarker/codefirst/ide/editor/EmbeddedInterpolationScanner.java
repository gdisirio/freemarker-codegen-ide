package org.chibios.freemarker.codefirst.ide.editor;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.rules.IToken;
import org.eclipse.jface.text.rules.ITokenScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.swt.graphics.Color;
import org.chibios.freemarker.codefirst.ide.preferences.ColorManager;

/**
 * Token scanner for partitions that may contain {@code ${...}} interpolations
 * inside them — namely string literals and triple-quoted text blocks. Plain
 * content uses the partition's outer color; embedded interpolations are
 * delegated to {@link CodeFirstTokenScanner} so keywords/operators/built-ins
 * are highlighted normally inside.
 */
public class EmbeddedInterpolationScanner implements ITokenScanner {

    private final IToken outerToken;
    private final CodeFirstTokenScanner innerScanner;

    private IDocument document;
    private int rangeEnd;
    private int offset;
    private int tokenOffset;
    private int tokenLength;

    private boolean inInterpolation;
    private int interpolationEnd;

    public EmbeddedInterpolationScanner(ColorManager colorManager, String outerColorKey) {
        Color color = colorManager.getColor(outerColorKey);
        this.outerToken = new Token(new TextAttribute(color));
        this.innerScanner = new CodeFirstTokenScanner(colorManager, ColorManager.INTERPOLATION);
    }

    @Override
    public void setRange(IDocument document, int offset, int length) {
        this.document = document;
        this.rangeEnd = offset + length;
        this.offset = offset;
        this.inInterpolation = false;
    }

    @Override
    public IToken nextToken() {
        if (inInterpolation) {
            IToken t = innerScanner.nextToken();
            if (t.isEOF()) {
                inInterpolation = false;
                offset = interpolationEnd;
                return nextToken();
            }
            tokenOffset = innerScanner.getTokenOffset();
            tokenLength = innerScanner.getTokenLength();
            return t;
        }

        if (offset >= rangeEnd) {
            return Token.EOF;
        }

        int i = offset;
        while (i < rangeEnd) {
            if (charAt(i) == '$' && i + 1 < rangeEnd && charAt(i + 1) == '{') {
                if (i > offset) {
                    tokenOffset = offset;
                    tokenLength = i - offset;
                    offset = i;
                    return outerToken;
                }
                int end = findInterpolationEnd(i + 2);
                if (end < 0) {
                    tokenOffset = offset;
                    tokenLength = rangeEnd - offset;
                    offset = rangeEnd;
                    return outerToken;
                }
                innerScanner.setRange(document, i, end - i);
                interpolationEnd = end;
                inInterpolation = true;
                return nextToken();
            }
            i++;
        }
        tokenOffset = offset;
        tokenLength = rangeEnd - offset;
        offset = rangeEnd;
        return outerToken;
    }

    /**
     * Finds the offset just past the matching {@code }} for an interpolation
     * that opens at {@code start - 2}. Tracks brace depth and respects nested
     * string literals inside the expression. Returns -1 if unterminated.
     */
    private int findInterpolationEnd(int start) {
        int depth = 1;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < rangeEnd; i++) {
            char c = charAt(i);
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
                    return i + 1;
                }
            }
        }
        return -1;
    }

    private char charAt(int i) {
        try {
            return document.getChar(i);
        } catch (BadLocationException e) {
            return '\0';
        }
    }

    @Override
    public int getTokenOffset() {
        return tokenOffset;
    }

    @Override
    public int getTokenLength() {
        return tokenLength;
    }
}
