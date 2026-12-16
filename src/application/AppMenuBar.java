package application;

import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.KeyCombination;

public class AppMenuBar extends MenuBar {

	private final MenuItem selectDirItem;
	private final MenuItem generateItem;
	private final MenuItem saveTemplateItem;
	private final MenuItem loadTemplateItem;
	private final MenuItem openExplorerItem;
	private final MenuItem exitItem;

	private final MenuItem addFolderItem;
	private final MenuItem addFileItem;
	private final MenuItem renameItem;
	private final MenuItem removeItem;
	private final MenuItem clearTreeItem;

	private final MenuItem aboutItem;

	public AppMenuBar() {
		// File Menu
		Menu fileMenu = new Menu("File");
		selectDirItem = new MenuItem("Select Target Directory...");
		selectDirItem.setAccelerator(KeyCombination.keyCombination("Ctrl+O"));

		generateItem = new MenuItem("Generate Structure");
		generateItem.setAccelerator(KeyCombination.keyCombination("Ctrl+Enter"));

		saveTemplateItem = new MenuItem("Save Template...");
		saveTemplateItem.setAccelerator(KeyCombination.keyCombination("Ctrl+S"));

		loadTemplateItem = new MenuItem("Load Template...");
		loadTemplateItem.setAccelerator(KeyCombination.keyCombination("Ctrl+L"));

		openExplorerItem = new MenuItem("Open Target in File Explorer");
		openExplorerItem.setAccelerator(KeyCombination.keyCombination("Ctrl+E"));

		exitItem = new MenuItem("Exit");

		fileMenu.getItems().addAll(selectDirItem, generateItem, new SeparatorMenuItem(), saveTemplateItem,
				loadTemplateItem, new SeparatorMenuItem(), openExplorerItem, new SeparatorMenuItem(), exitItem);

		// Edit Menu
		Menu editMenu = new Menu("Edit");
		addFolderItem = new MenuItem("Add Folder");
		addFolderItem.setAccelerator(KeyCombination.keyCombination("Ctrl+N"));

		addFileItem = new MenuItem("Add File");
		addFileItem.setAccelerator(KeyCombination.keyCombination("Ctrl+Shift+N"));

		renameItem = new MenuItem("Rename Selected");
		renameItem.setAccelerator(KeyCombination.keyCombination("F2"));

		removeItem = new MenuItem("Remove Selected");
		removeItem.setAccelerator(KeyCombination.keyCombination("Delete"));

		clearTreeItem = new MenuItem("Clear Tree");

		editMenu.getItems().addAll(addFolderItem, addFileItem, new SeparatorMenuItem(), renameItem, removeItem,
				new SeparatorMenuItem(), clearTreeItem);

		// Help Menu
		Menu helpMenu = new Menu("Help");
		aboutItem = new MenuItem("About MaekDir");
		helpMenu.getItems().add(aboutItem);

		this.getMenus().addAll(fileMenu, editMenu, helpMenu);
	}

	public MenuItem getSelectDirItem() { return selectDirItem; }
	public MenuItem getGenerateItem() { return generateItem; }
	public MenuItem getSaveTemplateItem() { return saveTemplateItem; }
	public MenuItem getLoadTemplateItem() { return loadTemplateItem; }
	public MenuItem getOpenExplorerItem() { return openExplorerItem; }
	public MenuItem getExitItem() { return exitItem; }
	public MenuItem getAddFolderItem() { return addFolderItem; }
	public MenuItem getAddFileItem() { return addFileItem; }
	public MenuItem getRenameItem() { return renameItem; }
	public MenuItem getRemoveItem() { return removeItem; }
	public MenuItem getClearTreeItem() { return clearTreeItem; }
	public MenuItem getAboutItem() { return aboutItem; }
}
