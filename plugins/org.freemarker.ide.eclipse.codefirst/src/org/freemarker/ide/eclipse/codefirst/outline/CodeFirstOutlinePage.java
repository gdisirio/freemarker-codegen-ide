package org.freemarker.ide.eclipse.codefirst.outline;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.contentoutline.ContentOutlinePage;
import org.freemarker.ide.eclipse.codefirst.editor.CodeFirstEditor;

import freemarker.core.ParseException;
import freemarker.core.TemplateElement;
import freemarker.template.Configuration;
import freemarker.template.Template;

/**
 * Outline page showing the structure of a .ftlc file.
 * Displays macros, functions, and major block directives from the AST.
 */
public class CodeFirstOutlinePage extends ContentOutlinePage {

    private final CodeFirstEditor editor;

    public CodeFirstOutlinePage(CodeFirstEditor editor) {
        this.editor = editor;
    }

    @Override
    public void createControl(Composite parent) {
        super.createControl(parent);
        TreeViewer viewer = getTreeViewer();
        viewer.setContentProvider(new OutlineContentProvider());
        viewer.setLabelProvider(new OutlineLabelProvider());
        viewer.addSelectionChangedListener(new ISelectionChangedListener() {
            @Override
            public void selectionChanged(SelectionChangedEvent event) {
                handleSelectionChanged(event);
            }
        });
        refresh();
    }

    /**
     * Refreshes the outline by re-parsing the document.
     */
    public void refresh() {
        TreeViewer viewer = getTreeViewer();
        if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed()) {
            return;
        }
        OutlineNode[] nodes = buildOutline();
        viewer.setInput(nodes);
        viewer.expandAll();
    }

    private OutlineNode[] buildOutline() {
        IDocument document = editor.getDocument();
        if (document == null) return new OutlineNode[0];

        try {
            Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
            cfg.setCodeFirstMode(true);
            Template template = new Template("outline", new StringReader(document.get()), cfg);

            @SuppressWarnings("deprecation")
            TemplateElement root = template.getRootTreeNode();
            List<OutlineNode> nodes = new ArrayList<>();
            collectNodes(root, nodes);
            return nodes.toArray(new OutlineNode[0]);
        } catch (ParseException e) {
            // Parse error — show error node in outline
            return new OutlineNode[] {
                new OutlineNode("Parse error: " + e.getEditorMessage(), "error",
                    e.getLineNumber(), new OutlineNode[0])
            };
        } catch (Exception e) {
            return new OutlineNode[0];
        }
    }

    @SuppressWarnings("deprecation")
    private void collectNodes(TemplateElement element, List<OutlineNode> nodes) {
        if (element == null) return;

        int count = element.getChildCount();
        for (int i = 0; i < count; i++) {
            TemplateElement child = element.getChildAt(i);
            OutlineNode node = toOutlineNode(child);
            if (node != null) {
                nodes.add(node);
            } else {
                // Not a top-level interesting node; recurse into children
                collectNodes(child, nodes);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private OutlineNode toOutlineNode(TemplateElement element) {
        String className = element.getClass().getSimpleName();
        String description = element.getDescription();

        // Filter to structurally interesting nodes
        switch (className) {
            case "Macro": {
                List<OutlineNode> children = new ArrayList<>();
                collectNodes(element, children);
                boolean isFunction = description != null && description.contains("function");
                String type = isFunction ? "function" : "macro";
                String label = extractName(description, type);
                return new OutlineNode(label, type,
                    element.getBeginLine(), children.toArray(new OutlineNode[0]));
            }
            case "IfBlock": {
                List<OutlineNode> children = new ArrayList<>();
                collectNodes(element, children);
                return new OutlineNode(truncate(description), "if",
                    element.getBeginLine(), children.toArray(new OutlineNode[0]));
            }
            case "IteratorBlock":
            case "Loop": {
                List<OutlineNode> children = new ArrayList<>();
                collectNodes(element, children);
                return new OutlineNode(truncate(description), "list",
                    element.getBeginLine(), children.toArray(new OutlineNode[0]));
            }
            case "SwitchBlock": {
                List<OutlineNode> children = new ArrayList<>();
                collectNodes(element, children);
                return new OutlineNode(truncate(description), "switch",
                    element.getBeginLine(), children.toArray(new OutlineNode[0]));
            }
            case "LibraryLoad": {
                return new OutlineNode(truncate(description), "import",
                    element.getBeginLine(), new OutlineNode[0]);
            }
            case "Include": {
                return new OutlineNode(truncate(description), "include",
                    element.getBeginLine(), new OutlineNode[0]);
            }
            default:
                return null;
        }
    }

    private String extractName(String description, String type) {
        // Description is like "macro myMacro(a, b)" or "function myFunc(x)"
        if (description == null) return type;
        return description;
    }

    private String truncate(String s) {
        if (s == null) return "?";
        return s.length() > 60 ? s.substring(0, 57) + "..." : s;
    }

    private void handleSelectionChanged(SelectionChangedEvent event) {
        if (event.getSelection() instanceof IStructuredSelection sel) {
            Object element = sel.getFirstElement();
            if (element instanceof OutlineNode node && node.line > 0) {
                try {
                    IDocument doc = editor.getDocument();
                    if (doc != null) {
                        int offset = doc.getLineOffset(node.line - 1);
                        editor.selectAndReveal(offset, 0);
                    }
                } catch (Exception ignore) {
                }
            }
        }
    }

    /**
     * Simple tree node for the outline.
     */
    public static class OutlineNode {
        public final String label;
        public final String type;
        public final int line;
        public final OutlineNode[] children;

        public OutlineNode(String label, String type, int line, OutlineNode[] children) {
            this.label = label;
            this.type = type;
            this.line = line;
            this.children = children;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static class OutlineContentProvider implements ITreeContentProvider {
        @Override
        public Object[] getElements(Object inputElement) {
            if (inputElement instanceof OutlineNode[]) {
                return (OutlineNode[]) inputElement;
            }
            return new Object[0];
        }

        @Override
        public Object[] getChildren(Object parentElement) {
            if (parentElement instanceof OutlineNode node) {
                return node.children;
            }
            return new Object[0];
        }

        @Override
        public Object getParent(Object element) {
            return null;
        }

        @Override
        public boolean hasChildren(Object element) {
            if (element instanceof OutlineNode node) {
                return node.children.length > 0;
            }
            return false;
        }
    }

    private static class OutlineLabelProvider extends LabelProvider {
        @Override
        public String getText(Object element) {
            if (element instanceof OutlineNode node) {
                return node.label;
            }
            return super.getText(element);
        }
    }
}
