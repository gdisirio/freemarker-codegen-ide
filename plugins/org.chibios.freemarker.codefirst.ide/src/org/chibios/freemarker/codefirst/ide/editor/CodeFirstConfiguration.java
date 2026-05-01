package org.chibios.freemarker.codefirst.ide.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.presentation.IPresentationReconciler;
import org.eclipse.jface.text.presentation.PresentationReconciler;
import org.eclipse.jface.text.reconciler.IReconciler;
import org.eclipse.jface.text.reconciler.MonoReconciler;
import org.eclipse.jface.text.rules.DefaultDamagerRepairer;
import org.eclipse.jface.text.rules.RuleBasedScanner;
import org.eclipse.jface.text.rules.Token;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.SourceViewerConfiguration;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.chibios.freemarker.codefirst.ide.preferences.ColorManager;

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

        // String literals — interpolation-aware so "hello ${name}" highlights inside.
        DefaultDamagerRepairer stringDr = new DefaultDamagerRepairer(
            new EmbeddedInterpolationScanner(colorManager, ColorManager.STRING));
        reconciler.setDamager(stringDr, CodeFirstPartitionScanner.STRING_LITERAL);
        reconciler.setRepairer(stringDr, CodeFirstPartitionScanner.STRING_LITERAL);

        // Text blocks — same treatment as strings for embedded interpolations.
        DefaultDamagerRepairer textBlockDr = new DefaultDamagerRepairer(
            new EmbeddedInterpolationScanner(colorManager, ColorManager.TEXT_BLOCK));
        reconciler.setDamager(textBlockDr, CodeFirstPartitionScanner.TEXT_BLOCK);
        reconciler.setRepairer(textBlockDr, CodeFirstPartitionScanner.TEXT_BLOCK);

        // Interpolations: same code rules as the default partition, but with
        // the interpolation color used for unrecognised text — so the ${ } delimiters
        // and plain identifiers stand out in orange while keywords/builtins/operators
        // still highlight normally inside the expression.
        DefaultDamagerRepairer interpolationDr = new DefaultDamagerRepairer(
            new CodeFirstTokenScanner(colorManager, ColorManager.INTERPOLATION));
        reconciler.setDamager(interpolationDr, CodeFirstPartitionScanner.INTERPOLATION);
        reconciler.setRepairer(interpolationDr, CodeFirstPartitionScanner.INTERPOLATION);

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
