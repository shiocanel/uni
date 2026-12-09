package ui.controller;

import domain.model.User;
import exception.EntityNotFoundException;
import exception.RepositoryException;
import exception.ValidationException;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import service.SocialNetworkService;
import ui.MessageAlert;
import utils.observer.Observable;
import utils.observer.Observer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Initial profile-selection screen. Choosing a profile simulates login without credentials. */
public final class ProfileSelectionController implements Observer {
    @FXML private ListView<User> profilesList;
    @FXML private Label profileCountLabel;
    @FXML private Label emptyStateLabel;
    @FXML private Button continueButton;

    private final ObservableList<User> profiles = FXCollections.observableArrayList();
    private SocialNetworkService socialNetworkService;
    private Consumer<User> onProfileSelected;

    @FXML
    private void initialize() {
        profilesList.setItems(profiles);
        profilesList.setCellFactory(list -> new ListCell<User>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(user.getFullName() + "   ·   ID " + user.getId()
                            + (user.getEmail().isEmpty() ? "" : "\n" + user.getEmail()));
                }
            }
        });
        profilesList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldUser, selectedUser) -> continueButton.setDisable(selectedUser == null));
        profilesList.setPlaceholder(new Label("No profiles yet. Create the first one to get started."));
        continueButton.setDisable(true);
    }

    /** Injects the service and callback after the FXML view has been loaded. */
    public void setDependencies(SocialNetworkService service, Consumer<User> profileSelected) {
        if (service == null || profileSelected == null) {
            throw new IllegalArgumentException("Profile selection dependencies are required.");
        }
        if (socialNetworkService != null) {
            socialNetworkService.removeObserver(this);
        }
        socialNetworkService = service;
        onProfileSelected = profileSelected;
        socialNetworkService.addObserver(this);
        refreshProfiles();
    }

    /** Refreshes the list when users are added, edited or deleted. */
    @Override
    public void update(Observable source) {
        if (source != socialNetworkService) {
            return;
        }
        Platform.runLater(this::refreshProfilesSafely);
    }

    @FXML
    private void handleContinue() {
        User selected = profilesList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showInformation("Choose a profile", "Select a profile before continuing.");
            return;
        }
        try {
            User currentProfile = socialNetworkService.findUserById(selected.getId()).orElse(null);
            if (currentProfile == null) {
                MessageAlert.showError("Profile unavailable", "This profile no longer exists.");
                refreshProfilesSafely();
                return;
            }
            socialNetworkService.removeObserver(this);
            onProfileSelected.accept(currentProfile);
        } catch (RepositoryException | ValidationException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not open profile", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Profile not found", exception.getMessage());
        }
    }

    @FXML
    private void handleCreateProfile() {
        if (socialNetworkService == null) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/user-dialog.fxml"));
            Parent root = loader.load();
            UserDialogController controller = loader.getController();
            controller.setSocialNetworkService(socialNetworkService);
            controller.setUser(null);

            Stage dialog = new Stage();
            dialog.initOwner(profilesList.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("Create profile");
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();
            refreshProfilesSafely();
        } catch (IOException exception) {
            MessageAlert.showError("Could not open profile editor", exception.getMessage());
        }
    }

    private void refreshProfiles() {
        if (socialNetworkService == null) {
            return;
        }
        List<User> loaded = new ArrayList<User>(socialNetworkService.getAllUsers());
        loaded.sort(Comparator.comparing(User::getId));
        profiles.setAll(loaded);
        profileCountLabel.setText(loaded.size() + (loaded.size() == 1 ? " profile available" : " profiles available"));
        emptyStateLabel.setText(loaded.isEmpty()
                ? "Create a profile to enter the social network."
                : "Choose who you want to continue as. No username or password is required.");
        continueButton.setDisable(profilesList.getSelectionModel().getSelectedItem() == null);
    }

    private void refreshProfilesSafely() {
        try {
            Long selectedId = profilesList.getSelectionModel().getSelectedItem() == null
                    ? null : profilesList.getSelectionModel().getSelectedItem().getId();
            refreshProfiles();
            if (selectedId != null) {
                profiles.stream()
                        .filter(user -> user.getId().equals(selectedId))
                        .findFirst()
                        .ifPresent(user -> profilesList.getSelectionModel().select(user));
            }
        } catch (RepositoryException | ValidationException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not load profiles", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Profile not found", exception.getMessage());
        }
    }
}
