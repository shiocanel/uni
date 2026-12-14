package repository.memory;

import domain.model.FriendRequest;
import repository.FriendRequestRepository;
import repository.InMemoryRepository;
import validation.ValidationStrategy;

import java.util.Comparator;

/** In-memory repository for friendship requests. */
public final class InMemoryFriendRequestRepository
        extends InMemoryRepository<Long, FriendRequest> implements FriendRequestRepository {

    /**
     * Creates the in-memory request repository.
     *
     * @param validator request validation strategy
     */
    public InMemoryFriendRequestRepository(ValidationStrategy<FriendRequest> validator) {
        super(validator);
    }

    /**
     * Assigns a local ID when a request is first stored.
     *
     * @param request request to save
     * @return stored request
     */
    @Override
    public synchronized FriendRequest save(FriendRequest request) {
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
}
