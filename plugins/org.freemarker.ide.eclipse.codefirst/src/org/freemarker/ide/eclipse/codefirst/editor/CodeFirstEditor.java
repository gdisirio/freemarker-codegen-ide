package org.freemarker.ide.eclipse.codefirst.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension3;
import org.eclipse.jface.text.IDocumentPartitioner;
import org.eclipse.jface.text.rules.FastPartitioner;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ui.editors.text.TextEditor;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;
import org.freemarker.ide.eclipse.codefirst.outline.CodeFirstOutlinePage;
import org.freemarker.ide.eclipse.codefirst.preferences.ColorManager;

/**
 * Main editor for .ftlc files.
 */
public class CodeFirstEditor extends TextEditor {

    private final ColorManager colorManager;
    private CodeFirstOutlinePage outlinePage;

    public CodeFirstEditor() {
        colorManager = new ColorManager();
        setSourceViewerConfiguration(new CodeFirstConfiguration(colorManager, this));
    }

    @Override
    protected void initializeEditor() {
        super.initializeEditor();
    }

    @Override
    protected void doSetInput(org.eclipse.ui.IEditorInput input) throws org.eclipse.core.runtime.CoreException {
        super.doSetInput(input);
        setupPartitioning();
    }

    private void setupPartitioning() {
        IDocument document = getDocumentProvider().getDocument(getEditorInput());
        if (document instanceof IDocumentExtension3 ext) {
            if (ext.getDocumentPartitioner(CodeFirstPartitionScanner.PARTITIONING) == null) {
                IDocumentPartitioner partitioner = new FastPartitioner(
                    new CodeFirstPartitionScanner(),
                    CodeFirstPartitionScanner.PARTITION_TYPES
                );
                ext.setDocumentPartitioner(CodeFirstPartitionScanner.PARTITIONING, partitioner);
                partitioner.connect(document);
            }
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getAdapter(Class<T> adapter) {
        if (IContentOutlinePage.class.equals(adapter)) {
            if (outlinePage == null) {
                outlinePage = new CodeFirstOutlinePage(this);
            }
            return (T) outlinePage;
        }
        return super.getAdapter(adapter);
    }

    /**
     * Returns the document currently being edited.
     */
    public IDocument getDocument() {
        if (getDocumentProvider() != null && getEditorInput() != null) {
            return getDocumentProvider().getDocument(getEditorInput());
        }
        return null;
    }

    public ISourceViewer getSourceViewerAccess() {
        return getSourceViewer();
    }

    /**
     * Triggers an outline refresh. Safe to call from any thread.
     */
    public void refreshOutline() {
        if (outlinePage != null) {
            org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> outlinePage.refresh());
        }
    }

    @Override
    public void dispose() {
        colorManager.dispose();
        super.dispose();
    }
}
