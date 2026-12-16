package application;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.control.SelectionMode;

public class TreePreviewPane extends VBox {

    private final TreeView<NodeItem> structureTree;
    private final TreeItem<NodeItem> rootNode;
    private final TreeDragDropHandler dragDropHandler;
    

    public TreePreviewPane() {
        super(8);
        this.setPadding(new Insets(12));
        this.getStyleClass().add("tree-pane");

        Label treeHeader = new Label("Folder & File Preview");
        treeHeader.getStyleClass().add("section-header");


        rootNode = new TreeItem<>(new NodeItem("Root (Target Directory)", true));
        rootNode.setExpanded(true);

        structureTree = new TreeView<>(rootNode);
        structureTree.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        VBox.setVgrow(structureTree, Priority.ALWAYS);

        dragDropHandler = new TreeDragDropHandler(structureTree, rootNode);


        structureTree.setCellFactory(tv -> {
            TreeCell<NodeItem> cell = new TreeCell<>() {
                @Override
                protected void updateItem(NodeItem item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().removeAll("drag-move-target", "drag-file-target");
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        if (item.isFolder()) {
                            setText((item.isExisting() ? "[DIR]     " : "[FOLDER]  ") + item.getName());
                            setTextFill(Color.web(item.isExisting() ? "#94A3B8" : "#FBBF24"));
                            setFont(Font.font("System", FontWeight.BOLD, 13));
                        } else {
                            setText((item.isExisting() ? "[EXISTS]  " : "[FILE]    ") + item.getName());
                            setTextFill(Color.web(item.isExisting() ? "#64748B" : "#7DD3FC"));
                            setFont(Font.font("System", FontWeight.NORMAL, 13));
                        }
                    }
                }
            };

            dragDropHandler.attachToCell(cell);
            return cell;
        });


        dragDropHandler.attachToTree(structureTree);

        this.getChildren().addAll(treeHeader, structureTree);
    }

    public TreeView<NodeItem> getStructureTree() {
        return structureTree;
    }

    public TreeItem<NodeItem> getRootNode() {
        return rootNode;
    }

    public TreeDragDropHandler getDragDropHandler() {
        return dragDropHandler;
    }
}
