package domain.model;

import java.time.LocalDateTime;

/** Represents a directed invitation from one user to another. */
public final class FriendRequest extends Entity<Long> {
    private static final long serialVersionUID = 1L;

    private final long senderId;
    private final long recipientId;
    private final FriendRequestStatus status;
    private final LocalDateTime createdAt;

    /**
     * Creates a friendship request.
     *
     * @param id generated request ID, or null before a repository assigns it
     * @param senderId ID of the user who sent the request
     * @param recipientId ID of the intended recipient
     * @param status current request status
     * @param createdAt request creation date and time
     * @throws IllegalArgumentException when IDs, status or date are invalid
     */
    public FriendRequest(Long id, long senderId, long recipientId,
                           FriendRequestStatus status, LocalDateTime createdAt) {
        if (senderId <= 0 || recipientId <= 0) {
            throw new IllegalArgumentException("User IDs in a request must be positive.");
        }
        if (senderId == recipientId) {
            throw new IllegalArgumentException("A user cannot send a friendship request to themselves.");
        }
        if (status == null || createdAt == null) {
            throw new IllegalArgumentException("Request status and date are required.");
        }
        if (id != null && id.longValue() <= 0) {
            throw new IllegalArgumentException("Request ID must be positive.");
        }
        this.id = id;
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.status = status;
        this.createdAt = createdAt;
    }

    /** Creates a new pending request with the current timestamp. */
    public FriendRequest(long senderId, long recipientId) {
        this(null, senderId, recipientId, FriendRequestStatus.PENDING, LocalDateTime.now().withNano(0));
    }

    /** @return ID of the sender */
    public long getSenderId() {
        return senderId;
    }

    /** @return ID of the recipient */
    public long getRecipientId() {
        return recipientId;
    }

    /** @return current request status */
    public FriendRequestStatus getStatus() {
        return status;
    }

    /** @return request creation date and time */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Creates a copy with a new status while preserving the request identity and details.
     *
     * @param newStatus status to assign
     * @return updated request
     */
    public FriendRequest withStatus(FriendRequestStatus newStatus) {
        return new FriendRequest(getId(), senderId, recipientId, newStatus, createdAt);
    }

    @Override
    public String toString() {
        return "FriendRequest{id=" + getId() + ", from=" + senderId + ", to=" + recipientId
                + ", status=" + status + ", createdAt=" + createdAt + '}';
    }
}
