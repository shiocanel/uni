package ui.controller;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import domain.model.Community;
import domain.model.Friendship;
import domain.model.User;
import exception.EntityNotFoundException;
import exception.RepositoryException;
import exception.ValidationException;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;
import service.FriendRequestService;
import service.RaportService;
import service.SocialNetworkService;
import ui.MessageAlert;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.Observable;
import utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Main JavaFX controller for users, friends and incoming friendship requests. */
public final class MainController implements Observer {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Long> userIdColumn;
    @FXML private TableColumn<User, String> userFirstNameColumn;
    @FXML private TableColumn<User, String> userLastNameColumn;
    @FXML private TableColumn<User, String> userEmailColumn;
    @FXML private TableColumn<User, String> userBirthDateColumn;

    @FXML private TableView<User> friendsTable;
    @FXML private TableColumn<User, Long> friendIdColumn;
    @FXML private TableColumn<User, String> friendNameColumn;
    @FXML private TableColumn<User, String> friendEmailColumn;

    @FXML private TableView<FriendRequest> requestsTable;
    @FXML private TableColumn<FriendRequest, Long> requestIdColumn;
    @FXML private TableColumn<FriendRequest, String> requestSenderColumn;
    @FXML private TableColumn<FriendRequest, String> requestDateColumn;
    @FXML private TableColumn<FriendRequest, String> requestStatusColumn;

    @FXML private Label currentUserLabel;
    @FXML private Label usersPageLabel;
    @FXML private Label friendsPageLabel;
    @FXML private Label friendsCountLabel;
    @FXML private Label requestsCountLabel;
    @FXML private Button previousUsersButton;
    @FXML private Button nextUsersButton;
    @FXML private Button previousFriendsButton;
    @FXML private Button nextFriendsButton;
    @FXML private Button editUserButton;
    @FXML private Button deleteUserButton;
    @FXML private Button sendRequestButton;
    @FXML private Button approveRequestButton;
    @FXML private Button rejectRequestButton;
    @FXML private Button removeFriendshipButton;
    @FXML private Button switchProfileButton;
    @FXML private ComboBox<User> recipientComboBox;

    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<FriendRequest> incomingRequests = FXCollections.observableArrayList();

    private SocialNetworkService socialNetworkService;
    private FriendRequestService friendRequestService;
    private RaportService raportService;
    private int pageSize;
    private boolean databasePaging;
    private int usersPageNumber;
    private int friendsPageNumber;
    private boolean refreshingUsers;
    private Runnable onSwitchProfile;

    @FXML
    private void initialize() {
        configureTables();
        usersTable.setItems(users);
        friendsTable.setItems(friends);
        requestsTable.setItems(incomingRequests);

        usersTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldUser, selectedUser) -> {
                    if (!refreshingUsers) {
                        friendsPageNumber = 0;
                        refreshCurrentUserArea();
                    }
                });

        requestsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldRequest, selectedRequest) -> updateRequestActionButtons());
        friendsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldFriend, selectedFriend) -> updateRemoveFriendshipButton());
        recipientComboBox.setConverter(new StringConverter<User>() {
            @Override
            public String toString(User user) {
                return user == null ? "" : user.getFullName() + " (ID " + user.getId() + ")";
            }

            @Override
            public User fromString(String value) {
                return null;
            }
        });

        usersTable.setPlaceholder(new Label("No users have been registered."));
        friendsTable.setPlaceholder(new Label("Select a user to see their friends."));
        requestsTable.setPlaceholder(new Label("No incoming requests."));
        updateRequestActionButtons();
    }

    /** Injects the Lab 5/6 social-network service. */
    public void setSocialNetworkService(SocialNetworkService service) {
        if (service == null) {
            throw new IllegalArgumentException("Social-network service is required.");
        }
        if (this.socialNetworkService != null) {
            this.socialNetworkService.removeObserver(this);
        }
        this.socialNetworkService = service;
        this.socialNetworkService.addObserver(this);
        refreshAll();
    }

    /** Injects the friendship-request service. */
    public void setFriendRequestService(FriendRequestService service) {
        if (service == null) {
            throw new IllegalArgumentException("Friendship-request service is required.");
        }
        if (this.friendRequestService != null) {
            this.friendRequestService.removeObserver(this);
        }
        this.friendRequestService = service;
        this.friendRequestService.addObserver(this);
        refreshAll();
    }

    /** Injects the service responsible for the four Lab 8 reports. */
    public void setRaportService(RaportService service) {
        if (service == null) {
            throw new IllegalArgumentException("Report service is required.");
        }
        this.raportService = service;
    }

    /**
     * Opens the reports window for the profile currently selected in the users table.
     *
     * @param owner window that owns the reports window
     */
    public void openReportsWindow(Window owner) {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        if (currentUser == null) {
            MessageAlert.showInformation("Reports", "Select a user before opening the reports.");
            return;
        }
        if (raportService == null) {
            MessageAlert.showError("Reports unavailable", "The report service has not been initialized.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/reports-view.fxml"));
            Parent root = loader.load();
            ReportsController controller = loader.getController();
            controller.setDependencies(raportService, currentUser);

            Stage reportsStage = new Stage();
            if (owner != null) {
                reportsStage.initOwner(owner);
            }
            reportsStage.initModality(Modality.NONE);
            reportsStage.setTitle("Social Network - Reports for " + currentUser.getFullName());
            reportsStage.setMinWidth(980);
            reportsStage.setMinHeight(680);
            Scene scene = new Scene(root, 1120, 760);
            java.net.URL stylesheet = getClass().getResource("/ui/styles.css");
            if (stylesheet != null) {
                scene.getStylesheets().add(stylesheet.toExternalForm());
            }
            reportsStage.setScene(scene);
            reportsStage.show();
        } catch (IOException exception) {
            MessageAlert.showError("Could not open reports", exception.getMessage());
        } catch (RepositoryException | ValidationException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not initialize reports", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Selected user not found", exception.getMessage());
        }
    }

    /**
     * Sets the action used to return to the profile-selection screen.
     *
     * @param action callback invoked when the user chooses to switch profiles
     */
    public void setOnSwitchProfile(Runnable action) {
        if (action == null) {
            throw new IllegalArgumentException("Profile-switch action is required.");
        }
        this.onSwitchProfile = action;
    }

    /**
     * Selects the profile chosen on the initial screen in the users table.
     * The selected table row remains the active user, as required by the laboratory.
     *
     * @param user profile selected before opening the main window
     */
    public void setInitialUser(User user) {
        if (user == null || socialNetworkService == null) {
            throw new IllegalArgumentException("An initial profile and social-network service are required.");
        }
        List<User> allUsers = socialNetworkService.getAllUsers();
        int userIndex = IntStream.range(0, allUsers.size())
                .filter(index -> allUsers.get(index).getId().equals(user.getId()))
                .findFirst()
                .orElse(-1);
        if (userIndex < 0) {
            throw new EntityNotFoundException("The selected profile no longer exists.");
        }
        if (databasePaging && pageSize > 0) {
            usersPageNumber = userIndex / pageSize;
        }
        refreshUsers();
        int selectedIndex = findUserIndex(user.getId());
        if (selectedIndex >= 0) {
            usersTable.getSelectionModel().select(selectedIndex);
            usersTable.scrollTo(selectedIndex);
        }
    }

    @FXML
    private void handleSwitchProfile() {
        if (onSwitchProfile != null) {
            socialNetworkService.removeObserver(this);
            friendRequestService.removeObserver(this);
            onSwitchProfile.run();
        }
    }

    /**
     * Sets whether SQL paging is available and the configured page size.
     *
     * @param databasePaging true when DATABASE storage is active
     * @param pageSize configured page size for DATABASE storage
     */
    public void setPagingConfiguration(boolean databasePaging, int pageSize) {
        this.databasePaging = databasePaging;
        this.pageSize = pageSize;
        usersPageNumber = 0;
        friendsPageNumber = 0;
        boolean showPaging = databasePaging;
        previousUsersButton.setVisible(showPaging);
        previousUsersButton.setManaged(showPaging);
        nextUsersButton.setVisible(showPaging);
        nextUsersButton.setManaged(showPaging);
        usersPageLabel.setVisible(showPaging);
        usersPageLabel.setManaged(showPaging);
        previousFriendsButton.setVisible(showPaging);
        previousFriendsButton.setManaged(showPaging);
        nextFriendsButton.setVisible(showPaging);
        nextFriendsButton.setManaged(showPaging);
        friendsPageLabel.setVisible(showPaging);
        friendsPageLabel.setManaged(showPaging);
        refreshAll();
    }

    /**
     * Schedules a refresh after either application service has changed its state.
     *
     * @param source observable service that published the change
     */
    @Override
    public void update(Observable source) {
        Platform.runLater(this::refreshAllSafely);
    }

    @FXML
    private void handleAddUser() {
        openUserDialog(null);
    }

    @FXML
    private void handleEditUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showInformation("Edit user", "Select a user from the table first.");
            return;
        }
        openUserDialog(selected);
    }

    @FXML
    private void handleDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showInformation("Delete user", "Select a user from the table first.");
            return;
        }
        boolean confirmed = MessageAlert.confirm("Delete user",
                "Delete " + selected.getFullName() + " and all their friendships and requests?");
        if (!confirmed) {
            return;
        }
        try {
            socialNetworkService.removeUser(selected.getId());
            friendRequestService.deleteRequestsForUser(selected.getId());
            MessageAlert.showInformation("User deleted", "The user and related data were deleted.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not delete user", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    /** Removes the selected friendship after user confirmation. */
    @FXML
    private void handleRemoveFriendship() {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        User selectedFriend = friendsTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || selectedFriend == null) {
            MessageAlert.showInformation("Remove friendship", "Select a friend first.");
            return;
        }
        if (!MessageAlert.confirm("Remove friendship", "Remove " + selectedFriend.getFullName()
                + " from " + currentUser.getFullName() + "'s friend list?")) {
            return;
        }
        try {
            socialNetworkService.removeFriendship(currentUser.getId(), selectedFriend.getId());
            MessageAlert.showInformation("Friendship removed", "The friendship was removed for both users.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not remove friendship", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Friendship not found", exception.getMessage());
        }
    }

    /** Displays the existing community analysis and friendship information. */
    @FXML
    private void handleNetworkReport() {
        try {
            List<Community> communities = socialNetworkService.getCommunities();
            List<Friendship> allFriendships = socialNetworkService.getAllFriendships();
            String communityText = communities.isEmpty() ? "No communities."
                    : java.util.stream.IntStream.range(0, communities.size())
                    .mapToObj(index -> {
                        Community community = communities.get(index);
                        String members = community.getMembers().stream()
                                .map(User::getFullName)
                                .collect(java.util.stream.Collectors.joining(", "));
                        return "Community " + (index + 1) + " | members: " + community.getSize()
                                + " | diameter: " + community.getDiameter() + " | " + members;
                    }).collect(java.util.stream.Collectors.joining("\n"));
            String friendshipsText = allFriendships.isEmpty() ? "No friendships."
                    : allFriendships.stream().map(friendship -> describeFriendship(friendship))
                    .collect(java.util.stream.Collectors.joining("\n"));
            String mostSociable = socialNetworkService.getMostSociableCommunity()
                    .map(community -> community.getMembers().stream().map(User::getFullName)
                            .collect(java.util.stream.Collectors.joining(", "))
                            + " (diameter " + community.getDiameter() + ")")
                    .orElse("No community available.");
            String report = "Users: " + socialNetworkService.getAllUsers().size()
                    + "\nFriendships: " + allFriendships.size()
                    + "\nCommunities: " + communities.size()
                    + "\n\nMost sociable community:\n" + mostSociable
                    + "\n\nCommunities:\n" + communityText
                    + "\n\nFriendships:\n" + friendshipsText;
            MessageAlert.showInformation("Network report", report);
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not load network report", exception.getMessage());
        }
    }

    @FXML
    private void handlePreviousUsersPage() {
        if (usersPageNumber > 0) {
            usersPageNumber--;
            refreshUsers();
            refreshCurrentUserArea();
        }
    }

    @FXML
    private void handleNextUsersPage() {
        usersPageNumber++;
        refreshUsers();
        refreshCurrentUserArea();
    }

    @FXML
    private void handlePreviousFriendsPage() {
        if (friendsPageNumber > 0) {
            friendsPageNumber--;
            refreshFriends();
        }
    }

    @FXML
    private void handleNextFriendsPage() {
        friendsPageNumber++;
        refreshFriends();
    }

    @FXML
    private void handleSendRequest() {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        User recipient = recipientComboBox.getSelectionModel().getSelectedItem();
        if (currentUser == null) {
            MessageAlert.showInformation("Friend request", "Select the sender in the users table first.");
            return;
        }
        if (recipient == null) {
            MessageAlert.showInformation("Friend request", "Select a recipient first.");
            return;
        }
        try {
            FriendRequest request = friendRequestService.sendRequest(
                    currentUser.getId(), recipient.getId());
            MessageAlert.showInformation("Request sent", "Friend request #" + request.getId()
                    + " was sent to " + recipient.getFullName() + ". Select that user to view the inbox.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not send request", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    @FXML
    private void handleApproveRequest() {
        respondToSelectedRequest(true);
    }

    @FXML
    private void handleRejectRequest() {
        respondToSelectedRequest(false);
    }

    private void respondToSelectedRequest(boolean approve) {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        FriendRequest selectedRequest = requestsTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || selectedRequest == null) {
            MessageAlert.showInformation("Friend request", "Select a request from the inbox first.");
            return;
        }
        try {
            FriendRequest result = approve
                    ? friendRequestService.approveRequest(selectedRequest.getId(), currentUser.getId())
                    : friendRequestService.rejectRequest(selectedRequest.getId(), currentUser.getId());
            MessageAlert.showInformation("Friend request updated",
                    "Request #" + result.getId() + " is now " + result.getStatus() + ".");
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not respond to request", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Request not found", exception.getMessage());
        }
    }

    private void configureTables() {
        userIdColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<Long>(data.getValue().getId()));
        userFirstNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getFirstName()));
        userLastNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getLastName()));
        userEmailColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getEmail()));
        userBirthDateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getBirthDate()));

        friendIdColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<Long>(data.getValue().getId()));
        friendNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getFullName()));
        friendEmailColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getEmail()));

        requestIdColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<Long>(data.getValue().getId()));
        requestSenderColumn.setCellValueFactory(data -> {
            Optional<User> sender = socialNetworkService == null
                    ? Optional.<User>empty()
                    : socialNetworkService.findUserById(data.getValue().getSenderId());
            return new ReadOnlyStringWrapper(sender.map(User::getFullName)
                    .orElse("Deleted user #" + data.getValue().getSenderId()));
        });
        requestDateColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getCreatedAt().format(DATE_FORMAT)));
        requestStatusColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getStatus().name()));
    }

    private void refreshAll() {
        if (socialNetworkService == null || friendRequestService == null) {
            return;
        }
        refreshUsers();
        refreshCurrentUserArea();
    }

    private void refreshAllSafely() {
        try {
            refreshAll();
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Refresh failed", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("Selected user no longer exists", exception.getMessage());
        }
    }

    private void refreshUsers() {
        if (socialNetworkService == null) {
            return;
        }
        Long previouslySelectedId = usersTable.getSelectionModel().getSelectedItem() == null
                ? null : usersTable.getSelectionModel().getSelectedItem().getId();
        List<User> pageUsers;
        if (databasePaging) {
            Page<User> page = socialNetworkService.getUsersOnPage(new Pageable(usersPageNumber, pageSize));
            long totalPages = page.getTotalNumberOfPages(pageSize);
            if (totalPages > 0 && usersPageNumber >= totalPages) {
                usersPageNumber = (int) totalPages - 1;
                page = socialNetworkService.getUsersOnPage(new Pageable(usersPageNumber, pageSize));
                totalPages = page.getTotalNumberOfPages(pageSize);
            }
            if (totalPages == 0) {
                usersPageNumber = 0;
            }
            pageUsers = page.getElementsOnPage();
            usersPageLabel.setText("Page " + (totalPages == 0 ? 0 : usersPageNumber + 1)
                    + " of " + totalPages + "  |  " + page.getTotalNumberOfElements() + " users");
            previousUsersButton.setDisable(usersPageNumber == 0 || totalPages == 0);
            nextUsersButton.setDisable(totalPages == 0 || usersPageNumber + 1 >= totalPages);
        } else {
            pageUsers = socialNetworkService.getAllUsers();
        }

        refreshingUsers = true;
        users.setAll(pageUsers);
        if (previouslySelectedId != null) {
            int selectedIndex = findUserIndex(previouslySelectedId);
            if (selectedIndex >= 0) {
                usersTable.getSelectionModel().select(selectedIndex);
            } else if (!users.isEmpty()) {
                usersTable.getSelectionModel().select(0);
            } else {
                usersTable.getSelectionModel().clearSelection();
            }
        } else if (!users.isEmpty()) {
            usersTable.getSelectionModel().select(0);
        } else {
            usersTable.getSelectionModel().clearSelection();
        }
        refreshingUsers = false;
    }

    private int findUserIndex(Long userId) {
        return IntStream.range(0, users.size())
                .filter(index -> users.get(index).getId().equals(userId))
                .findFirst()
                .orElse(-1);
    }

    private void refreshCurrentUserArea() {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        boolean hasCurrentUser = currentUser != null;
        editUserButton.setDisable(!hasCurrentUser);
        deleteUserButton.setDisable(!hasCurrentUser);
        sendRequestButton.setDisable(!hasCurrentUser);

        if (!hasCurrentUser) {
            currentUserLabel.setText("Logged in as: none - select a profile in the table");
            friends.clear();
            incomingRequests.clear();
            friendsCountLabel.setText("0 friends");
            requestsCountLabel.setText("0 incoming requests");
            recipientComboBox.getItems().clear();
            updateRequestActionButtons();
            updateRemoveFriendshipButton();
            return;
        }

        currentUserLabel.setText("Logged in as: " + currentUser.getFullName()
                + "  (ID " + currentUser.getId() + ")");
        friendsPageNumber = 0;
        refreshFriends();
        refreshIncomingRequests();
        refreshRecipientChoices(currentUser);
        updateRemoveFriendshipButton();
    }

    private void refreshFriends() {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || socialNetworkService == null) {
            friends.clear();
            return;
        }
        if (databasePaging) {
            Page<User> page = socialNetworkService.getFriendsOnPage(
                    currentUser.getId(), new Pageable(friendsPageNumber, pageSize));
            long totalPages = page.getTotalNumberOfPages(pageSize);
            if (totalPages > 0 && friendsPageNumber >= totalPages) {
                friendsPageNumber = (int) totalPages - 1;
                page = socialNetworkService.getFriendsOnPage(
                        currentUser.getId(), new Pageable(friendsPageNumber, pageSize));
                totalPages = page.getTotalNumberOfPages(pageSize);
            }
            if (totalPages == 0) {
                friendsPageNumber = 0;
            }
            friends.setAll(page.getElementsOnPage());
            friendsPageLabel.setText("Page " + (totalPages == 0 ? 0 : friendsPageNumber + 1)
                    + " of " + totalPages);
            previousFriendsButton.setDisable(friendsPageNumber == 0 || totalPages == 0);
            nextFriendsButton.setDisable(totalPages == 0 || friendsPageNumber + 1 >= totalPages);
            friendsCountLabel.setText(page.getTotalNumberOfElements() + " friends");
        } else {
            List<User> allFriends = socialNetworkService.getFriendsOfUser(currentUser.getId());
            friends.setAll(allFriends);
            friendsCountLabel.setText(allFriends.size() + " friends");
        }
    }

    private void refreshIncomingRequests() {
        User currentUser = usersTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || friendRequestService == null) {
            incomingRequests.clear();
            return;
        }
        List<FriendRequest> requests = friendRequestService.getIncomingRequests(currentUser.getId());
        incomingRequests.setAll(requests);
        requestsCountLabel.setText(requests.size() + " incoming requests");
        updateRequestActionButtons();
    }

    private void refreshRecipientChoices(User currentUser) {
        List<User> otherUsers = socialNetworkService.getAllUsers().stream()
                .filter(user -> !user.getId().equals(currentUser.getId()))
                .collect(java.util.stream.Collectors.toList());
        recipientComboBox.setItems(FXCollections.observableArrayList(otherUsers));
        if (!otherUsers.isEmpty()) {
            recipientComboBox.getSelectionModel().selectFirst();
        }
    }

    private void updateRemoveFriendshipButton() {
        if (removeFriendshipButton == null) {
            return;
        }
        removeFriendshipButton.setDisable(usersTable == null
                || usersTable.getSelectionModel().getSelectedItem() == null
                || friendsTable.getSelectionModel().getSelectedItem() == null);
    }

    private String describeFriendship(Friendship friendship) {
        User first = socialNetworkService.findUserById(friendship.getFirstUserId()).orElse(null);
        User second = socialNetworkService.findUserById(friendship.getSecondUserId()).orElse(null);
        String firstName = first == null ? "#" + friendship.getFirstUserId() : first.getFullName();
        String secondName = second == null ? "#" + friendship.getSecondUserId() : second.getFullName();
        return firstName + " <-> " + secondName;
    }

    private void updateRequestActionButtons() {
        FriendRequest selected = requestsTable == null
                ? null : requestsTable.getSelectionModel().getSelectedItem();
        boolean pending = selected != null && selected.getStatus() == FriendRequestStatus.PENDING;
        if (approveRequestButton != null) {
            approveRequestButton.setDisable(!pending);
        }
        if (rejectRequestButton != null) {
            rejectRequestButton.setDisable(!pending);
        }
    }

    private void openUserDialog(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/user-dialog.fxml"));
            Parent root = loader.load();
            UserDialogController controller = loader.getController();
            controller.setSocialNetworkService(socialNetworkService);
            controller.setUser(user);

            Stage dialog = new Stage();
            dialog.initOwner(usersTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle(user == null ? "Add user" : "Edit user");
            dialog.setResizable(false);
            dialog.setScene(new Scene(root));
            dialog.showAndWait();
            refreshAllSafely();
        } catch (IOException exception) {
            MessageAlert.showError("Could not open user editor", exception.getMessage());
        }
    }
}
