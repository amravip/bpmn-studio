package com.bpmnstudio.ui.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.contentoutline.ContentOutlinePage;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import com.bpmnstudio.core.model.BpmnDocument;
import com.bpmnstudio.core.xml.BpmnNamespaces;

/**
 * Eclipse Outline view page synced with the active BPMN 2.0 document (FR-01, FR-02).
 */
public final class BpmnOutlinePage extends ContentOutlinePage {

    private BpmnDocument document;
    private final Consumer<String> onSelectElementId;

    public BpmnOutlinePage(BpmnDocument document, Consumer<String> onSelectElementId) {
        this.document = document;
        this.onSelectElementId = onSelectElementId;
    }

    @Override
    public void createControl(Composite parent) {
        super.createControl(parent);
        TreeViewer viewer = getTreeViewer();
        viewer.setContentProvider(new BpmnTreeContentProvider());
        viewer.setLabelProvider(new LabelProvider() {
            @Override
            public String getText(Object element) {
                if (element instanceof Element el) {
                    String local = el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
                    String name = el.getAttribute("name");
                    String id = el.getAttribute("id");
                    if (name != null && !name.isBlank()) {
                        return local + ": " + name + " (" + id + ")";
                    }
                    return id != null && !id.isBlank() ? local + " (" + id + ")" : local;
                }
                return super.getText(element);
            }
        });
        viewer.addSelectionChangedListener(event -> {
            if (event.getSelection() instanceof IStructuredSelection sel
                    && sel.getFirstElement() instanceof Element el) {
                String id = el.getAttribute("id");
                if (id != null && !id.isBlank() && onSelectElementId != null) {
                    onSelectElementId.accept(id);
                }
            }
        });
        refresh(document);
    }

    public void refresh(BpmnDocument updatedDoc) {
        this.document = updatedDoc;
        TreeViewer viewer = getTreeViewer();
        if (viewer != null && !viewer.getControl().isDisposed() && document != null) {
            viewer.setInput(document.getDefinitionsElement());
            viewer.expandToLevel(2);
        }
    }

    private static final class BpmnTreeContentProvider implements ITreeContentProvider {

        @Override
        public Object[] getElements(Object inputElement) {
            return getChildren(inputElement);
        }

        @Override
        public Object[] getChildren(Object parentElement) {
            if (!(parentElement instanceof Element parent)) {
                return new Object[0];
            }
            List<Element> children = new ArrayList<>();
            Node c = parent.getFirstChild();
            while (c != null) {
                if (c instanceof Element el && BpmnNamespaces.BPMN2.equals(el.getNamespaceURI())) {
                    String local = el.getLocalName();
                    if (!"incoming".equals(local) && !"outgoing".equals(local) && !"extensionElements".equals(local)) {
                        children.add(el);
                    }
                }
                c = c.getNextSibling();
            }
            return children.toArray();
        }

        @Override
        public Object getParent(Object element) {
            return element instanceof Element el ? el.getParentNode() : null;
        }

        @Override
        public boolean hasChildren(Object element) {
            return getChildren(element).length > 0;
        }
    }
}
