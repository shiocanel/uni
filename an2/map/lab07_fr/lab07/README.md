SOCIAL NETWORK - LAB 7

DESCRIPTION

This project continues the Lab 6 social network application. The console interface has been replaced by a JavaFX GUI. The existing domain, validation, repository, JDBC, service and paging layers are retained. The new GUI follows MVC and uses an Observer pattern so that tables are refreshed after successful service operations.

FEATURES

1. Start with a profile-selection screen. Choose an existing user to enter the application; no username or password is requested. This is a classroom profile simulation, not real authentication.
2. Create the first profile directly from the profile-selection screen when the repository contains no users.
3. Display users in a JavaFX TableView.
4. Navigate database-backed users by page, with the configured page size and a "Page x of y" indicator.
5. Add, edit and delete users. Deletion requires confirmation.
6. Select a user in the users table as the current user. The profile chosen on the initial screen is selected automatically; the table selection can be changed to simulate switching the active user. The Switch profile button returns to the initial selection screen.
7. Display that user's friends. DATABASE storage uses the Lab 6 SQL paging; FILE and MEMORY keep the unpaged behaviour.
8. Send a simulated friendship invitation to another user.
9. Display incoming friendship requests for the selected user.
10. Accept or reject a pending request. Only the recipient can answer, and only once.
11. Create the Friendship record only after a request is approved.
12. Persist request statuses PENDING, APPROVED and REJECTED.

PROJECT STRUCTURE

domain.model contains the existing entities and the new FriendRequest / FriendRequestStatus model.
validation contains validators for users, friendships and friendship requests.
repository contains generic repository contracts, paging contracts and the request repository contract.
repository.memory contains in-memory repositories.
repository.file contains file-backed repositories, including friendship requests.
repository.database contains PostgreSQL JDBC repositories, including FriendRequestDbRepository.
service contains SocialNetworkService and FriendRequestService. Both are Observable.
utils.observer contains the Observer/Observable contracts.
ui.controller contains JavaFX controllers. They call services only and contain no SQL.
ui contains MessageAlert.
app.StartApplication is the JavaFX entry point. It delegates construction of the application services to service.ServiceFactory, opens the profile-selection view first, then injects services into the FXML controllers through setters. ui.controller.ProfileSelectionController handles the password-free profile selection.
src/main/resources/ui contains FXML views and CSS.
sql/03_create_friend_requests.sql creates the Lab 7 database table and indexes.

MVC AND OBSERVER

StartApplication creates RepositoryFactory and asks ServiceFactory to build the repositories, validators and application services. It first loads profile-selection.fxml and injects SocialNetworkService into ProfileSelectionController. After a profile is selected, it loads main-view.fxml and injects the services into MainController through setters. UserDialogController receives SocialNetworkService through its setter.
MainController, ProfileSelectionController and UserDialogController implement Observer. SocialNetworkService publishes notifications after user/friendship changes; FriendRequestService publishes notifications after request changes. The main controller reloads its ObservableList instances after notifications.

Controllers never create JDBC connections or execute SQL. Database access remains in repository.database.

FRIENDSHIP REQUEST RULES

- The sender and recipient must both exist.
- A user cannot send a request to themselves.
- A request cannot be sent when the users are already friends.
- A new request is rejected if a PENDING request exists between the same two users in either direction.
- Only the recipient (to_id) can accept or reject a request.
- A request can be answered only while its status is PENDING.
- APPROVED creates an undirected Friendship. REJECTED does not create a Friendship.
- The database table uses generated IDs and ON DELETE CASCADE for both user foreign keys.

The SQL script also creates a partial unique index for pending requests between an unordered pair. This is an additional database-level guard against duplicate pending invitations.

DATABASE SETUP

1. Keep the Lab 6 database and tables (socialnetwork, users, friendships).
2. Connect pgAdmin or IntelliJ Database to socialnetwork.
3. Run sql/03_create_friend_requests.sql once while connected to socialnetwork.
4. Copy src/main/resources/config.example.properties to src/main/resources/config.properties.
5. Set db.user and db.password to your local PostgreSQL credentials. Do not commit config.properties.
6. Keep repository.type=DATABASE and configure paging.page-size.

For FILE mode, set repository.type=FILE and ensure file.users, file.friendships and file.friend-requests paths are configured.
For MEMORY mode, set repository.type=MEMORY. Data is kept only while the application runs.

JAVA / GRADLE SETUP

- Use JDK 17 or newer. The project sets Java 17 source and target compatibility.
- The Gradle build uses org.openjfx.javafxplugin 0.1.0 and JavaFX 21.0.2 with javafx.controls and javafx.fxml.
- PostgreSQL JDBC remains org.postgresql:postgresql:42.7.7.
- Open the folder containing settings.gradle.kts and build.gradle.kts as a Gradle project in IntelliJ IDEA, then reload Gradle.
- Run app.StartApplication or the Gradle application run task.
- The uploaded Lab 6 source export did not include its Gradle wrapper binaries. To use `gradlew.bat` from the terminal, copy `gradlew`, `gradlew.bat` and `gradle/wrapper/` from your working Lab 6 project into this project root. Alternatively, use the Gradle tasks through IntelliJ IDEA.

USER INTERFACE

At startup, the profile-selection screen lists existing users. Choose one and press Continue to enter the application. No username or password is used. If the database is empty, Create profile opens the user editor so the first profile can be registered. The initial selection screen is a simulation of choosing an application identity; it is not a security or authentication mechanism.

The left table is the user list. Selecting a row sets the current user. Add and Edit open a separate FXML dialog; Edit receives the selected User, while Add receives null. Delete asks for confirmation.

The Friends tab shows friends for the selected user. In DATABASE mode, use Previous / Next. In FILE and MEMORY mode, the complete list is shown as in Lab 6.

The Friend requests tab lets the selected user send a request to another user. To simulate the invited user, select the recipient in the users table. Their inbox then displays the incoming request. Select a PENDING request and press Accept or Reject. After acceptance, the sender and recipient see each other in their friend lists. The status remains visible in the inbox.

ERROR HANDLING

ValidationException, RepositoryException, EntityNotFoundException and IllegalArgumentException are shown through MessageAlert. The GUI does not print stack traces and the controllers do not catch generic Exception.

DEMONSTRATION CHECKLIST

1. Start the application in DATABASE mode and display users.
2. Navigate between user pages and verify "Page x of y".
3. Add and edit a user; verify the table refreshes and the total page count changes when needed.
4. Delete a user and confirm the operation; verify users, friendships and requests are removed consistently.
5. Select user A and send a request to user B. Verify no friendship exists yet.
6. Select user B, accept the request and verify the status is APPROVED and the friendship appears in both users' friend lists.
7. Send another request and reject it. Verify REJECTED and no friendship.
8. Attempt a duplicate PENDING request in the opposite direction. It must be refused.
9. Try to respond as the sender or respond a second time. Both must be refused.
10. Verify the request rows and statuses in pgAdmin.
11. Select a user with no incoming requests and no friends.

NOTES

The uploaded Lab 6 export contained the Java sources but not the original Gradle wrapper, local config.properties, Lab 5/6 SQL scripts or the local PostgreSQL database. This Lab 7 project therefore includes a Gradle Kotlin build file, an example configuration file and the incremental SQL script for friend_requests. Keep the existing Lab 5/6 SQL scripts and run them before the new Lab 7 script.
