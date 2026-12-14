package app;

import domain.model.User;
import exception.RepositoryException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.BorderPane;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.RepositoryFactory;
import repository.RepositoryType;
import service.FriendRequestService;
import service.RaportService;
import service.ServiceFactory;
import service.ServiceFactory.Services;
import service.SocialNetworkService;
import ui.MessageAlert;
import ui.controller.MainController;
import ui.controller.ProfileSelectionController;

import java.io.IOException;

/** JavaFX application entry point. It creates services and controls profile-based entry. */
public final class StartApplication extends Application {
    private Stage primaryStage;
    private SocialNetworkService socialNetworkService;
    private FriendRequestService friendRequestService;
    private RaportService raportService;
    private boolean databasePaging;
    private int pageSize;

    /** Builds application services and opens the initial profile-selection view. */
    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        try {
            RepositoryFactory repositoryFactory = new RepositoryFactory();
            Services services = new ServiceFactory(repositoryFactory).createServices();
            socialNetworkService = services.getSocialNetworkService();
            friendRequestService = services.getFriendRequestService();
            raportService = new RaportService(socialNetworkService, friendRequestService);
            databasePaging = repositoryFactory.getRepositoryType() == RepositoryType.DATABASE;
            pageSize = repositoryFactory.getPageSize();
            showProfileSelection();
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Application could not start", exception.getMessage());
        }
    }

    /** Opens the initial screen where the user chooses an existing profile without credentials. */
    private void showProfileSelection() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/profile-selection.fxml"));
            Parent root = loader.load();
            ProfileSelectionController controller = loader.getController();
            controller.setDependencies(socialNetworkService, this::openMainWindow);

            Scene scene = new Scene(root, 760, 620);
            scene.getStylesheets().add(getClass().getResource("/ui/styles.css").toExternalForm());
            primaryStage.setTitle("Social Network - Choose profile");
            primaryStage.setMinWidth(680);
            primaryStage.setMinHeight(560);
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (IOException exception) {
            MessageAlert.showError("Could not load profile selection", exception.getMessage());
        }
    }

    /** Opens the main application for the selected profile. */
    private void openMainWindow(User selectedProfile) {
        if (selectedProfile == null) {
            MessageAlert.showError("Choose a profile", "A profile must be selected before entering the application.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/main-view.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();
            controller.setPagingConfiguration(databasePaging, pageSize);
            controller.setSocialNetworkService(socialNetworkService);
            controller.setFriendRequestService(friendRequestService);
            controller.setRaportService(raportService);
            controller.setOnSwitchProfile(this::showProfileSelection);
            controller.setInitialUser(selectedProfile);

            MenuItem openReportsItem = new MenuItem("Open reports");
            openReportsItem.setOnAction(event -> controller.openReportsWindow(primaryStage));
            Menu reportsMenu = new Menu("Reports");
            reportsMenu.getItems().add(openReportsItem);
            MenuBar menuBar = new MenuBar(reportsMenu);

            BorderPane applicationRoot = new BorderPane();
            applicationRoot.setTop(menuBar);
            applicationRoot.setCenter(root);

            Scene scene = new Scene(applicationRoot, 1320, 820);
            scene.getStylesheets().add(getClass().getResource("/ui/styles.css").toExternalForm());
            primaryStage.setTitle("Social Network - " + selectedProfile.getFullName());
            primaryStage.setMinWidth(1080);
            primaryStage.setMinHeight(700);
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (IOException exception) {
        System.err.println("MAIN FXML LOADING ERROR:");
        exception.printStackTrace();

        Throwable cause = exception.getCause();
        if (cause != null) {
            System.err.println("ROOT CAUSE:");
            cause.printStackTrace();
        }

        MessageAlert.showError(
                "Could not load the main interface",
                exception.toString()
        );
    } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not open the selected profile", exception.getMessage());
        }
    }

    /** Launches the JavaFX application. */
    public static void main(String[] args) {
        launch(args);
    }
}
