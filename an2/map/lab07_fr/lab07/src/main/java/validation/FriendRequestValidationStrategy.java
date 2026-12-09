package validation;

import domain.model.FriendRequest;
import exception.EntityNotFoundException;
import exception.ValidationException;
import repository.UserRepository;

/** Validates the participants and mandatory fields of a friendship request. */
public final class FriendRequestValidationStrategy implements ValidationStrategy<FriendRequest> {
    private final UserRepository userRepository;

    /**
     * Creates a request validator.
     *
     * @param userRepository repository used to verify both participants
     */
    public FriendRequestValidationStrategy(UserRepository userRepository) {
        if (userRepository == null) {
            throw new IllegalArgumentException("User repository is required.");
        }
        this.userRepository = userRepository;
    }

    /**
     * Verifies that a request contains two distinct existing users.
     *
     * @param request request to validate
     * @throws ValidationException when the request is null or invalid
     * @throws EntityNotFoundException when either participant does not exist
     */
    @Override
    public void validate(FriendRequest request) {
        if (request == null) {
            throw new ValidationException("Friendship request cannot be null.");
        }
        if (request.getSenderId() == request.getRecipientId()) {
            throw new ValidationException("A user cannot send a friendship request to themselves.");
        }
        if (!userRepository.findById(request.getSenderId()).isPresent()) {
            throw new EntityNotFoundException("The sender of the friendship request does not exist.");
        }
        if (!userRepository.findById(request.getRecipientId()).isPresent()) {
            throw new EntityNotFoundException("The recipient of the friendship request does not exist.");
        }
    }
}
