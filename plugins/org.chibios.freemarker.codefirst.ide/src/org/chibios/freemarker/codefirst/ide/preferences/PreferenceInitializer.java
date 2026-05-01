package org.chibios.freemarker.codefirst.ide.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceConverter;
import org.eclipse.swt.graphics.RGB;
import org.chibios.freemarker.codefirst.ide.Plugin;

/**
 * Initializes default color preferences.
 */
public class PreferenceInitializer extends AbstractPreferenceInitializer {

    @Override
    public void initializeDefaultPreferences() {
        IPreferenceStore store = Plugin.getDefault().getPreferenceStore();
        PreferenceConverter.setDefault(store, "color.keyword",       new RGB(127, 0, 85));
        PreferenceConverter.setDefault(store, "color.comment",       new RGB(63, 127, 95));
        PreferenceConverter.setDefault(store, "color.string",        new RGB(42, 0, 255));
        PreferenceConverter.setDefault(store, "color.textBlock",     new RGB(42, 0, 255));
        PreferenceConverter.setDefault(store, "color.interpolation", new RGB(200, 100, 0));
        PreferenceConverter.setDefault(store, "color.number",        new RGB(125, 125, 0));
        PreferenceConverter.setDefault(store, "color.operator",      new RGB(100, 100, 100));
        PreferenceConverter.setDefault(store, "color.builtin",       new RGB(0, 130, 130));
        PreferenceConverter.setDefault(store, "color.default",       new RGB(0, 0, 0));
    }
}
