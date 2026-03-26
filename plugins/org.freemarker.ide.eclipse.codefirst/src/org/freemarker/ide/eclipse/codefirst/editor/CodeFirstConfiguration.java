package org.freemarker.ide.eclipse.codefirst.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.presentation.IPresentationReconciler;
import org.eclipse.jface.text.presentation.PresentationReconciler;
import org.eclipse.jface.text.reconciler.IReconciler;
import org.eclipse.jface.text.reconciler.MonoReconciler;
import org.eclipse.jface.text.rules.DefaultDamagerRepairer;
import org.eclipse.jface.text.rules.ITokenScanner;
import org.eclipse.jface.text.rules.RuleBasedScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.SourceViewerConfiguration;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.freemarker.ide.eclipse.codefirst.preferences.ColorManager;

/**
 * Source viewer configuration for the code-first editor.
 * Wires up partition-specific scanners and the reconciler.
 */
public class CodeFirstConfiguration extends SourceViewerConfiguration {

    private final ColorManager colorManager;
    private final CodeFirstEditor editor;

    public CodeFirstConfiguration(ColorManager colorManager, CodeFirstEditor editor) {
        this.colorManager = colorManager;
        this.editor = editor;
    }

    @Override
    public String getConfiguredDocumentPartitioning(ISourceViewer sourceViewer) {
        return CodeFirstPartitionScanner.PARTITIONING;
    }

    @Override
    public String[] getConfiguredContentTypes(ISourceViewer sourceViewer) {
        return CodeFirstPartitionScanner.ALL_PARTITION_TYPES;
    }

    @Override
    public IPresentationReconciler getPresentationReconciler(ISourceViewer sourceViewer) {
        PresentationReconciler reconciler = new PresentationReconciler();
        reconciler.setDocumentPartitioning(getConfiguredDocumentPartitioning(sourceViewer));

        // Default partition — code with keyword highlighting
        DefaultDamagerRepairer dr = new DefaultDamagerRepairer(new CodeFirstTokenScanner(colorManager));
        reconciler.setDamager(dr, IDocument.DEFAULT_CONTENT_TYPE);
        reconciler.setRepairer(dr, IDocument.DEFAULT_CONTENT_TYPE);

        // Single-line comments
        addSingleTokenPartition(reconciler, CodeFirstPartitionScanner.SINGLE_LINE_COMMENT,
            colorManager.getColor(ColorManager.COMMENT), SWT.ITALIC);

        // Multi-line comments
        addSingleTokenPartition(reconciler, CodeFirstPartitionScanner.MULTI_LINE_COMMENT,
            colorManager.getColor(ColorManager.COMMENT), SWT.ITALIC);

        // String literals
        addSingleTokenPartition(reconciler, CodeFirstPartitionScanner.STRING_LITERAL,
            colorManager.getColor(ColorManager.STRING), SWT.NONE);

        // Text blocks
        addSingleTokenPartition(reconciler, CodeFirstPartitionScanner.TEXT_BLOCK,
            colorManager.getColor(ColorManager.TEXT_BLOCK), SWT.NONE);

        // Interpolations
        addSingleTokenPartition(reconciler, CodeFirstPartitionScanner.INTERPOLATION,
            colorManager.getColor(ColorManager.INTERPOLATION), SWT.NONE);

        return reconciler;
    }

    private void addSingleTokenPartition(PresentationReconciler reconciler, String partitionType,
                                          Color color, int style) {
        RuleBasedScanner scanner = new RuleBasedScanner();
        scanner.setDefaultReturnToken(new Token(new TextAttribute(color, null, style)));
        DefaultDamagerRepairer dr = new DefaultDamagerRepairer(scanner);
        reconciler.setDamager(dr, partitionType);
        reconciler.setRepairer(dr, partitionType);
    }

    @Override
    public IReconciler getReconciler(ISourceViewer sourceViewer) {
        CodeFirstReconcilingStrategy strategy = new CodeFirstReconcilingStrategy(editor);
        MonoReconciler reconciler = new MonoReconciler(strategy, false);
        reconciler.setDelay(500);
        return reconciler;
    }
}
