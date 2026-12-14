package ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/** Centralized JavaFX alerts used by controllers for user-facing feedback. */
public final class MessageAlert {
    private MessageAlert() {
    }

    /**
     * Displays an error message.
     *
     * @param title alert title
     * @param message message shown to the user
     */
    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null || message.trim().isEmpty()
                ? "The operation could not be completed." : message);
        alert.showAndWait();
    }

    /**
     * Displays an informational message.
     *
     * @param title alert title
     * @param message message shown to the user
     */
    public static void showInformation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Asks the user to confirm an operation.
     *
     * @param title alert title
     * @param message confirmation question
     * @return true only when the user presses Yes
     */
    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.YES;
    }
}
