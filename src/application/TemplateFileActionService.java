package application;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.concurrent.Task;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TreeItem;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class TemplateFileActionService {

	private final TemplateStorage storage = new TemplateStorage();
	private final DirectoryGenerator generator = new DirectoryGenerator();
	private boolean generating = false;

	public void saveWithDialog(Window owner, TreeItem<NodeItem> rootNode, java.util.function.Consumer<String> onStatus) {
		if (!hasNewItems(rootNode)) {
			showAlert(owner, AlertType.WARNING, "Nothing to Save",
					"Add at least one new folder or file before saving a template.");
			return;
		}

		FileChooser chooser = createTemplateChooser("Save Folder Template");
		File file = chooser.showSaveDialog(owner);
		if (file == null) {
			return;
		}

		String lowerName = file.getName().toLowerCase();
		if (!lowerName.endsWith(".maekdir") && !lowerName.endsWith(".txt")) {
			file = new File(file.getParentFile(), file.getName() + ".maekdir");
		}

		try {
			storage.saveTemplate(file.toPath(), rootNode);
			if (onStatus != null) {
				onStatus.accept("Saved template: " + file.getName());
			}
			showAlert(owner, AlertType.INFORMATION, "Template Saved", "Saved template to:\n" + file.getName());
		} catch (IOException ex) {
			FileErrorHandler.showError(owner, "Save Template Failed",
					"Could not save template to:\n" + file.getAbsolutePath(), ex);
		}
	}

	public void loadWithDialog(Window owner, TreeItem<NodeItem> rootNode, java.util.function.Consumer<String> onStatus) {
		FileChooser chooser = createTemplateChooser("Load Folder Template");
		File file = chooser.showOpenDialog(owner);
		if (file == null) {
			return;
		}

		try {
			storage.loadTemplate(file.toPath(), rootNode);
			if (onStatus != null) {
				onStatus.accept("Loaded template: " + file.getName());
			}
		} catch (IOException ex) {
			FileErrorHandler.showError(owner, "Load Template Failed",
					"Could not load template from:\n" + file.getAbsolutePath(), ex);
		}
	}


	public void generateToTarget(Window owner, Path targetDir, TreeItem<NodeItem> rootNode,
			Runnable onGenerationSuccess) {
		if (generating) {
			return;
		}
		if (targetDir == null) {
			showAlert(owner, AlertType.WARNING, "No Target Directory", "Select a target directory first.");
			return;
		}
		if (!hasNewItems(rootNode)) {
			showAlert(owner, AlertType.WARNING, "Nothing to Generate",
					"Add at least one new folder or file before generating.");
			return;
		}


		TreeItem<NodeItem> treeSnapshot = snapshotTree(rootNode);
		generating = true;
		setWindowCursor(owner, Cursor.WAIT);

		Task<Void> generateTask = new Task<>() {
			@Override
			protected Void call() throws Exception {
				generator.generate(targetDir, treeSnapshot);
				return null;
			}
		};

		generateTask.setOnSucceeded(e -> {
			generating = false;
			setWindowCursor(owner, Cursor.DEFAULT);
			if (onGenerationSuccess != null) {
				onGenerationSuccess.run();
			}
			showAlert(owner, AlertType.INFORMATION, "Success", "Structure created in:\n" + targetDir);
		});

		generateTask.setOnFailed(e -> {
			generating = false;
			setWindowCursor(owner, Cursor.DEFAULT);
			Throwable ex = generateTask.getException();
			IOException ioEx = (ex instanceof IOException io) ? io : new IOException(ex);
			FileErrorHandler.showError(owner, "Generation Failed",
					"Could not create files and folders in:\n" + targetDir, ioEx);
		});

		Thread worker = new Thread(generateTask, "maekdir-generate-worker");
		worker.setDaemon(true);
		worker.start();
	}


	public void openInExplorer(Window owner, Path targetDir) {
		if (targetDir == null || !Files.exists(targetDir)) {
			showAlert(owner, AlertType.WARNING, "Directory Not Found", "Select an existing target directory first.");
			return;
		}

		try {
			if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
				Desktop.getDesktop().open(targetDir.toFile());
			} else {
				new ProcessBuilder("explorer.exe", targetDir.toString()).start();
			}
		} catch (IOException ex) {
			FileErrorHandler.showError(owner, "Explorer Error",
					"Could not open directory in File Explorer:\n" + targetDir, ex);
		}
	}

	private TreeItem<NodeItem> snapshotTree(TreeItem<NodeItem> source) {
		TreeItem<NodeItem> copy = new TreeItem<>(source.getValue());
		List<TreeItem<NodeItem>> childCopies = new ArrayList<>(source.getChildren().size());
		for (TreeItem<NodeItem> child : source.getChildren()) {
			childCopies.add(snapshotTree(child));
		}
		copy.getChildren().addAll(childCopies);
		return copy;
	}

	private boolean hasNewItems(TreeItem<NodeItem> parent) {
		for (TreeItem<NodeItem> child : parent.getChildren()) {
			if (!child.getValue().isExisting() || hasNewItems(child)) {
				return true;
			}
		}
		return false;
	}

	private void setWindowCursor(Window owner, Cursor cursor) {
		if (owner != null && owner.getScene() != null) {
			owner.getScene().setCursor(cursor);
		}
	}

	private FileChooser createTemplateChooser(String title) {
		FileChooser chooser = new FileChooser();
		chooser.setTitle(title);
		chooser.getExtensionFilters()
				.add(new FileChooser.ExtensionFilter("MaekDir Template (*.maekdir, *.txt)", "*.maekdir", "*.txt"));
		return chooser;
	}

	private void showAlert(Window owner, AlertType type, String title, String message) {
		Alert alert = new Alert(type, message, ButtonType.OK);
		if (owner != null) {
			alert.initOwner(owner);
		}
		alert.setTitle(title);
		alert.setHeaderText(null);
		alert.showAndWait();
	}
}
