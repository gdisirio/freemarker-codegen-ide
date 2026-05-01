package org.chibios.freemarker.codefirst.ide.editor;

import org.eclipse.core.filebuffers.IDocumentSetupParticipant;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension3;
import org.eclipse.jface.text.IDocumentPartitioner;
import org.eclipse.jface.text.rules.FastPartitioner;

/**
 * Sets up document partitioning for .ftlc files.
 */
public class CodeFirstDocumentSetup implements IDocumentSetupParticipant {

    @Override
    public void setup(IDocument document) {
        if (document instanceof IDocumentExtension3 ext) {
            IDocumentPartitioner partitioner = new FastPartitioner(
                new CodeFirstPartitionScanner(),
                CodeFirstPartitionScanner.PARTITION_TYPES
            );
            ext.setDocumentPartitioner(CodeFirstPartitionScanner.PARTITIONING, partitioner);
            partitioner.connect(document);
        }
    }
}
