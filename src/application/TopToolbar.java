package application;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class TopToolbar extends HBox {

	private final TextField targetPathField;
	private final Button browseButton;
	private final Button generateButton;

	public TopToolbar() {
		super(10);
		this.setPadding(new Insets(12, 15, 12, 15));
		this.setAlignment(Pos.CENTER_LEFT);
		this.getStyleClass().add("top-toolbar");

		Label pathLabel = new Label("Target Directory:");
		pathLabel.getStyleClass().add("toolbar-label");

		targetPathField = new TextField();
		targetPathField.setPromptText("Select a destination folder in File Explorer...");
		targetPathField.setEditable(false);
		targetPathField.getStyleClass().add("dark-input");
		HBox.setHgrow(targetPathField, Priority.ALWAYS);

		browseButton = new Button("Browse...");
		browseButton.getStyleClass().add("btn-neutral");

		generateButton = new Button("Generate Structure");
		generateButton.getStyleClass().add("btn-primary");

		this.getChildren().addAll(pathLabel, targetPathField, browseButton, generateButton);
	}


	public TextField getTargetPathField() {
		return targetPathField;
	}

	public Button getBrowseButton() {
		return browseButton;
	}

	public Button getGenerateButton() {
		return generateButton;
	}
}
