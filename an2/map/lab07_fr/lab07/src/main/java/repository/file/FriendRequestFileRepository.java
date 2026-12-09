package repository.file;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import repository.FriendRequestRepository;
import validation.ValidationStrategy;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;

/** File-backed repository for friendship requests. */
public final class FriendRequestFileRepository
        extends AbstractFileRepository<Long, FriendRequest> implements FriendRequestRepository {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /**
     * Creates a file repository and loads existing requests.
     *
     * @param file path to the request file
     * @param validator request validation strategy
     */
    public FriendRequestFileRepository(Path file, ValidationStrategy<FriendRequest> validator) {
        super(file, validator);
        loadExistingData();
    }

    /**
     * Assigns an ID and persists a new request.
     *
     * @param request request to save
     * @return saved request
     */
    @Override
    public FriendRequest save(FriendRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Friendship request cannot be null.");
        }
        if (request.getId() == null) {
            long nextId = findAll().stream()
                    .map(FriendRequest::getId)
                    .max(Comparator.naturalOrder())
                    .orElse(0L) + 1L;
            request.setId(nextId);
        }
        return super.save(request);
    }

    /**
     * Parses one persisted request line.
     *
     * @param line serialized request line
     * @return parsed request entity
     * @throws IllegalArgumentException when the line has an invalid format or value
     */
    @Override
    protected FriendRequest extractEntity(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 5) {
            throw new IllegalArgumentException("Expected format: id;senderId;recipientId;status;date.");
        }
        return new FriendRequest(
                Long.parseLong(fields[0].trim()),
                Long.parseLong(fields[1].trim()),
                Long.parseLong(fields[2].trim()),
                FriendRequestStatus.valueOf(fields[3].trim()),
                LocalDateTime.parse(fields[4].trim(), DATE_FORMAT));
    }

    /**
     * Serializes a request into the semicolon-separated file format.
     *
     * @param request request to serialize
     * @return serialized request line
     */
    @Override
    protected String createEntityAsString(FriendRequest request) {
        return request.getId() + ";" + request.getSenderId() + ";" + request.getRecipientId() + ";"
                + request.getStatus().name() + ";" + request.getCreatedAt().format(DATE_FORMAT);
    }
}
