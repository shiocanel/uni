package service;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import domain.model.User;
import exception.EntityNotFoundException;
import exception.RepositoryException;
import exception.ValidationException;
import repository.FriendRequestRepository;
import utils.observer.Observable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Application service that controls the lifecycle of friendship invitations. */
public final class FriendRequestService extends Observable {
    private final FriendRequestRepository requestRepository;
    private final SocialNetworkService socialNetworkService;

    /**
     * Creates the friendship-request service.
     *
     * @param requestRepository repository used to persist requests
     * @param socialNetworkService service used to verify users and create accepted friendships
     */
    public FriendRequestService(FriendRequestRepository requestRepository,
                                  SocialNetworkService socialNetworkService) {
        if (requestRepository == null || socialNetworkService == null) {
            throw new IllegalArgumentException("Request repository and social-network service are required.");
        }
        this.requestRepository = requestRepository;
        this.socialNetworkService = socialNetworkService;
    }

    /**
     * Sends a pending request from one existing user to another.
     *
     * @param senderId sender ID
     * @param recipientId recipient ID
     * @return saved request with its generated repository ID
     * @throws IllegalArgumentException when IDs are invalid
     * @throws ValidationException when self-inviting, already friends or a pending request already exists
     * @throws EntityNotFoundException when either user does not exist
     * @throws RepositoryException when persistence fails
     */
    public synchronized FriendRequest sendRequest(long senderId, long recipientId) {
        if (senderId <= 0 || recipientId <= 0) {
            throw new IllegalArgumentException("User IDs must be positive.");
        }
        if (senderId == recipientId) {
            throw new ValidationException("You cannot send a friend request to yourself.");
        }

        User sender = socialNetworkService.findUserById(senderId)
                .orElseThrow(() -> new EntityNotFoundException("The sender does not exist."));
        User recipient = socialNetworkService.findUserById(recipientId)
                .orElseThrow(() -> new EntityNotFoundException("The recipient does not exist."));

        if (socialNetworkService.areFriends(sender.getId(), recipient.getId())) {
            throw new ValidationException("The two users are already friends.");
        }

        boolean pendingRequestExists = requestRepository.findAll().stream()
                .anyMatch(request -> request.getStatus() == FriendRequestStatus.PENDING
                        && isSamePair(request, senderId, recipientId));
        if (pendingRequestExists) {
            throw new ValidationException("A PENDING request already exists between these users.");
        }

        FriendRequest saved = requestRepository.save(new FriendRequest(senderId, recipientId));
        notifyObservers();
        return saved;
    }

    /**
     * Returns all requests received by the specified user, including their final statuses.
     *
     * @param recipientId recipient ID
     * @return incoming requests, newest first
     * @throws IllegalArgumentException when recipientId is not positive
     * @throws EntityNotFoundException when the recipient does not exist
     */
    public List<FriendRequest> getIncomingRequests(long recipientId) {
        if (recipientId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        socialNetworkService.findUserById(recipientId)
                .orElseThrow(() -> new EntityNotFoundException("The selected user does not exist."));
        return Collections.unmodifiableList(requestRepository.findIncomingFor(recipientId));
    }

    /**
     * Returns every persisted friendship request for report calculations.
     *
     * @return all requests stored by the configured repository
     */
    public List<FriendRequest> getAllRequests() {
        return Collections.unmodifiableList(new ArrayList<FriendRequest>(requestRepository.findAll()));
    }

    /**
     * Approves a pending request. Only its recipient may approve it.
     * A friendship is created only after the request status has been accepted for update.
     *
     * @param requestId request ID
     * @param recipientId ID of the user responding to the request
     * @return updated request with APPROVED status
     * @throws IllegalArgumentException when an ID is invalid
     * @throws EntityNotFoundException when the request does not exist
     * @throws ValidationException when the responder is not the recipient or the request is no longer pending
     */
    public synchronized FriendRequest approveRequest(long requestId, long recipientId) {
        return respondToRequest(requestId, recipientId, FriendRequestStatus.APPROVED);
    }

    /**
     * Rejects a pending request. Only its recipient may reject it.
     *
     * @param requestId request ID
     * @param recipientId ID of the user responding to the request
     * @return updated request with REJECTED status
     * @throws IllegalArgumentException when an ID is invalid
     * @throws EntityNotFoundException when the request does not exist
     * @throws ValidationException when the responder is not the recipient or the request is no longer pending
     */
    public synchronized FriendRequest rejectRequest(long requestId, long recipientId) {
        return respondToRequest(requestId, recipientId, FriendRequestStatus.REJECTED);
    }

    /**
     * Removes all requests associated with a user after that user has been deleted.
     * DATABASE also has ON DELETE CASCADE; this method keeps FILE and MEMORY consistent.
     *
     * @param userId deleted user ID
     */
    public void deleteRequestsForUser(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        requestRepository.deleteByUserId(userId);
        notifyObservers();
    }

    private FriendRequest respondToRequest(long requestId, long recipientId,
                                             FriendRequestStatus finalStatus) {
        if (requestId <= 0 || recipientId <= 0) {
            throw new IllegalArgumentException("Request and recipient IDs must be positive.");
        }

        FriendRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("The friend request no longer exists."));

        if (request.getRecipientId() != recipientId) {
            throw new ValidationException("Only the recipient can respond to this request.");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ValidationException("This request has already been answered.");
        }

        boolean friendshipCreated = false;
        if (finalStatus == FriendRequestStatus.APPROVED) {
            socialNetworkService.addFriendship(request.getSenderId(), request.getRecipientId());
            friendshipCreated = true;
        }

        try {
            Optional<FriendRequest> updated = requestRepository.update(request.withStatus(finalStatus));
            if (!updated.isPresent()) {
                throw new ValidationException("The request is no longer PENDING and cannot be changed.");
            }
            notifyObservers();
            return updated.get();
        } catch (RepositoryException | ValidationException | EntityNotFoundException | IllegalArgumentException exception) {
            if (friendshipCreated) {
                socialNetworkService.removeFriendship(request.getSenderId(), request.getRecipientId());
            }
            throw exception;
        }
    }

    private boolean isSamePair(FriendRequest request, long firstId, long secondId) {
        return (request.getSenderId() == firstId && request.getRecipientId() == secondId)
                || (request.getSenderId() == secondId && request.getRecipientId() == firstId);
    }
}
