package ui.controller;

import domain.model.User;
import exception.EntityNotFoundException;
import exception.RepositoryException;
import exception.ValidationException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import service.SocialNetworkService;
import ui.MessageAlert;
import utils.observer.Observable;
import utils.observer.Observer;

/** Controller for the separate user creation and editing dialog. */
public final class UserDialogController implements Observer {
    @FXML private Label dialogTitleLabel;
    @FXML private Label idLabel;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private TextField birthDateField;
    @FXML private TextField descriptionField;

    private SocialNetworkService socialNetworkService;
    private User userToEdit;

    /** Injects the application service after the FXML controller has been loaded. */
    public void setSocialNetworkService(SocialNetworkService socialNetworkService) {
        if (socialNetworkService == null) {
            throw new IllegalArgumentException("Social-network service is required.");
        }
        if (this.socialNetworkService != null) {
            this.socialNetworkService.removeObserver(this);
        }
        this.socialNetworkService = socialNetworkService;
        this.socialNetworkService.addObserver(this);
    }

    /**
     * Supplies the selected user; null means that the dialog creates a new user.
     *
     * @param user selected user, or null in add mode
     */
    public void setUser(User user) {
        this.userToEdit = user;
        if (user == null) {
            dialogTitleLabel.setText("Add user");
            idLabel.setText("ID will be generated when saved");
            clearFields();
        } else {
            dialogTitleLabel.setText("Edit user");
            idLabel.setText("User ID: " + user.getId());
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            emailField.setText(user.getEmail());
            birthDateField.setText(user.getBirthDate());
            descriptionField.setText(user.getDescription());
        }
    }

    /**
     * Refreshes the edited profile when the observed user service changes.
     *
     * @param source observable service that published the change
     */
    @Override
    public void update(Observable source) {
        if (source != socialNetworkService || userToEdit == null) {
            return;
        }
        Runnable refresh = () -> {
            try {
                socialNetworkService.findUserById(userToEdit.getId()).ifPresent(user -> {
                    userToEdit = user;
                    idLabel.setText("User ID: " + user.getId());
                    firstNameField.setText(user.getFirstName());
                    lastNameField.setText(user.getLastName());
                    emailField.setText(user.getEmail());
                    birthDateField.setText(user.getBirthDate());
                    descriptionField.setText(user.getDescription());
                });
            } catch (RepositoryException | IllegalArgumentException exception) {
                MessageAlert.showError("Could not refresh user", exception.getMessage());
            }
        };
        if (Platform.isFxApplicationThread()) {
            refresh.run();
        } else {
            Platform.runLater(refresh);
        }
    }

    @FXML
    private void handleSave() {
        if (socialNetworkService == null) {
            MessageAlert.showError("Application error", "The service has not been initialized.");
            return;
        }
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        String email = emailField.getText();
        String birthDate = birthDateField.getText();
        String description = descriptionField.getText();

        try {
            if (userToEdit == null) {
                User created = socialNetworkService.addUser(firstName, lastName, email, birthDate, description);
                MessageAlert.showInformation("User created",
                        "User " + created.getFullName() + " was created with ID " + created.getId() + ".");
            } else {
                User updated = socialNetworkService.updateUser(userToEdit.getId(), firstName, lastName,
                        email, birthDate, description);
                MessageAlert.showInformation("User updated",
                        "The profile for " + updated.getFullName() + " was updated.");
            }
            closeWindow();
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not save user", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void clearFields() {
        firstNameField.clear();
        lastNameField.clear();
        emailField.clear();
        birthDateField.clear();
        descriptionField.clear();
    }

    private void closeWindow() {
        if (socialNetworkService != null) {
            socialNetworkService.removeObserver(this);
        }
        Stage stage = (Stage) firstNameField.getScene().getWindow();
        stage.close();
    }
}
