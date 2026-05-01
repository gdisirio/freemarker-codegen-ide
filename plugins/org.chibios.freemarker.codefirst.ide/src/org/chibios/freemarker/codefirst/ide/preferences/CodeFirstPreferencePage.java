package org.chibios.freemarker.codefirst.ide.preferences;

import org.eclipse.jface.preference.ColorFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.chibios.freemarker.codefirst.ide.Plugin;

/**
 * Preference page for syntax coloring settings.
 */
public class CodeFirstPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

    public CodeFirstPreferencePage() {
        super(GRID);
        setPreferenceStore(Plugin.getDefault().getPreferenceStore());
        setDescription("FreeMarker Code-First syntax coloring preferences.");
    }

    @Override
    public void init(IWorkbench workbench) {
    }

    @Override
    protected void createFieldEditors() {
        addField(new ColorFieldEditor("color.keyword", "Keywords:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.comment", "Comments:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.string", "Strings:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.textBlock", "Text blocks:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.interpolation", "Interpolations:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.number", "Numbers:", getFieldEditorParent()));
        addField(new ColorFieldEditor("color.default", "Default text:", getFieldEditorParent()));
    }
}
