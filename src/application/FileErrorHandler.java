package application;

import java.io.IOException;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.Window;

public class FileErrorHandler {

	private FileErrorHandler() {
	}

	public static void showError(Window owner, String title, String message, IOException exception) {
		Runnable showDialog = () -> {
			Alert alert = new Alert(AlertType.ERROR);
			if (owner != null) {
				alert.initOwner(owner);
			}
			alert.setTitle(title);
			alert.setHeaderText(message);

			String details = (exception != null && exception.getMessage() != null && !exception.getMessage().isBlank())
					? exception.getMessage()
					: "An unexpected file system error occurred.";
			alert.setContentText(details);
			alert.showAndWait();
		};

		if (Platform.isFxApplicationThread()) {
			showDialog.run();
		} else {
			Platform.runLater(showDialog);
		}
	}
}
