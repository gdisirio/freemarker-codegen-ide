package org.chibios.freemarker.codefirst.ide.preferences;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;

/**
 * Manages colors for syntax highlighting. Disposes colors on shutdown.
 */
public class ColorManager {

    // Color keys
    public static final String KEYWORD = "keyword";
    public static final String COMMENT = "comment";
    public static final String STRING = "string";
    public static final String TEXT_BLOCK = "textBlock";
    public static final String INTERPOLATION = "interpolation";
    public static final String DEFAULT = "default";
    public static final String NUMBER = "number";
    public static final String OPERATOR = "operator";
    public static final String BUILTIN = "builtin";

    private static final Map<String, RGB> DEFAULT_COLORS = new HashMap<>();
    static {
        DEFAULT_COLORS.put(KEYWORD,       new RGB(127, 0, 85));     // dark magenta
        DEFAULT_COLORS.put(COMMENT,       new RGB(63, 127, 95));    // green
        DEFAULT_COLORS.put(STRING,        new RGB(42, 0, 255));     // blue
        DEFAULT_COLORS.put(TEXT_BLOCK,    new RGB(42, 0, 255));     // blue
        DEFAULT_COLORS.put(INTERPOLATION, new RGB(200, 100, 0));    // orange
        DEFAULT_COLORS.put(DEFAULT,       new RGB(0, 0, 0));        // black
        DEFAULT_COLORS.put(NUMBER,        new RGB(125, 125, 0));    // olive
        DEFAULT_COLORS.put(OPERATOR,      new RGB(100, 100, 100));  // grey
        DEFAULT_COLORS.put(BUILTIN,       new RGB(0, 130, 130));    // teal
    }

    private final Map<RGB, Color> colorTable = new HashMap<>();

    public Color getColor(String key) {
        RGB rgb = DEFAULT_COLORS.get(key);
        if (rgb == null) {
            rgb = new RGB(0, 0, 0);
        }
        return getColor(rgb);
    }

    public Color getColor(RGB rgb) {
        Color color = colorTable.get(rgb);
        if (color == null) {
            color = new Color(Display.getCurrent(), rgb);
            colorTable.put(rgb, color);
        }
        return color;
    }

    public void dispose() {
        for (Color c : colorTable.values()) {
            c.dispose();
        }
        colorTable.clear();
    }
}
