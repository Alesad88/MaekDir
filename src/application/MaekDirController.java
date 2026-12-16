package application;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TreeItem;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

public class MaekDirController {

	private static final String WINDOWS_RESERVED_REGEX = "(?i)^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?$";

	private final AppMenuBar menuBar;
	private final TopToolbar toolbar;
	private final TreePreviewPane treePane;
	private final ItemEditorPane editorPane;
	private final StatusBar statusBar;
	private final TemplateFileActionService fileActions = new TemplateFileActionService();

	private Path targetDir;

	public MaekDirController(AppMenuBar menuBar, TopToolbar toolbar, TreePreviewPane treePane,
			ItemEditorPane editorPane, StatusBar statusBar) {
		this.menuBar = menuBar;
		this.toolbar = toolbar;
		this.treePane = treePane;
		this.editorPane = editorPane;
		this.statusBar = statusBar;
		wireEvents();
		attachTreeContextMenu();
		attachTreeCountListener();
	}

	private void wireEvents() {
		toolbar.getBrowseButton().setOnAction(e -> selectDirectory());
		menuBar.getSelectDirItem().setOnAction(e -> selectDirectory());

		toolbar.getGenerateButton().setOnAction(e -> triggerGenerate());
		menuBar.getGenerateItem().setOnAction(e -> triggerGenerate());

		menuBar.getOpenExplorerItem().setOnAction(e -> fileActions.openInExplorer(getWindow(), targetDir));
		menuBar.getExitItem().setOnAction(e -> Platform.exit());

		editorPane.getAddToSelectedButton().setOnAction(e -> addToSelected());
		editorPane.getAddToRootButton().setOnAction(e -> addItem(treePane.getRootNode()));
		editorPane.getItemNameField().setOnAction(e -> addToSelected());

		menuBar.getAddFolderItem().setOnAction(e -> focusQuickAdd("Folder"));
		menuBar.getAddFileItem().setOnAction(e -> focusQuickAdd("File"));

		editorPane.getRenameButton().setOnAction(e -> renameSelected());
		menuBar.getRenameItem().setOnAction(e -> renameSelected());

		editorPane.getRemoveButton().setOnAction(e -> removeSelected());
		menuBar.getRemoveItem().setOnAction(e -> removeSelected());

		editorPane.getClearAllButton().setOnAction(e -> clearTree());
		menuBar.getClearTreeItem().setOnAction(e -> clearTree());

	  	menuBar.getSaveTemplateItem()
			.setOnAction(e -> fileActions.saveWithDialog(getWindow(), treePane.getRootNode(), statusBar::setStatus));
	menuBar.getLoadTemplateItem()
			.setOnAction(e -> fileActions.loadWithDialog(getWindow(), treePane.getRootNode(), statusBar::setStatus));

		treePane.getStructureTree().setOnKeyPressed(e -> {
			if (e.getCode() == javafx.scene.input.KeyCode.DELETE) {
				removeSelected();
				e.consume();
			}
		});

		menuBar.getAboutItem().setOnAction(e -> alert(AlertType.INFORMATION, "About MaekDir",
				"MaekDir — Visual Folder & File Structure Generator"));
	}

	private void attachTreeContextMenu() {
		javafx.scene.control.ContextMenu menu = new javafx.scene.control.ContextMenu();

		javafx.scene.control.MenuItem newFolderCtx = new javafx.scene.control.MenuItem("New Folder Here");
		newFolderCtx.setOnAction(e -> promptQuickCreate(true));

		javafx.scene.control.MenuItem newFileCtx = new javafx.scene.control.MenuItem("New File Here");
		newFileCtx.setOnAction(e -> promptQuickCreate(false));

		javafx.scene.control.MenuItem renameCtx = new javafx.scene.control.MenuItem("Rename");
		renameCtx.setOnAction(e -> renameSelected());

		javafx.scene.control.MenuItem removeCtx = new javafx.scene.control.MenuItem("Remove");
		removeCtx.setOnAction(e -> removeSelected());

		javafx.scene.control.MenuItem expandAllCtx = new javafx.scene.control.MenuItem("Expand All");
		expandAllCtx.setOnAction(e -> setExpandedRecursive(treePane.getRootNode(), true));

		javafx.scene.control.MenuItem collapseAllCtx = new javafx.scene.control.MenuItem("Collapse All");
		collapseAllCtx.setOnAction(e -> {
			setExpandedRecursive(treePane.getRootNode(), false);
			treePane.getRootNode().setExpanded(true);
		});

		menu.getItems().addAll(newFolderCtx, newFileCtx, new javafx.scene.control.SeparatorMenuItem(), renameCtx,
				removeCtx, new javafx.scene.control.SeparatorMenuItem(), expandAllCtx, collapseAllCtx);

		// Disable Rename/Remove dynamically when right-clicking Root or an existing
		// target item
		menu.setOnShowing(e -> {
			TreeItem<NodeItem> sel = treePane.getStructureTree().getSelectionModel().getSelectedItem();
			boolean editable = sel != null && sel != treePane.getRootNode() && !sel.getValue().isExisting();
			renameCtx.setDisable(!editable);
			removeCtx.setDisable(!editable);
		});

		treePane.getStructureTree().setContextMenu(menu);
	}

	private void promptQuickCreate(boolean isFolder) {
		TreeItem<NodeItem> selected = treePane.getStructureTree().getSelectionModel().getSelectedItem();
		TreeItem<NodeItem> parent = (selected == null) ? treePane.getRootNode()
				: (selected.getValue().isFolder() ? selected : selected.getParent());

		String typeName = isFolder ? "Folder" : "File";
		TextInputDialog dialog = new TextInputDialog();
		if (getWindow() != null) {
			dialog.initOwner(getWindow());
		}
		dialog.setTitle("New " + typeName);
		dialog.setHeaderText("Create inside: " + parent.getValue().getName());
		dialog.setContentText(typeName + " name:");

		dialog.showAndWait().ifPresent(input -> {
			String validName = validateName(parent, input, null);
			if (validName != null) {
				TreeItem<NodeItem> newNode = new TreeItem<>(new NodeItem(validName, isFolder));
				newNode.setExpanded(true);
				parent.getChildren().add(newNode);
				parent.setExpanded(true);
				treePane.getStructureTree().getSelectionModel().select(newNode);
				statusBar.setStatus("Added " + typeName.toLowerCase() + ": " + validName);
			}
		});
	}

	private void setExpandedRecursive(TreeItem<NodeItem> node, boolean expanded) {
		node.setExpanded(expanded);
		for (TreeItem<NodeItem> child : node.getChildren()) {
			setExpandedRecursive(child, expanded);
		}
	}

	private void attachTreeCountListener() {
		// TreeModificationEvent fires whenever any descendant is added, removed, or
		// replaced
		treePane.getRootNode().addEventHandler(TreeItem.treeNotificationEvent(), e -> refreshStatusCounts());
		refreshStatusCounts();
	}

	private void refreshStatusCounts() {
		int[] counts = new int[2]; // [0] = new folders, [1] = new files
		countNewNodes(treePane.getRootNode(), counts);
		statusBar.updateCounts(counts[0], counts[1]);
	}

	private void countNewNodes(TreeItem<NodeItem> parent, int[] counts) {
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			NodeItem item = child.getValue();
			if (item != null && !item.isExisting()) {
				if (item.isFolder()) {
					counts[0]++;
				} else {
					counts[1]++;
				}
			}
			countNewNodes(child, counts);
		}
	}

	private Window getWindow() {
		return toolbar.getScene() != null ? toolbar.getScene().getWindow() : null;
	}

	private void focusQuickAdd(String type) {
		editorPane.getItemTypeCombo().setValue(type);
		editorPane.getItemNameField().requestFocus();
	}

	private void selectDirectory() {
		DirectoryChooser chooser = new DirectoryChooser();
		chooser.setTitle("Select Target Directory");
		if (targetDir != null && Files.isDirectory(targetDir)) {
			chooser.setInitialDirectory(targetDir.toFile());
		}

		File chosen = chooser.showDialog(getWindow());
	  	if (chosen != null) {
	  		targetDir = chosen.toPath();
	  		toolbar.getTargetPathField().setText(targetDir.toString());
	  		treePane.getDragDropHandler().loadDirectoryIntoRoot(chosen);
	  		String dirName = targetDir.getFileName() != null ? targetDir.getFileName().toString() : targetDir.toString();
	  		statusBar.setStatus("Target directory: " + dirName);
	  	}

	}

	private void addToSelected() {
		TreeItem<NodeItem> selected = treePane.getStructureTree().getSelectionModel().getSelectedItem();
		if (selected == null) {
			selected = treePane.getRootNode();
		} else if (!selected.getValue().isFolder()) {
			selected = selected.getParent();
		}
		addItem(selected);
	}

	private void addItem(TreeItem<NodeItem> parent) {
		String name = validateName(parent, editorPane.getItemNameField().getText(), null);
		if (name == null)
			return;

		boolean isFolder = "Folder".equals(editorPane.getItemTypeCombo().getValue());
		TreeItem<NodeItem> newNode = new TreeItem<>(new NodeItem(name, isFolder));
		newNode.setExpanded(true);

		parent.getChildren().add(newNode);
		parent.setExpanded(true);
		treePane.getStructureTree().getSelectionModel().select(newNode);

	  	editorPane.getItemNameField().clear();
	  	editorPane.getItemNameField().requestFocus();
	  	statusBar.setStatus("Added " + (isFolder ? "folder" : "file") + ": " + name);

	}

	private void renameSelected() {
		TreeItem<NodeItem> selected = getEditableSelection("rename");
		if (selected == null)
			return;

		NodeItem current = selected.getValue();
		TextInputDialog dialog = new TextInputDialog(current.getName());
		if (getWindow() != null) {
			dialog.initOwner(getWindow());
		}
		dialog.setTitle("Rename Item");
		dialog.setHeaderText(null);
		dialog.setContentText("New name:");

	  	dialog.showAndWait().ifPresent(input -> {
	  		String validName = validateName(selected.getParent(), input, current.getName());
	  		if (validName != null) {
	  			selected.setValue(new NodeItem(validName, current.isFolder(), current.getSourcePath()));
	  			statusBar.setStatus("Renamed \"" + current.getName() + "\" to \"" + validName + "\"");
	  		}
	  	});

	}

	private void removeSelected() {
		var selectedItems = new java.util.ArrayList<>(
				treePane.getStructureTree().getSelectionModel().getSelectedItems());
		selectedItems.removeIf(item -> item == null || item == treePane.getRootNode() || item.getValue().isExisting());

		if (selectedItems.isEmpty()) {
			alert(AlertType.INFORMATION, "Nothing Selected",
					"Select one or more newly added folders or files to remove (existing target items cannot be removed).");
			return;
		}

		for (TreeItem<NodeItem> item : selectedItems) {
			if (item.getParent() != null) {
				item.getParent().getChildren().remove(item);
			}
		}
	  	treePane.getStructureTree().getSelectionModel().clearSelection();
	  	int count = selectedItems.size();
	  	statusBar.setStatus("Removed " + count + (count == 1 ? " item" : " items"));

	}

	private void clearTree() {
		if (!hasNewItems(treePane.getRootNode()))
			return;

		Alert confirm = new Alert(AlertType.CONFIRMATION, "Remove all newly added items from the tree?", ButtonType.YES,
				ButtonType.NO);
		if (getWindow() != null) {
			confirm.initOwner(getWindow());
		}
		confirm.setHeaderText(null);
	  	confirm.showAndWait().filter(btn -> btn == ButtonType.YES).ifPresent(btn -> {
	  		clearNewItemsRecursive(treePane.getRootNode());
	  		statusBar.setStatus("Cleared all newly staged items");
	  	});

	}

	private boolean hasNewItems(TreeItem<NodeItem> parent) {
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			if (!child.getValue().isExisting() || hasNewItems(child)) {
				return true;
			}
		}
		return false;
	}

	private void clearNewItemsRecursive(TreeItem<NodeItem> parent) {
		parent.getChildren().removeIf(child -> !child.getValue().isExisting());
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			clearNewItemsRecursive(child);
		}
	}

	private TreeItem<NodeItem> getEditableSelection(String action) {
		TreeItem<NodeItem> selected = treePane.getStructureTree().getSelectionModel().getSelectedItem();
		if (selected == null || selected == treePane.getRootNode() || selected.getValue().isExisting()) {
			alert(AlertType.INFORMATION, "Nothing Selected",
					"Select a newly added folder or file to " + action + " (existing target items cannot be edited).");
			return null;
		}
		return selected;
	}

	private String validateName(TreeItem<NodeItem> parent, String rawName, String currentName) {
		if (rawName == null || rawName.isBlank()) {
			alert(AlertType.WARNING, "Missing Name", "Please enter a name.");
			return null;
		}
		String clean = rawName.trim();
		if (clean.equals(".") || clean.equals("..") || clean.matches(".*[\\\\/:*?\"<>|].*")) {
			alert(AlertType.WARNING, "Invalid Name", "Names cannot be '.' or '..' or contain \\ / : * ? \" < > |");
			return null;
		}
		if (clean.matches(WINDOWS_RESERVED_REGEX)) {
			alert(AlertType.WARNING, "Reserved Name", "\"" + clean + "\" is a reserved Windows system name.");
			return null;
		}
		boolean duplicate = parent != null && parent.getChildren().stream().map(c -> c.getValue().getName())
				.filter(java.util.Objects::nonNull)
				.anyMatch(n -> n.equalsIgnoreCase(clean) && (currentName == null || !n.equalsIgnoreCase(currentName)));
		if (duplicate) {
			alert(AlertType.WARNING, "Duplicate Name", "\"" + clean + "\" already exists in this folder.");
			return null;
		}
		return clean;
	}

	private void alert(AlertType type, String title, String msg) {
		Alert alert = new Alert(type, msg, ButtonType.OK);
		if (getWindow() != null) {
			alert.initOwner(getWindow());
		}
		alert.setTitle(title);
		alert.setHeaderText(null);
		alert.showAndWait();
	}

	private void triggerGenerate() {
		fileActions.generateToTarget(getWindow(), targetDir, treePane.getRootNode(), () -> {
			if (targetDir != null && Files.isDirectory(targetDir)) {
				treePane.getDragDropHandler().loadDirectoryIntoRoot(targetDir.toFile());
				String dirName = targetDir.getFileName() != null ? targetDir.getFileName().toString()
						: targetDir.toString();
				statusBar.setStatus("Generated structure in: " + dirName);
			}
		});
	}
}
