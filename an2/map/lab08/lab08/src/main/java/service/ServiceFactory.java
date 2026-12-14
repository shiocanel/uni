package service;

import domain.model.FriendRequest;
import domain.model.Friendship;
import domain.model.User;
import exception.ValidationException;
import repository.FriendRequestRepository;
import repository.FriendshipRepository;
import repository.RepositoryFactory;
import repository.UserRepository;
import validation.FriendRequestValidationStrategy;
import validation.FriendshipValidationStrategy;
import validation.UserValidationStrategy;
import validation.ValidationStrategy;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Builds the application services and their repository dependencies from the configured repository factory.
 * This keeps dependency construction outside the JavaFX controllers and views.
 */
public final class ServiceFactory {
    private final RepositoryFactory repositoryFactory;

    /**
     * Creates a service factory.
     *
     * @param repositoryFactory factory used to obtain the configured repositories
     * @throws IllegalArgumentException when repositoryFactory is null
     */
    public ServiceFactory(RepositoryFactory repositoryFactory) {
        if (repositoryFactory == null) {
            throw new IllegalArgumentException("Repository factory is required.");
        }
        this.repositoryFactory = repositoryFactory;
    }

    /**
     * Creates both application services, sharing the user and friendship repositories where required.
     *
     * @return the social-network service and friendship-request service
     */
    public Services createServices() {
        ValidationStrategy<User> userValidator = createUserValidator();
        UserRepository userRepository = repositoryFactory.createUserRepository(userValidator);

        ValidationStrategy<Friendship> friendshipValidator =
                new FriendshipValidationStrategy(userRepository);
        FriendshipRepository friendshipRepository =
                repositoryFactory.createFriendshipRepository(friendshipValidator);

        SocialNetworkService socialNetworkService = new SocialNetworkService(
                userRepository, friendshipRepository, userValidator, friendshipValidator);

        ValidationStrategy<FriendRequest> requestValidator =
                new FriendRequestValidationStrategy(userRepository);
        FriendRequestRepository requestRepository =
                repositoryFactory.createFriendRequestRepository(requestValidator);
        FriendRequestService requestService =
                new FriendRequestService(requestRepository, socialNetworkService);

        return new Services(socialNetworkService, requestService);
    }

    /**
     * Composes the existing user validator with the rule that birth dates cannot be in the future.
     *
     * @return the complete user validation strategy
     */
    private ValidationStrategy<User> createUserValidator() {
        return new UserValidationStrategy().andThen(user -> {
            if (!user.getBirthDate().isEmpty()) {
                try {
                    LocalDate birthDate = LocalDate.parse(user.getBirthDate());
                    if (birthDate.isAfter(LocalDate.now())) {
                        throw new ValidationException("Birth date cannot be in the future.");
                    }
                } catch (DateTimeParseException exception) {
                    throw new ValidationException("Birth date is not a valid calendar date.");
                }
            }
        });
    }

    /** Immutable holder for the services created together by this factory. */
    public static final class Services {
        private final SocialNetworkService socialNetworkService;
        private final FriendRequestService friendRequestService;

        private Services(SocialNetworkService socialNetworkService,
                         FriendRequestService friendRequestService) {
            this.socialNetworkService = socialNetworkService;
            this.friendRequestService = friendRequestService;
        }

        /** @return the user, friendship and community service */
        public SocialNetworkService getSocialNetworkService() {
            return socialNetworkService;
        }

        /** @return the friendship-request service */
        public FriendRequestService getFriendRequestService() {
            return friendRequestService;
        }
    }
}
