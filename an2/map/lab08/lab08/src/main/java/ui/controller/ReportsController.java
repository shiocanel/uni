package ui.controller;

import domain.model.User;
import exception.EntityNotFoundException;
import exception.RepositoryException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import service.RaportService;
import service.report.FriendSuggestion;
import service.report.HistoryEntry;
import service.report.HistoryEventType;
import service.report.MonthlyFriendshipStat;
import service.report.RequestStatusStat;
import service.report.UserStat;
import ui.MessageAlert;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** JavaFX controller for the four on-demand Lab 8 reports. */
public final class ReportsController {
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    @FXML private Label currentUserLabel;

    @FXML private DatePicker historyStartDatePicker;
    @FXML private DatePicker historyEndDatePicker;
    @FXML private TableView<HistoryEntry> historyTable;
    @FXML private TableColumn<HistoryEntry, String> historyDateColumn;
    @FXML private TableColumn<HistoryEntry, String> historyEventColumn;
    @FXML private TableColumn<HistoryEntry, String> historyOtherUserColumn;
    @FXML private TableColumn<HistoryEntry, String> historyStatusColumn;

    @FXML private Spinner<Integer> topUsersSpinner;
    @FXML private TableView<UserStat> topUsersTable;
    @FXML private TableColumn<UserStat, Long> topUserIdColumn;
    @FXML private TableColumn<UserStat, String> topUserNameColumn;
    @FXML private TableColumn<UserStat, Long> topUserFriendCountColumn;

    @FXML private TableView<FriendSuggestion> suggestionsTable;
    @FXML private TableColumn<FriendSuggestion, Long> suggestionUserIdColumn;
    @FXML private TableColumn<FriendSuggestion, String> suggestionNameColumn;
    @FXML private TableColumn<FriendSuggestion, Long> mutualFriendsColumn;

    @FXML private PieChart requestStatusChart;
    @FXML private BarChart<String, Number> monthlyFriendshipsChart;

    private final ObservableList<HistoryEntry> historyEntries = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topUsers = FXCollections.observableArrayList();
    private final ObservableList<FriendSuggestion> suggestions = FXCollections.observableArrayList();

    private RaportService raportService;
    private User currentUser;

    /** Configures table bindings and default values after FXML loading. */
    @FXML
    private void initialize() {
        configureTables();
        historyTable.setItems(historyEntries);
        topUsersTable.setItems(topUsers);
        suggestionsTable.setItems(suggestions);
        historyTable.setPlaceholder(new Label("Choose a period and generate the report."));
        topUsersTable.setPlaceholder(new Label("Generate the top users report."));
        suggestionsTable.setPlaceholder(new Label("Generate friendship suggestions."));
        topUsersSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, Integer.MAX_VALUE, 10));
        requestStatusChart.setTitle("Friend requests by status");
        requestStatusChart.setLabelsVisible(true);
        monthlyFriendshipsChart.setTitle("New friendships by month");
        monthlyFriendshipsChart.getXAxis().setLabel("Month");
        monthlyFriendshipsChart.getYAxis().setLabel("New friendships");
        monthlyFriendshipsChart.setLegendVisible(false);
    }

    /**
     * Supplies the report service and the profile for which the reports are displayed.
     *
     * @param service Lab 8 report service
     * @param user currently selected profile
     */
    public void setDependencies(RaportService service, User user) {
        if (service == null || user == null || user.getId() == null) {
            throw new IllegalArgumentException("A report service and a saved user profile are required.");
        }
        this.raportService = service;
        this.currentUser = user;
        currentUserLabel.setText("Reports for " + user.getFullName() + " (ID " + user.getId() + ")");
    }

    /** Generates the chronological history for the selected inclusive date period. */
    @FXML
    private void handleGenerateHistory() {
        LocalDate startDate = historyStartDatePicker.getValue();
        LocalDate endDate = historyEndDatePicker.getValue();
        if (startDate == null || endDate == null) {
            MessageAlert.showError("Invalid period", "Choose both the start date and the end date.");
            return;
        }
        if (startDate.isAfter(endDate)) {
            MessageAlert.showError("Invalid period", "The start date cannot be after the end date.");
            return;
        }
        try {
            List<HistoryEntry> report = raportService.getHistory(currentUser.getId(), startDate, endDate);
            historyEntries.setAll(report);
            if (report.isEmpty()) {
                MessageAlert.showInformation("No activity", "There are no friendships or requests in this period.");
            }
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not generate history", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    /** Generates the global top N users ordered by their number of friends. */
    @FXML
    private void handleGenerateTopUsers() {
        Integer count = topUsersSpinner.getValue();
        if (count == null || count <= 0) {
            MessageAlert.showError("Invalid N", "N must be a positive number.");
            return;
        }
        try {
            List<UserStat> report = raportService.getTopUsersByFriendCount(count);
            topUsers.setAll(report);
            if (report.isEmpty()) {
                MessageAlert.showInformation("No users", "There are no registered users to rank.");
            }
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not generate top users", exception.getMessage());
        }
    }

    /** Generates friends-of-friends suggestions for the selected profile. */
    @FXML
    private void handleGenerateSuggestions() {
        try {
            List<FriendSuggestion> report = raportService.getFriendSuggestions(currentUser.getId());
            suggestions.setAll(report);
            if (report.isEmpty()) {
                MessageAlert.showInformation("No suggestions",
                        "There are no friends-of-friends to suggest for this profile.");
            }
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not generate suggestions", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    /** Generates the request-status pie chart and monthly-friendship bar chart. */
    @FXML
    private void handleGenerateStatistics() {
        try {
            List<RequestStatusStat> requestStats =
                    raportService.getRequestStatusStatistics(currentUser.getId());
            List<MonthlyFriendshipStat> monthlyStats =
                    raportService.getMonthlyFriendshipStatistics(currentUser.getId());

            requestStatusChart.setData(FXCollections.observableArrayList(requestStats.stream()
                    .map(stat -> new PieChart.Data(
                            stat.status().name() + " (" + stat.requestCount() + ")", stat.requestCount()))
                    .collect(Collectors.toList())));

            XYChart.Series<String, Number> monthlySeries = new XYChart.Series<>();
            monthlySeries.setName("New friendships");
            monthlySeries.getData().setAll(monthlyStats.stream()
                    .map(stat -> new XYChart.Data<String, Number>(
                            stat.month().format(MONTH_FORMAT), stat.friendshipCount()))
                    .collect(Collectors.toList()));
            monthlyFriendshipsChart.getData().setAll(monthlySeries);

            long totalRequests = requestStats.stream().mapToLong(RequestStatusStat::requestCount).sum();
            long totalFriendships = monthlyStats.stream()
                    .mapToLong(MonthlyFriendshipStat::friendshipCount).sum();
            if (totalRequests == 0 && totalFriendships == 0) {
                MessageAlert.showInformation("No statistics", "This user has no friendship requests or friendships yet.");
            }
        } catch (RepositoryException | IllegalArgumentException exception) {
            MessageAlert.showError("Could not generate statistics", exception.getMessage());
        } catch (EntityNotFoundException exception) {
            MessageAlert.showError("User not found", exception.getMessage());
        }
    }

    /** Binds each table column to the corresponding record component. */
    private void configureTables() {
        historyDateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().date().format(DATE_TIME_FORMAT)));
        historyEventColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                describeEvent(data.getValue().eventType())));
        historyOtherUserColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().otherUser() == null
                        ? "Unknown user" : data.getValue().otherUser().getFullName()));
        historyStatusColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().requestStatus() == null ? "-" : data.getValue().requestStatus().name()));

        topUserIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Long>(data.getValue().user().getId()));
        topUserNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().user().getFullName()));
        topUserFriendCountColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Long>(data.getValue().friendCount()));

        suggestionUserIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Long>(data.getValue().user().getId()));
        suggestionNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().user().getFullName()));
        mutualFriendsColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Long>(data.getValue().mutualFriendCount()));
    }

    /** Converts an internal event type to the user-facing event label. */
    private String describeEvent(HistoryEventType eventType) {
        return switch (eventType) {
            case FRIENDSHIP_CREATED -> "Friendship created";
            case REQUEST_SENT -> "Request sent";
            case REQUEST_RECEIVED -> "Request received";
        };
    }
}
