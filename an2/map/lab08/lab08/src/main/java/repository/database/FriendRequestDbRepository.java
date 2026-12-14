package repository.database;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import exception.RepositoryException;
import repository.FriendRequestRepository;
import validation.ValidationStrategy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** PostgreSQL JDBC repository for friendship requests. */
public final class FriendRequestDbRepository extends JdbcRepositorySupport
        implements FriendRequestRepository {
    private static final String SELECT_ALL =
            "SELECT id, from_id, to_id, status, \"date\" FROM friend_requests ORDER BY \"date\" DESC, id DESC";
    private static final String SELECT_BY_ID =
            "SELECT id, from_id, to_id, status, \"date\" FROM friend_requests WHERE id = ?";
    private static final String SELECT_INCOMING =
            "SELECT id, from_id, to_id, status, \"date\" FROM friend_requests " +
            "WHERE to_id = ? ORDER BY \"date\" DESC, id DESC";
    private static final String INSERT =
            "INSERT INTO friend_requests (from_id, to_id, status, \"date\") VALUES (?, ?, ?, ?) RETURNING id";
    private static final String UPDATE_PENDING =
            "UPDATE friend_requests SET status = ? WHERE id = ? AND status = 'PENDING' " +
            "RETURNING id, from_id, to_id, status, \"date\"";
    private static final String DELETE =
            "DELETE FROM friend_requests WHERE id = ? RETURNING id, from_id, to_id, status, \"date\"";
    private static final String DELETE_BY_USER =
            "DELETE FROM friend_requests WHERE from_id = ? OR to_id = ?";

    private final ValidationStrategy<FriendRequest> validator;

    /**
     * Creates the JDBC repository.
     *
     * @param validator request validation strategy
     * @param url PostgreSQL JDBC URL
     * @param user database username
     * @param password database password
     */
    public FriendRequestDbRepository(ValidationStrategy<FriendRequest> validator,
                                       String url, String user, String password) {
        super(url, user, password);
        if (validator == null) {
            throw new IllegalArgumentException("Friendship request validator is required.");
        }
        this.validator = validator;
    }

    /**
     * Loads all friendship requests ordered by creation date, newest first.
     *
     * @return all persisted requests
     * @throws RepositoryException when the SQL query fails
     */
    @Override
    public List<FriendRequest> findAll() {
        List<FriendRequest> requests = new ArrayList<FriendRequest>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                requests.add(readRequest(resultSet));
            }
            return requests;
        } catch (SQLException exception) {
            throw translate(exception, "load friendship requests");
        }
    }

    /**
     * Finds a request by its generated ID.
     *
     * @param id request ID
     * @return matching request, or an empty Optional
     * @throws IllegalArgumentException when id is null
     * @throws RepositoryException when the SQL query fails
     */
    @Override
    public Optional<FriendRequest> findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Friendship request ID cannot be null.");
        }
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(readRequest(resultSet))
                        : Optional.<FriendRequest>empty();
            }
        } catch (SQLException exception) {
            throw translate(exception, "find a friendship request");
        }
    }

    /**
     * Loads all requests addressed to the specified user.
     *
     * @param userId recipient ID
     * @return incoming requests ordered newest first
     * @throws IllegalArgumentException when userId is not positive
     * @throws RepositoryException when the SQL query fails
     */
    @Override
    public List<FriendRequest> findIncomingFor(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        List<FriendRequest> requests = new ArrayList<FriendRequest>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_INCOMING)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(readRequest(resultSet));
                }
            }
            return requests;
        } catch (SQLException exception) {
            throw translate(exception, "load incoming friendship requests");
        }
    }

    /**
     * Inserts a new request and reads its ID generated by PostgreSQL.
     *
     * @param request request to insert; its ID must be null
     * @return inserted request with its generated ID
     * @throws IllegalArgumentException when request is null or already has an ID
     * @throws RepositoryException when insertion fails
     */
    @Override
    public FriendRequest save(FriendRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Friendship request cannot be null.");
        }
        if (request.getId() != null) {
            throw new IllegalArgumentException("A new database request must not have an ID.");
        }
        validator.validate(request);
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setLong(1, request.getSenderId());
            statement.setLong(2, request.getRecipientId());
            statement.setString(3, request.getStatus().name());
            statement.setTimestamp(4, Timestamp.valueOf(request.getCreatedAt()));
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("PostgreSQL did not return the generated request ID.");
                }
                return new FriendRequest(resultSet.getLong(1), request.getSenderId(), request.getRecipientId(),
                        request.getStatus(), request.getCreatedAt());
            }
        } catch (SQLException exception) {
            throw translate(exception, "save a friendship request");
        }
    }

    /**
     * Changes a request from PENDING to a final status. The SQL condition makes the transition one-time.
     *
     * @param request request containing the final status and existing ID
     * @return updated request, or empty when it is no longer pending or does not exist
     * @throws IllegalArgumentException when request or its ID is null, or its status is not final
     * @throws RepositoryException when the SQL update fails
     */
    @Override
    public Optional<FriendRequest> update(FriendRequest request) {
        if (request == null || request.getId() == null) {
            throw new IllegalArgumentException("Friendship request and its ID cannot be null for update.");
        }
        validator.validate(request);
        if (request.getStatus() == FriendRequestStatus.PENDING) {
            throw new IllegalArgumentException("A request update must move it to a final status.");
        }
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_PENDING)) {
            statement.setString(1, request.getStatus().name());
            statement.setLong(2, request.getId());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(readRequest(resultSet))
                        : Optional.<FriendRequest>empty();
            }
        } catch (SQLException exception) {
            throw translate(exception, "update a friendship request");
        }
    }

    /**
     * Deletes a request by ID and returns the deleted row.
     *
     * @param id request ID
     * @return deleted request, or empty when it does not exist
     * @throws IllegalArgumentException when id is null
     * @throws RepositoryException when the SQL delete fails
     */
    @Override
    public Optional<FriendRequest> deleteById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Friendship request ID cannot be null.");
        }
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(readRequest(resultSet))
                        : Optional.<FriendRequest>empty();
            }
        } catch (SQLException exception) {
            throw translate(exception, "delete a friendship request");
        }
    }

    /**
     * Deletes requests sent or received by a user.
     *
     * @param userId user ID
     * @throws IllegalArgumentException when userId is not positive
     * @throws RepositoryException when the SQL delete fails
     */
    @Override
    public void deleteByUserId(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_BY_USER)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw translate(exception, "delete requests for a user");
        }
    }

    /**
     * Maps a database row to a request entity.
     *
     * @param resultSet current result-set row
     * @return mapped request
     * @throws SQLException when a column cannot be read
     */
    private FriendRequest readRequest(ResultSet resultSet) throws SQLException {
        return new FriendRequest(
                resultSet.getLong("id"),
                resultSet.getLong("from_id"),
                resultSet.getLong("to_id"),
                FriendRequestStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("date").toLocalDateTime());
    }
}
