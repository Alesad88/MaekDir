package application;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class StatusBar extends HBox {

    private final Label statusLabel;
    private final Label countLabel;

    public StatusBar() {
        super(10);
        this.setPadding(new Insets(6, 15, 6, 15));
        this.setAlignment(Pos.CENTER_LEFT);
        this.getStyleClass().add("status-bar");

        statusLabel = new Label("Ready");
        statusLabel.getStyleClass().add("status-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        countLabel = new Label("0 new folders, 0 new files");
        countLabel.getStyleClass().add("status-label");

        this.getChildren().addAll(statusLabel, spacer, countLabel);
    }

    public void setStatus(String message) {
        statusLabel.setText(message);
    }

    public void updateCounts(int folders, int files) {
        String folderWord = (folders == 1) ? "folder" : "folders";
        String fileWord = (files == 1) ? "file" : "files";
        countLabel.setText(folders + " new " + folderWord + ", " + files + " new " + fileWord);
    }
}
