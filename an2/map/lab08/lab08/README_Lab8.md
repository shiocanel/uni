# MAP - Laboratory 8: Reports

This patch integrates Laboratory 8 into the Laboratory 7 JavaFX social-network project.
It preserves the existing domain, repositories, JDBC implementations, pagination, request
workflow and observer-based UI refresh.

## What was added

- `service.RaportService`, created in `StartApplication` and injected into the main controller.
- Typed report records in `service.report` (`HistoryEntry`, `UserStat`, `FriendSuggestion`,
  `RequestStatusStat`, `MonthlyFriendshipStat`) and the `HistoryEventType` enum.
- A Reports menu in the main window and a separate `reports-view.fxml` window with four tabs.
- Four on-demand reports:
  - **R1 - History:** friendships and requests sent/received by the selected user, between
    inclusive dates, sorted chronologically.
  - **R2 - Top N:** users across the network, ordered by friend count descending and by full
    name ascending for ties. Users with zero friends are included when the selected N requires it.
  - **R3 - Suggestions:** friends-of-friends excluding the current user and existing direct
    friends, ordered by mutual-friend count descending.
  - **R4 - Statistics:** request counts for every status and monthly new-friendship counts,
    scoped to the currently selected user. Statuses with zero requests are still returned.
- Four Mockito/JUnit tests for self-request, duplicate pending request, acceptance and rejection.
- `FriendRequestService.getAllRequests()` so the report service can calculate history/statistics
  through the service layer without accessing repositories from the GUI.

## Stream API and database access

R1-R4 are calculated using streams and collectors. The report calculations do not use imperative
loops or `forEach` to mutate an external result list. R2 and R3 load all friendships once per report
and build a symmetric `user ID -> set of friend IDs` graph using `Collectors.groupingBy`.
This avoids issuing one database query for every user.

No database table is added or changed. The reports use the existing `users`, `friendships` and
`friend_requests` data from Laboratory 7.

## Applying the patch

1. Extract the ZIP into the existing Laboratory 7 project root (the directory containing
   `build.gradle.kts` and `settings.gradle.kts`) and allow the new files to merge.
2. Keep the existing Gradle wrapper files (`gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`)
   and your local `src/main/resources/config.properties`. The uploaded source export contained Java
   files only, so the existing profile-selection and user-dialog FXML files are intentionally not
   replaced.
3. Replace/merge `build.gradle.kts` with the supplied version, or copy its JUnit and Mockito
   `testImplementation` entries into your current build file if it contains other project-specific
   settings. It uses Java 21, JavaFX 21, PostgreSQL JDBC 42.7.7, JUnit 5 and Mockito 5.
4. In IntelliJ, reload the Gradle project and make sure the Gradle project root is the renamed
   project directory (for example `D:\Downloads\lab07_fr\lab07`).

## Run and test on Windows

```powershell
.\gradlew.bat clean test
.\gradlew.bat run
```

The tests use Mockito mocks only; they do not connect to PostgreSQL. The application still uses the
repository type and database connection configured in the existing `config.properties` file.

## GUI use

Open a profile as in Laboratory 7. In the main window, choose **Reports -> Open reports**.
The report window contains one tab per report. Each report is calculated only after pressing its
Generate button. R1 requires both dates and rejects a start date later than the end date. Empty
reports are reported using `MessageAlert` rather than an uncaught exception.

For demonstration, select (1) a profile with no friends, (2) a profile with friends and request
activity, and (3) a date range with no activity. Run the tests with `clean test` before the
presentation.
