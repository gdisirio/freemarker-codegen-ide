package org.chibios.freemarker.codefirst.ide.editor;

import java.io.StringReader;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.reconciler.DirtyRegion;
import org.eclipse.jface.text.reconciler.IReconcilingStrategy;
import org.eclipse.jface.text.reconciler.IReconcilingStrategyExtension;
import org.eclipse.ui.IFileEditorInput;

import freemarker.core.ParseException;
import freemarker.template.Configuration;
import freemarker.template.Template;

/**
 * Reconciling strategy that uses FreeMarker's own parser to validate .ftlc files.
 * Creates Eclipse problem markers for parse errors.
 */
public class CodeFirstReconcilingStrategy implements IReconcilingStrategy, IReconcilingStrategyExtension {

    private static final String MARKER_TYPE = "org.eclipse.core.resources.problemmarker";

    private final CodeFirstEditor editor;
    private IDocument document;

    public CodeFirstReconcilingStrategy(CodeFirstEditor editor) {
        this.editor = editor;
    }

    @Override
    public void setDocument(IDocument document) {
        this.document = document;
    }

    @Override
    public void reconcile(DirtyRegion dirtyRegion, IRegion subRegion) {
        reconcileInternal();
    }

    @Override
    public void reconcile(IRegion partition) {
        reconcileInternal();
    }

    @Override
    public void initialReconcile() {
        reconcileInternal();
    }

    @Override
    public void setProgressMonitor(IProgressMonitor monitor) {
        // not used
    }

    private void reconcileInternal() {
        if (document == null) return;

        IFile file = getFile();
        if (file == null) return;

        try {
            // Clear previous markers
            file.deleteMarkers(MARKER_TYPE, true, IResource.DEPTH_ZERO);

            // Parse with FreeMarker's code-first parser
            String content = document.get();
            Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
            cfg.setCodeFirstMode(true);

            try {
                new Template(file.getName(), new StringReader(content), cfg);
            } catch (ParseException e) {
                // Create error marker
                IMarker marker = file.createMarker(MARKER_TYPE);
                marker.setAttribute(IMarker.MESSAGE, e.getEditorMessage());
                marker.setAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR);
                int line = e.getLineNumber();
                if (line > 0) {
                    marker.setAttribute(IMarker.LINE_NUMBER, line);
                }
                // Set char positions if available for squiggly underlines
                try {
                    if (line > 0 && e.getColumnNumber() > 0) {
                        int offset = document.getLineOffset(line - 1) + e.getColumnNumber() - 1;
                        marker.setAttribute(IMarker.CHAR_START, offset);
                        int endOffset = offset + 1;
                        if (e.getEndLineNumber() > 0 && e.getEndColumnNumber() > 0) {
                            endOffset = document.getLineOffset(e.getEndLineNumber() - 1) + e.getEndColumnNumber();
                        }
                        marker.setAttribute(IMarker.CHAR_END, endOffset);
                    }
                } catch (Exception ignore) {
                    // line/column mapping failed, line number is still set
                }
            }
        } catch (Exception e) {
            // Marker operations can fail if file is out of sync
        }

        editor.refreshOutline();
    }

    private IFile getFile() {
        if (editor.getEditorInput() instanceof IFileEditorInput fei) {
            return fei.getFile();
        }
        return null;
    }
}
