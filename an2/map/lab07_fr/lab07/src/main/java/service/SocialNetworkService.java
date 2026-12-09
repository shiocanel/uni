package service;

import domain.model.Community;
import domain.model.Friendship;
import domain.model.User;
import exception.EntityNotFoundException;
import exception.ValidationException;
import repository.FriendshipPagingRepository;
import repository.FriendshipRepository;
import repository.PagingRepository;
import repository.UserRepository;
import validation.ValidationStrategy;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.Observable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Application service for managing users, friendships and connected communities. */
public final class SocialNetworkService extends Observable {
    private final UserRepository userRepository;
    private final FriendshipRepository friendshipRepository;
    private final ValidationStrategy<User> userValidator;
    private final ValidationStrategy<Friendship> friendshipValidator;

    /** Functional interface matching the six-argument User constructor. */
    @FunctionalInterface
    private interface UserCreator {
        User create(String firstName, String lastName, String email, String birthDate, String description);
    }

    /**
     * Creates the service using repository interfaces, not concrete implementations.
     *
     * @param userRepository repository for users
     * @param friendshipRepository repository for friendships
     * @param userValidator user validation strategy
     * @param friendshipValidator friendship validation strategy
     */
    public SocialNetworkService(UserRepository userRepository,
                                FriendshipRepository friendshipRepository,
                                ValidationStrategy<User> userValidator,
                                ValidationStrategy<Friendship> friendshipValidator) {
        if (userRepository == null || friendshipRepository == null || userValidator == null || friendshipValidator == null) {
            throw new IllegalArgumentException("Repositories and validators are required.");
        }
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.userValidator = userValidator;
        this.friendshipValidator = friendshipValidator;
    }

    /**
     * Creates, validates and stores a new user with an automatically generated ID.
     *
     * @param firstName user's first name
     * @param lastName user's last name
     * @return the created user
     */
    public User addUser(String firstName, String lastName) {
        return addUser(firstName, lastName, "", "", "");
    }

    /**
     * Creates a user with contact and profile details.
     *
     * @param firstName user's first name
     * @param lastName user's last name
     * @param email user's email address, or an empty string
     * @param birthDate user's birth date in YYYY-MM-DD format, or an empty string
     * @param description short profile description
     * @return the created user
     */
    public User addUser(String firstName, String lastName, String email, String birthDate, String description) {
        UserCreator creator = User::new;
        User user = creator.create(firstName, lastName, email, birthDate, description);
        userValidator.validate(user);
        User saved = userRepository.save(user);
        notifyObservers();
        return saved;
    }

    /**
     * Updates an existing user's profile information.
     *
     * @param userId ID of the user to update
     * @param firstName updated first name
     * @param lastName updated last name
     * @param email updated email address, or an empty string
     * @param birthDate updated birth date in YYYY-MM-DD format, or an empty string
     * @param description updated profile description
     * @return the updated user
     * @throws EntityNotFoundException when the user does not exist
     * @throws ValidationException when the updated values are invalid
     */
    public User updateUser(long userId, String firstName, String lastName,
                           String email, String birthDate, String description) {
        requireUser(userId);
        User updatedUser = new User(userId, firstName, lastName, email, birthDate, description);
        userValidator.validate(updatedUser);
        User saved = userRepository.update(updatedUser)
                .orElseThrow(() -> new EntityNotFoundException("No user with ID " + userId + " exists."));
        notifyObservers();
        return saved;
    }

    /**
     * Finds a user by ID.
     *
     * @param userId ID to search for
     * @return an Optional containing the user when present
     */
    public Optional<User> findUserById(long userId) {
        return userRepository.findById(userId);
    }

    /**
     * Removes the user and all friendships associated with that user.
     *
     * @param userId ID of the user to remove
     * @throws EntityNotFoundException when no user has this ID
     */
    public void removeUser(long userId) {
        requireUser(userId);
        friendshipRepository.deleteByUserId(userId);
        Optional<User> deleted = userRepository.deleteById(userId);
        if (!deleted.isPresent()) {
            throw new EntityNotFoundException("No user with ID " + userId + " exists.");
        }
        notifyObservers();
    }

    /**
     * Finds a user by first name, last name or complete name, ignoring letter case.
     * A complete-name match has priority over first-name and last-name matches.
     *
     * @param name first name, last name or complete name to search for
     * @return the unique matching user
     * @throws EntityNotFoundException when no user matches
     * @throws ValidationException when the name is blank or ambiguous
     */
    public User findUserByName(String name) {
        String soughtName = normalizeName(name);
        if (soughtName.isEmpty()) {
            throw new ValidationException("Name cannot be blank.");
        }

        List<User> users = userRepository.findAll();
        User fullNameMatch = resolveMatches(users.stream()
                .filter(user -> soughtName.equalsIgnoreCase(normalizeName(user.getFullName())))
                .collect(Collectors.toList()), soughtName);
        if (fullNameMatch != null) {
            return fullNameMatch;
        }

        User firstNameMatch = resolveMatches(users.stream()
                .filter(user -> soughtName.equalsIgnoreCase(normalizeName(user.getFirstName())))
                .collect(Collectors.toList()), soughtName);
        if (firstNameMatch != null) {
            return firstNameMatch;
        }

        User lastNameMatch = resolveMatches(users.stream()
                .filter(user -> soughtName.equalsIgnoreCase(normalizeName(user.getLastName())))
                .collect(Collectors.toList()), soughtName);
        if (lastNameMatch != null) {
            return lastNameMatch;
        }

        throw new EntityNotFoundException("No user was found with the name '" + soughtName + "'. "
                + "Choose a name from the users list.");
    }

    private User resolveMatches(List<User> matches, String soughtName) {
        if (matches.size() > 1) {
            throw ambiguousName(soughtName);
        }
        return matches.stream().findFirst().orElse(null);
    }

    private ValidationException ambiguousName(String name) {
        return new ValidationException("The name '" + name + "' does not identify a unique user. "
                + "Enter the full name exactly as it appears in the users list.");
    }

    /**
     * Removes a user using their name rather than asking for an ID.
     *
     * @param name first name or complete name of the user
     */
    public void removeUserByName(String name) {
        User user = findUserByName(name);
        removeUser(user.getId());
    }

    /** @return an unmodifiable list of registered users */
    public List<User> getAllUsers() {
        List<User> users = userRepository.findAll().stream()
                .collect(Collectors.toCollection(ArrayList::new));
        return Collections.unmodifiableList(users);
    }

    /**
     * Indicates whether both database repositories support the paging operations required by Lab 6.
     * MEMORY and FILE repositories deliberately keep their original, unpaged behaviour.
     *
     * @return true when the active repositories support database paging
     */
    public boolean supportsDatabasePaging() {
        return userRepository instanceof PagingRepository
                && friendshipRepository instanceof FriendshipPagingRepository;
    }

    /**
     * Returns one page of users when the active user repository supports paging.
     *
     * @param pageable zero-based page request
     * @return requested page of users and total number of users
     * @throws IllegalArgumentException when pageable is null or invalid
     * @throws UnsupportedOperationException when the active repository does not support paging
     */
    @SuppressWarnings("unchecked")
    public Page<User> getUsersOnPage(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null.");
        }
        if (!(userRepository instanceof PagingRepository)) {
            throw new UnsupportedOperationException("Paging is available only for DATABASE storage.");
        }
        return ((PagingRepository<Long, User>) userRepository).findAllOnPage(pageable);
    }

    /**
     * Returns all direct friends of a user for non-paged MEMORY and FILE storage.
     *
     * @param userId ID of the user whose friends are requested
     * @return the user's friends ordered by ID
     * @throws EntityNotFoundException when the user does not exist
     */
    public List<User> getFriendsOfUser(long userId) {
        requireUser(userId);
        return friendshipRepository.findAll().stream()
                .filter(friendship -> friendship.involves(userId))
                .map(friendship -> friendship.getFirstUserId() == userId
                        ? friendship.getSecondUserId() : friendship.getFirstUserId())
                .map(friendId -> userRepository.findById(friendId)
                        .orElseThrow(() -> new EntityNotFoundException(
                                "No user with ID " + friendId + " exists.")))
                .sorted(Comparator.comparing(User::getId))
                .collect(Collectors.toList());
    }

    /**
     * Returns one page of a user's friends when the active database repository supports paging.
     *
     * @param userId ID of the user whose friends are requested
     * @param pageable zero-based page request
     * @return requested page of friend users and total number of friends
     * @throws IllegalArgumentException when userId is invalid or pageable is null
     * @throws EntityNotFoundException when the user does not exist
     * @throws UnsupportedOperationException when the active repository does not support paging
     */
    public Page<User> getFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null || userId.longValue() <= 0) {
            throw new IllegalArgumentException("User ID must be a positive value.");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Pageable cannot be null.");
        }
        requireUser(userId);
        if (!(friendshipRepository instanceof FriendshipPagingRepository)) {
            throw new UnsupportedOperationException("Friend paging is available only for DATABASE storage.");
        }
        return ((FriendshipPagingRepository) friendshipRepository).findFriendsOnPage(userId, pageable);
    }

    /**
     * Searches users using a composable predicate and sorts matches by last name, then first name.
     *
     * @param criterion predicate used to select users
     * @return matching users in alphabetical order
     */
    public List<User> findUsers(Predicate<User> criterion) {
        return userRepository.findAll(criterion).stream()
                .sorted(Comparator.comparing(User::getLastName).thenComparing(User::getFirstName))
                .collect(Collectors.toList());
    }

    /**
     * Returns the registered users who do not participate in any friendship.
     *
     * @return users without friends
     */
    public List<User> getUsersWithoutFriends() {
        Set<Long> usersWithFriends = friendshipRepository.findAll().stream()
                .flatMap(friendship -> Stream.of(friendship.getFirstUserId(), friendship.getSecondUserId()))
                .distinct()
                .collect(Collectors.toSet());
        Function<Set<Long>, Predicate<User>> criterionFactory = UserCriteria::withoutFriends;
        return findUsers(criterionFactory.apply(usersWithFriends));
    }

    /**
     * Creates a friendship between two existing user IDs.
     *
     * @param firstUserId first user's ID
     * @param secondUserId second user's ID
     * @throws ValidationException when the friendship is invalid or already exists
     * @throws EntityNotFoundException when either user does not exist
     */
    public void addFriendship(long firstUserId, long secondUserId) {
        Friendship friendship = new Friendship(firstUserId, secondUserId);
        friendshipValidator.validate(friendship);
        boolean alreadyExists = friendshipRepository.findAll().stream()
                .anyMatch(existing -> existing.getId().equals(friendship.getId()));
        if (alreadyExists) {
            throw new ValidationException("The two users are already friends.");
        }
        friendshipRepository.save(friendship);
        notifyObservers();
    }

    /**
     * Creates a friendship using first names or complete names typed by the user.
     *
     * @param firstName first user's first name or complete name
     * @param secondName second user's first name or complete name
     */
    public void addFriendshipByName(String firstName, String secondName) {
        User first = findUserByName(firstName);
        User second = findUserByName(secondName);
        addFriendship(first.getId(), second.getId());
    }

    /**
     * Checks whether two users are already connected by a friendship.
     *
     * @param firstUserId first user ID
     * @param secondUserId second user ID
     * @return true when the friendship exists
     */
    public boolean areFriends(long firstUserId, long secondUserId) {
        if (firstUserId <= 0 || secondUserId <= 0) {
            throw new IllegalArgumentException("User IDs must be positive.");
        }
        return friendshipRepository.findByUsers(firstUserId, secondUserId).isPresent();
    }

    /**
     * Removes the friendship between two existing user IDs.
     *
     * @param firstUserId first user's ID
     * @param secondUserId second user's ID
     * @throws EntityNotFoundException when the friendship does not exist
     */
    public void removeFriendship(long firstUserId, long secondUserId) {
        Friendship friendship = friendshipRepository.findByUsers(firstUserId, secondUserId)
                .orElseThrow(() -> new EntityNotFoundException("No friendship exists between users "
                        + firstUserId + " and " + secondUserId + "."));
        Optional<Friendship> deleted = friendshipRepository.deleteById(friendship.getId());
        if (!deleted.isPresent()) {
            throw new EntityNotFoundException("The friendship no longer exists.");
        }
        notifyObservers();
    }

    /**
     * Removes a friendship using first names or complete names.
     *
     * @param firstName first user's first name or complete name
     * @param secondName second user's first name or complete name
     */
    public void removeFriendshipByName(String firstName, String secondName) {
        User first = findUserByName(firstName);
        User second = findUserByName(secondName);
        removeFriendship(first.getId(), second.getId());
    }

    /** @return an unmodifiable list of all friendships */
    public List<Friendship> getAllFriendships() {
        return Collections.unmodifiableList(new ArrayList<Friendship>(friendshipRepository.findAll()));
    }

    /**
     * Returns a count of direct friends for each user ID.
     *
     * @return map from user ID to number of direct friends; users without friends are omitted
     */
    public Map<Long, Long> getFriendCountsByUser() {
        return friendshipRepository.findAll().stream()
                .flatMap(friendship -> Stream.of(friendship.getFirstUserId(), friendship.getSecondUserId()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    /**
     * Finds all connected components, including users who have no friends. Component IDs are
     * assigned with disjoint sets and the final groups are built with Collectors.groupingBy.
     *
     * @return communities ordered by the smallest user ID in each community
     */
    public List<Community> getCommunities() {
        List<User> users = userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .collect(Collectors.toList());
        Map<Long, Set<Long>> adjacency = users.stream().collect(Collectors.toMap(
                User::getId, user -> new TreeSet<Long>(), (first, ignored) -> first, LinkedHashMap::new));
        Map<Long, Long> parents = users.stream()
                .collect(Collectors.toMap(User::getId, User::getId));
        Map<Long, Integer> treeSizes = users.stream()
                .collect(Collectors.toMap(User::getId, user -> 1));

        friendshipRepository.findAll().stream()
                .filter(friendship -> parents.containsKey(friendship.getFirstUserId())
                        && parents.containsKey(friendship.getSecondUserId())
                        && friendship.getFirstUserId() != friendship.getSecondUserId())
                .forEach(friendship -> {
                    adjacency.get(friendship.getFirstUserId()).add(friendship.getSecondUserId());
                    adjacency.get(friendship.getSecondUserId()).add(friendship.getFirstUserId());
                    union(parents, treeSizes, friendship.getFirstUserId(), friendship.getSecondUserId());
                });

        Map<Long, List<User>> usersByComponent = users.stream()
                .collect(Collectors.groupingBy(user -> findRoot(parents, user.getId())));
        return usersByComponent.values().stream()
                .map(members -> {
                    List<User> sortedMembers = members.stream()
                            .sorted(Comparator.comparing(User::getId))
                            .collect(Collectors.toList());
                    Set<Long> componentIds = sortedMembers.stream()
                            .map(User::getId).collect(Collectors.toCollection(TreeSet::new));
                    return new Community(sortedMembers, calculateDiameter(componentIds, adjacency));
                })
                .sorted(Comparator.comparingLong(community -> community.getMembers().stream()
                        .map(User::getId).min(Long::compareTo).orElse(Long.MAX_VALUE)))
                .collect(Collectors.toList());
    }

    private void union(Map<Long, Long> parents,
                       Map<Long, Integer> treeSizes,
                       Long firstId,
                       Long secondId) {
        Long firstRoot = findRoot(parents, firstId);
        Long secondRoot = findRoot(parents, secondId);
        if (firstRoot.equals(secondRoot)) {
            return;
        }
        if (treeSizes.get(firstRoot) < treeSizes.get(secondRoot)) {
            Long temporary = firstRoot;
            firstRoot = secondRoot;
            secondRoot = temporary;
        }
        parents.put(secondRoot, firstRoot);
        treeSizes.put(firstRoot, treeSizes.get(firstRoot) + treeSizes.get(secondRoot));
    }

    private Long findRoot(Map<Long, Long> parents, Long userId) {
        Long parent = parents.get(userId);
        return parent.equals(userId) ? userId : findRoot(parents, parent);
    }

    /**
     * Counts connected components in the network.
     *
     * @return number of communities
     */
    public int getCommunityCount() {
        return Math.toIntExact(getCommunities().stream().count());
    }

    /**
     * Returns the community with greatest diameter, then greatest size; ties keep the
     * community whose smallest user ID is lowest, as in the previous implementation.
     *
     * @return the selected community, or empty when the network has no users
     */
    public Optional<Community> getMostSociableCommunity() {
        Comparator<Community> ranking = Comparator.comparingInt(Community::getDiameter)
                .thenComparingInt(Community::getSize)
                .thenComparing(Comparator.comparingLong(
                        (Community community) -> community.getMembers().stream()
                                .map(User::getId).min(Long::compareTo).orElse(Long.MAX_VALUE)).reversed());
        return getCommunities().stream().max(ranking);
    }

    /**
     * Checks whether every registered user has at least one friend.
     *
     * @return true for an empty network or when every user has a friend
     */
    public boolean allUsersHaveFriends() {
        Set<Long> usersWithFriends = getFriendCountsByUser().keySet();
        return userRepository.findAll().stream().allMatch(user -> usersWithFriends.contains(user.getId()));
    }

    /**
     * Checks whether at least one registered user has no friends.
     *
     * @return true when an isolated user exists
     */
    public boolean hasUsersWithoutFriends() {
        Set<Long> usersWithFriends = getFriendCountsByUser().keySet();
        return userRepository.findAll().stream().anyMatch(user -> !usersWithFriends.contains(user.getId()));
    }

    /**
     * Checks whether every community consists of a single isolated user.
     *
     * @return true when no community contains a friendship edge
     */
    public boolean hasOnlyIsolatedUsers() {
        return getCommunities().stream().noneMatch(community -> community.getSize() > 1);
    }

    private User requireUser(long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("No user with ID " + userId + "."));
    }

    /**
     * Calculates the diameter by finding shortest-path distances from every vertex.
     *
     * @param component IDs belonging to one connected component
     * @param adjacency graph adjacency map
     * @return maximum shortest-path distance in the component
     */
    private int calculateDiameter(Set<Long> component, Map<Long, Set<Long>> adjacency) {
        return component.stream()
                .mapToInt(source -> breadthFirstDistances(source, adjacency).values().stream()
                        .mapToInt(Integer::intValue).max().orElse(0))
                .max().orElse(0);
    }

    private Map<Long, Integer> breadthFirstDistances(Long source, Map<Long, Set<Long>> adjacency) {
        Map<Long, Integer> distances = new HashMap<Long, Integer>();
        distances.put(source, 0);
        expandFrontier(Collections.singleton(source), 1, distances, adjacency);
        return distances;
    }

    private void expandFrontier(Set<Long> frontier,
                                int nextDistance,
                                Map<Long, Integer> distances,
                                Map<Long, Set<Long>> adjacency) {
        Set<Long> nextFrontier = frontier.stream()
                .filter(adjacency::containsKey)
                .flatMap(userId -> adjacency.get(userId).stream())
                .filter(neighbor -> !distances.containsKey(neighbor))
                .collect(Collectors.toSet());
        nextFrontier.forEach(userId -> distances.put(userId, nextDistance));
        if (!nextFrontier.isEmpty()) {
            expandFrontier(nextFrontier, nextDistance + 1, distances, adjacency);
        }
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ");
    }
}



