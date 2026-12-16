package application;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.concurrent.Task;
import javafx.scene.Cursor;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.stage.Window;

public class TreeDragDropHandler {

	private static final DataFormat NODE_MIME = new DataFormat("application/x-maekdir-node");
	private final TreeView<NodeItem> structureTree;
	private final TreeItem<NodeItem> rootNode;
	private List<TreeItem<NodeItem>> draggedItems = List.of();
	private static final int MAX_IMPORT_NODES = 5_000;
	private final java.util.concurrent.atomic.AtomicBoolean importing = new java.util.concurrent.atomic.AtomicBoolean(
			false);

	public TreeDragDropHandler(TreeView<NodeItem> structureTree, TreeItem<NodeItem> rootNode) {
		this.structureTree = structureTree;
		this.rootNode = rootNode;
	}

	public void attachToCell(TreeCell<NodeItem> cell) {
		cell.setOnDragDetected(e -> {
			TreeItem<NodeItem> clicked = cell.getTreeItem();
			if (clicked == null || clicked == rootNode || clicked.getValue().isExisting())
				return;

			var sel = structureTree.getSelectionModel().getSelectedItems();
			List<TreeItem<NodeItem>> raw = sel.contains(clicked) ? new ArrayList<>(sel) : List.of(clicked);
			draggedItems = raw.stream().filter(
					i -> i != null && i != rootNode && !i.getValue().isExisting() && !hasSelectedAncestor(i, raw))
					.sorted(Comparator.comparingInt(structureTree::getRow)).toList();
			if (draggedItems.isEmpty())
				return;

			Dragboard db = cell.startDragAndDrop(TransferMode.MOVE);
			ClipboardContent content = new ClipboardContent();
			content.put(NODE_MIME, draggedItems.size() + " item(s)");
			db.setContent(content);
			e.consume();
		});

		cell.setOnDragOver(e -> {
			Dragboard db = e.getDragboard();
			TreeItem<NodeItem> target = cell.getTreeItem();
			if (db.hasContent(NODE_MIME) && !draggedItems.isEmpty() && target != null
					&& draggedItems.stream().allMatch(s -> canDrop(s, target))) {
				e.acceptTransferModes(TransferMode.MOVE);
			} else if (db.hasFiles()) {
				e.acceptTransferModes(TransferMode.COPY);
			}
			e.consume();
		});

		cell.setOnDragEntered(e -> {
			Dragboard db = e.getDragboard();
			TreeItem<NodeItem> target = cell.getTreeItem();
			if (target == null)
				return;
			clearCellDragClasses(cell);
			if (db.hasContent(NODE_MIME) && !draggedItems.isEmpty()
					&& draggedItems.stream().allMatch(s -> canDrop(s, target))) {
				cell.getStyleClass().add("drag-move-target");
			} else if (db.hasFiles()) {
				cell.getStyleClass().add("drag-file-target");
			}
		});

		cell.setOnDragExited(e -> clearCellDragClasses(cell));

		cell.setOnDragDropped(e -> {
			clearCellDragClasses(cell);
			Dragboard db = e.getDragboard();
			TreeItem<NodeItem> target = cell.getTreeItem();
			boolean ok = false;

			if (db.hasContent(NODE_MIME) && !draggedItems.isEmpty() && target != null
					&& draggedItems.stream().allMatch(s -> canDrop(s, target))) {
				ok = moveNodes(draggedItems, target);
			} else if (db.hasFiles()) {
				TreeItem<NodeItem> dest = (target == null) ? rootNode
						: (target.getValue().isFolder() ? target : target.getParent());
				if (dest != null) {
					importFiles(db.getFiles(), dest, false);
					ok = true;
				}
			}
			e.setDropCompleted(ok);
			e.consume();
		});

		cell.setOnDragDone(e -> {
			clearCellDragClasses(cell);
			draggedItems = List.of();
			e.consume();
		});


		cell.setOnDragDone(e -> {
			draggedItems = List.of();
			e.consume();
		});
	}

	public void attachToTree(TreeView<NodeItem> tree) {
		tree.setOnDragOver(e -> {
			if (e.getDragboard().hasFiles())
				e.acceptTransferModes(TransferMode.COPY);
			e.consume();
		});
		tree.setOnDragEntered(e -> {
			if (e.getDragboard().hasFiles() && !tree.getStyleClass().contains("drag-tree-target")) {
				tree.getStyleClass().add("drag-tree-target");
			}
		});
		tree.setOnDragExited(e -> tree.getStyleClass().remove("drag-tree-target"));
		tree.setOnDragDropped(e -> {
			tree.getStyleClass().remove("drag-tree-target");
			if (e.getDragboard().hasFiles()) {
				importFiles(e.getDragboard().getFiles(), rootNode, false);
				e.setDropCompleted(true);
			}
			e.consume();
		});
	}

	private void clearCellDragClasses(TreeCell<NodeItem> cell) {
		cell.getStyleClass().removeAll("drag-move-target", "drag-file-target");
	}


	public void loadDirectoryIntoRoot(File dir) {
		if (dir == null || !dir.isDirectory())
			return;
		String name = dir.getName().isEmpty() ? dir.getAbsolutePath() : dir.getName();
		rootNode.setValue(new NodeItem(name + " (Target Directory)", true, dir.toPath(), true));
		rootNode.getChildren().clear();
		rootNode.setExpanded(true);

		File[] children;
		try {
			children = dir.listFiles();
		} catch (SecurityException ex) {
			children = null;
		}

		if (children == null) {
			Window owner = structureTree.getScene() != null ? structureTree.getScene().getWindow() : null;
			FileErrorHandler.showError(owner, "Directory Read Error",
					"Could not read contents of:\n" + dir.getAbsolutePath(),
					new IOException("Access denied or directory cannot be read."));
			return;
		}

		Arrays.sort(children,
				Comparator.comparing(File::isFile).thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
		importFiles(Arrays.asList(children), rootNode, true);
	}

	private boolean moveNodes(List<TreeItem<NodeItem>> sources, TreeItem<NodeItem> target) {
		TreeItem<NodeItem> newParent = target.getValue().isFolder() ? target : target.getParent();
		if (newParent == null)
			return false;

		int idx = target.getValue().isFolder() ? newParent.getChildren().size()
				: Math.max(0, newParent.getChildren().indexOf(target));
		for (TreeItem<NodeItem> src : sources) {
			TreeItem<NodeItem> oldParent = src.getParent();
			if (oldParent == null)
				continue;
			if (oldParent == newParent && !target.getValue().isFolder() && oldParent.getChildren().indexOf(src) < idx)
				idx--;
			oldParent.getChildren().remove(src);
			newParent.getChildren().add(Math.min(idx++, newParent.getChildren().size()), src);
		}
		newParent.setExpanded(true);
		structureTree.getSelectionModel().clearSelection();
		sources.forEach(structureTree.getSelectionModel()::select);
		return true;
	}

	private void importFiles(List<File> files, TreeItem<NodeItem> parent, boolean existing) {
		if (!importing.compareAndSet(false, true)) {
			return;
		}

		List<File> filesCopy = new ArrayList<>(files);
		Set<String> existingNames = new HashSet<>();
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			existingNames.add(child.getValue().getName().toLowerCase());
		}

		setTreeCursor(Cursor.WAIT);

		Task<ImportResult> importTask = new Task<>() {
			@Override
			protected ImportResult call() {
				List<TreeItem<NodeItem>> builtNodes = new ArrayList<>();
				List<String> unreadablePaths = new ArrayList<>();
				int[] count = { 0 };
				boolean[] truncated = { false };

				for (File f : filesCopy) {
					if (count[0] >= MAX_IMPORT_NODES) {
						truncated[0] = true;
						break;
					}
					if (existingNames.add(f.getName().toLowerCase())) {
						builtNodes.add(buildNode(f, unreadablePaths, existing, count, truncated));
					}
				}
				return new ImportResult(builtNodes, unreadablePaths, truncated[0]);
			}
		};

		importTask.setOnSucceeded(e -> {
			importing.set(false);
			setTreeCursor(Cursor.DEFAULT);
			ImportResult result = importTask.getValue();
			if (!result.nodes().isEmpty()) {
				parent.getChildren().addAll(result.nodes());
				parent.setExpanded(true);
				if (!existing) {
					structureTree.getSelectionModel().select(result.nodes().get(result.nodes().size() - 1));
				}
			}
			if (result.truncated()) {
				Window owner = structureTree.getScene() != null ? structureTree.getScene().getWindow() : null;
				FileErrorHandler.showError(owner, "Import Limit Reached",
						"Stopped importing after " + MAX_IMPORT_NODES + " items to keep the UI responsive.",
						new IOException("Directory tree exceeded maximum preview size."));
			} else if (!result.unreadablePaths().isEmpty()) {
				Window owner = structureTree.getScene() != null ? structureTree.getScene().getWindow() : null;
				FileErrorHandler.showError(owner, "Directory Read Warning",
						"Some subdirectories could not be read:\n" + String.join("\n", result.unreadablePaths()),
						new IOException("Access denied or directory cannot be read."));
			}
		});

		importTask.setOnFailed(e -> {
			importing.set(false);
			setTreeCursor(Cursor.DEFAULT);
			Window owner = structureTree.getScene() != null ? structureTree.getScene().getWindow() : null;
			Throwable ex = importTask.getException();
			IOException ioEx = (ex instanceof IOException io) ? io : new IOException(ex);
			FileErrorHandler.showError(owner, "Import Failed", "Could not import files.", ioEx);
		});

		Thread worker = new Thread(importTask, "maekdir-import-worker");
		worker.setDaemon(true);
		worker.start();
	}

	private TreeItem<NodeItem> buildNode(File file, List<String> unreadablePaths, boolean existing, int[] count,
			boolean[] truncated) {
		count[0]++;
		TreeItem<NodeItem> item = new TreeItem<>(
				new NodeItem(file.getName(), file.isDirectory(), file.toPath(), existing));
		if (file.isDirectory() && !java.nio.file.Files.isSymbolicLink(file.toPath())) {
			importSortedChildren(file, item, unreadablePaths, existing, count, truncated);
			item.setExpanded(!existing);
		}
		return item;
	}

	private void importSortedChildren(File dir, TreeItem<NodeItem> parent, List<String> unreadablePaths,
			boolean existing, int[] count, boolean[] truncated) {
		if (count[0] >= MAX_IMPORT_NODES) {
			truncated[0] = true;
			return;
		}

		File[] children;
		try {
			children = dir.listFiles();
		} catch (SecurityException ex) {
			children = null;
		}

		if (children == null) {
			unreadablePaths.add(dir.getAbsolutePath());
			return;
		}

		Arrays.sort(children,
				Comparator.comparing(File::isFile).thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
		for (File child : children) {
			if (count[0] >= MAX_IMPORT_NODES) {
				truncated[0] = true;
				break;
			}
			parent.getChildren().add(buildNode(child, unreadablePaths, existing, count, truncated));
		}
	}

	private record ImportResult(List<TreeItem<NodeItem>> nodes, List<String> unreadablePaths, boolean truncated) {
	}

	private void setTreeCursor(Cursor cursor) {
		if (structureTree.getScene() != null) {
			structureTree.getScene().setCursor(cursor);
		}
	}

	private boolean hasSelectedAncestor(TreeItem<NodeItem> item, List<TreeItem<NodeItem>> selected) {
		for (TreeItem<NodeItem> p = item.getParent(); p != null; p = p.getParent()) {
			if (selected.contains(p))
				return true;
		}
		return false;
	}

	private boolean hasDuplicate(TreeItem<NodeItem> parent, String name) {
		return parent.getChildren().stream().anyMatch(c -> c.getValue().getName().equalsIgnoreCase(name));
	}

	private boolean canDrop(TreeItem<NodeItem> src, TreeItem<NodeItem> target) {
		if (src == target || src == rootNode)
			return false;
		for (TreeItem<NodeItem> c = target; c != null; c = c.getParent())
			if (c == src)
				return false;
		TreeItem<NodeItem> dest = target.getValue().isFolder() ? target : target.getParent();
		return dest != null && (dest == src.getParent() || !hasDuplicate(dest, src.getValue().getName()));
	}

}
