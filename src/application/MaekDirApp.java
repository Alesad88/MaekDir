package application;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MaekDirApp extends Application {

	@Override
	public void start(Stage primaryStage) {
		AppMenuBar menuBar = new AppMenuBar();
		TopToolbar toolbar = new TopToolbar();
		TreePreviewPane treePane = new TreePreviewPane();
		ItemEditorPane editorPane = new ItemEditorPane();
		StatusBar statusBar = new StatusBar();

		new MaekDirController(menuBar, toolbar, treePane, editorPane, statusBar);

		VBox topContainer = new VBox(menuBar, toolbar);

		SplitPane centerSplit = new SplitPane(treePane, editorPane);
		centerSplit.setDividerPositions(0.62);

		BorderPane root = new BorderPane();
		root.setTop(topContainer);
		root.setCenter(centerSplit);
		root.setBottom(statusBar);

		Scene scene = new Scene(root, 900, 600);
		String stylesheet = java.util.Objects.requireNonNull(getClass().getResource("theme.css")).toExternalForm();
		scene.getStylesheets().add(stylesheet);

		primaryStage.setTitle("MaekDir");
		primaryStage.setMinWidth(700);
		primaryStage.setMinHeight(480);
		primaryStage.setScene(scene);
		primaryStage.show();
	}
}