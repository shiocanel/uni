package repository;

import domain.model.FriendRequest;

import java.util.List;
import java.util.stream.Collectors;

/** Repository contract for persisted friendship invitations. */
public interface FriendRequestRepository extends Repository<Long, FriendRequest> {
    /**
     * Returns all requests received by a user, regardless of their final status.
     *
     * @param userId recipient ID
     * @return incoming requests ordered newest first
     */
    default List<FriendRequest> findIncomingFor(long userId) {
        return findAll().stream()
                .filter(request -> request.getRecipientId() == userId)
                .sorted((first, second) -> {
                    int byDate = second.getCreatedAt().compareTo(first.getCreatedAt());
                    return byDate != 0 ? byDate : Long.compare(second.getId(), first.getId());
                })
                .collect(Collectors.toList());
    }

    /**
     * Deletes requests sent or received by a user.
     *
     * @param userId user whose requests must be removed
     */
    default void deleteByUserId(long userId) {
        findAll().stream()
                .filter(request -> request.getSenderId() == userId || request.getRecipientId() == userId)
                .map(FriendRequest::getId)
                .collect(Collectors.toList())
                .forEach(this::deleteById);
    }
}
