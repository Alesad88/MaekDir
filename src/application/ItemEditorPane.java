package application;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class ItemEditorPane extends VBox {

	private final TextField itemNameField;
	private final ComboBox<String> itemTypeCombo;
	private final Button addToSelectedButton;
	private final Button addToRootButton;
	private final Button renameButton;
	private final Button removeButton;
	private final Button clearAllButton;

	public ItemEditorPane() {
		super(14);
		this.setPadding(new Insets(15));
		this.getStyleClass().add("editor-pane");

		Label formHeader = new Label("Add New Item");
		formHeader.getStyleClass().add("section-header");

		// Name Input
		VBox nameBox = new VBox(5);
		Label nameLabel = new Label("Item Name:");
		nameLabel.getStyleClass().add("field-label");

		itemNameField = new TextField();
		itemNameField.setPromptText("e.g., Textures or data.json");
		itemNameField.getStyleClass().add("dark-input");
		nameBox.getChildren().addAll(nameLabel, itemNameField);

		// Type Selector
		VBox typeBox = new VBox(5);
		Label typeLabel = new Label("Item Type:");
		typeLabel.getStyleClass().add("field-label");

		itemTypeCombo = new ComboBox<>();
		itemTypeCombo.getItems().addAll("Folder", "File");
		itemTypeCombo.setValue("Folder");
		itemTypeCombo.setMaxWidth(Double.MAX_VALUE);
		typeBox.getChildren().addAll(typeLabel, itemTypeCombo);

		// Action Buttons
		VBox buttonBox = new VBox(8);
		buttonBox.setPadding(new Insets(10, 0, 0, 0));

		addToSelectedButton = new Button("Add to Selected Folder");
		addToSelectedButton.setMaxWidth(Double.MAX_VALUE);
		addToSelectedButton.getStyleClass().add("btn-teal");

		addToRootButton = new Button("Add to Root Directory");
		addToRootButton.setMaxWidth(Double.MAX_VALUE);
		addToRootButton.getStyleClass().add("btn-slate");

		Separator separator = new Separator();
		separator.setPadding(new Insets(6, 0, 6, 0));

		renameButton = new Button("Rename Selected");
		renameButton.setMaxWidth(Double.MAX_VALUE);
		renameButton.getStyleClass().add("btn-blue-muted");

		removeButton = new Button("Remove Selected Item");
		removeButton.setMaxWidth(Double.MAX_VALUE);
		removeButton.getStyleClass().add("btn-danger-muted");

		clearAllButton = new Button("Clear Tree");
		clearAllButton.setMaxWidth(Double.MAX_VALUE);
		clearAllButton.getStyleClass().add("btn-clear");

		buttonBox.getChildren().addAll(addToSelectedButton, addToRootButton, separator, renameButton, removeButton,
				clearAllButton);

		this.getChildren().addAll(formHeader, nameBox, typeBox, buttonBox);
	}

	public TextField getItemNameField() {
		return itemNameField;
	}

	public ComboBox<String> getItemTypeCombo() {
		return itemTypeCombo;
	}

	public Button getAddToSelectedButton() {
		return addToSelectedButton;
	}

	public Button getAddToRootButton() {
		return addToRootButton;
	}

	public Button getRenameButton() {
		return renameButton;
	}

	public Button getRemoveButton() {
		return removeButton;
	}

	public Button getClearAllButton() {
		return clearAllButton;
	}
}
