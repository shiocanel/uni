package service;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import domain.model.Friendship;
import domain.model.User;
import exception.EntityNotFoundException;
import service.report.FriendSuggestion;
import service.report.HistoryEntry;
import service.report.HistoryEventType;
import service.report.MonthlyFriendshipStat;
import service.report.RequestStatusStat;
import service.report.UserStat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.AbstractMap;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Calculates the four MAP laboratory reports using the existing application services.
 * No database tables or report-specific repositories are required.
 */
public final class RaportService {
    private final SocialNetworkService socialNetworkService;
    private final FriendRequestService friendRequestService;

    /**
     * Creates the report service.
     *
     * @param socialNetworkService service that provides users and friendships
     * @param friendRequestService service that provides friendship requests
     * @throws IllegalArgumentException when either service is null
     */
    public RaportService(SocialNetworkService socialNetworkService,
                         FriendRequestService friendRequestService) {
        if (socialNetworkService == null || friendRequestService == null) {
            throw new IllegalArgumentException("Both application services are required.");
        }
        this.socialNetworkService = socialNetworkService;
        this.friendRequestService = friendRequestService;
    }

    /**
     * Builds the chronological history of friendships and requests involving one user.
     * The supplied dates are inclusive.
     *
     * @param userId current user's ID
     * @param startDate first day in the requested period
     * @param endDate last day in the requested period
     * @return history entries ordered from oldest to newest
     * @throws IllegalArgumentException when IDs or dates are invalid
     * @throws EntityNotFoundException when the user does not exist
     */
    public List<HistoryEntry> getHistory(long userId, LocalDate startDate, LocalDate endDate) {
        requireUser(userId);
        validatePeriod(startDate, endDate);

        Map<Long, User> usersById = socialNetworkService.getAllUsers().stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Stream<HistoryEntry> friendshipHistory = socialNetworkService.getAllFriendships().stream()
                .filter(friendship -> friendship.involves(userId))
                .filter(friendship -> isWithinPeriod(friendship.getDate().toLocalDate(), startDate, endDate))
                .map(friendship -> {
                    long otherUserId = friendship.getFirstUserId() == userId
                            ? friendship.getSecondUserId() : friendship.getFirstUserId();
                    return new HistoryEntry(friendship.getDate(), HistoryEventType.FRIENDSHIP_CREATED,
                            usersById.get(otherUserId), null);
                });

        Stream<HistoryEntry> requestHistory = friendRequestService.getAllRequests().stream()
                .filter(request -> request.getSenderId() == userId || request.getRecipientId() == userId)
                .filter(request -> isWithinPeriod(request.getCreatedAt().toLocalDate(), startDate, endDate))
                .map(request -> createRequestHistoryEntry(request, userId, usersById));

        List<HistoryEntry> result = Stream.concat(friendshipHistory, requestHistory)
                .sorted(Comparator.comparing(HistoryEntry::date)
                        .thenComparing(entry -> entry.eventType().name())
                        .thenComparing(entry -> entry.otherUser() == null
                                ? "" : entry.otherUser().getFullName(), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
        return Collections.unmodifiableList(result);
    }

    /**
     * Returns the top N users in the whole network, ordered by friend count descending
     * and then by full name ascending. Users with no friends are included when needed.
     *
     * @param topN maximum number of users to return
     * @return top users with their direct-friend counts
     * @throws IllegalArgumentException when topN is not positive
     */
    public List<UserStat> getTopUsersByFriendCount(int topN) {
        if (topN <= 0) {
            throw new IllegalArgumentException("N must be a positive number.");
        }

        List<User> users = socialNetworkService.getAllUsers();
        Map<Long, Set<Long>> friendsByUser = loadFriendGraph();

        List<UserStat> result = users.stream()
                .map(user -> new UserStat(user,
                        friendsByUser.getOrDefault(user.getId(), Collections.emptySet()).size()))
                .sorted(Comparator.comparingLong(UserStat::friendCount).reversed()
                        .thenComparing(stat -> stat.user().getFullName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(stat -> stat.user().getId()))
                .limit(topN)
                .collect(Collectors.toList());
        return Collections.unmodifiableList(result);
    }

    /**
     * Finds friends-of-friends who are not already direct friends of the current user.
     * The list is ordered by the number of mutual friends descending, then by name.
     *
     * @param userId current user's ID
     * @return suggested users and their mutual-friend counts
     * @throws IllegalArgumentException when userId is not positive
     * @throws EntityNotFoundException when the user does not exist
     */
    public List<FriendSuggestion> getFriendSuggestions(long userId) {
        requireUser(userId);

        Map<Long, Set<Long>> friendsByUser = loadFriendGraph();
        Set<Long> directFriends = friendsByUser.getOrDefault(userId, Collections.emptySet());
        Map<Long, User> usersById = socialNetworkService.getAllUsers().stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Map<Long, Long> mutualFriendCounts = directFriends.stream()
                .flatMap(friendId -> friendsByUser
                        .getOrDefault(friendId, Collections.emptySet()).stream())
                .filter(candidateId -> candidateId != userId)
                .filter(candidateId -> !directFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<FriendSuggestion> result = mutualFriendCounts.entrySet().stream()
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .filter(suggestion -> suggestion.user() != null)
                .sorted(Comparator.comparingLong(FriendSuggestion::mutualFriendCount).reversed()
                        .thenComparing(suggestion -> suggestion.user().getFullName(),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(suggestion -> suggestion.user().getId()))
                .collect(Collectors.toList());
        return Collections.unmodifiableList(result);
    }

    /**
     * Counts requests for each status among requests sent or received by the current user.
     * Every status is present in the result, including statuses whose count is zero.
     *
     * @param userId current user's ID
     * @return request counts grouped by status
     * @throws IllegalArgumentException when userId is not positive
     * @throws EntityNotFoundException when the user does not exist
     */
    public List<RequestStatusStat> getRequestStatusStatistics(long userId) {
        requireUser(userId);
        List<FriendRequest> userRequests = friendRequestService.getAllRequests().stream()
                .filter(request -> request.getSenderId() == userId || request.getRecipientId() == userId)
                .collect(Collectors.toList());

        List<RequestStatusStat> result = Arrays.stream(FriendRequestStatus.values())
                .map(status -> new RequestStatusStat(status, userRequests.stream()
                        .filter(request -> request.getStatus() == status)
                        .count()))
                .collect(Collectors.toList());
        return Collections.unmodifiableList(result);
    }

    /**
     * Counts new friendships involving the current user, grouped by calendar month.
     * Months without a friendship are omitted because no activity occurred in them.
     *
     * @param userId current user's ID
     * @return monthly friendship counts in chronological order
     * @throws IllegalArgumentException when userId is not positive
     * @throws EntityNotFoundException when the user does not exist
     */
    public List<MonthlyFriendshipStat> getMonthlyFriendshipStatistics(long userId) {
        requireUser(userId);
        Map<YearMonth, Long> friendshipsByMonth = socialNetworkService.getAllFriendships().stream()
                .filter(friendship -> friendship.involves(userId))
                .collect(Collectors.groupingBy(friendship -> YearMonth.from(friendship.getDate()),
                        TreeMap::new, Collectors.counting()));

        List<MonthlyFriendshipStat> result = friendshipsByMonth.entrySet().stream()
                .map(entry -> new MonthlyFriendshipStat(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
        return Collections.unmodifiableList(result);
    }

    /** Maps a request involving the current user to a sent or received history event. */
    private HistoryEntry createRequestHistoryEntry(FriendRequest request, long userId,
                                                    Map<Long, User> usersById) {
        boolean sentByCurrentUser = request.getSenderId() == userId;
        long otherUserId = sentByCurrentUser ? request.getRecipientId() : request.getSenderId();
        HistoryEventType eventType = sentByCurrentUser
                ? HistoryEventType.REQUEST_SENT : HistoryEventType.REQUEST_RECEIVED;
        return new HistoryEntry(request.getCreatedAt(), eventType, usersById.get(otherUserId), request.getStatus());
    }

    /** Loads all friendships once and creates a symmetric user-to-friends graph with groupingBy. */
    private Map<Long, Set<Long>> loadFriendGraph() {
        return socialNetworkService.getAllFriendships().stream()
                .flatMap(friendship -> Stream.of(
                        new AbstractMap.SimpleImmutableEntry<>(
                                friendship.getFirstUserId(), friendship.getSecondUserId()),
                        new AbstractMap.SimpleImmutableEntry<>(
                                friendship.getSecondUserId(), friendship.getFirstUserId())))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
    }

    /** Finds the selected profile or rejects an invalid report request. */
    private User requireUser(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        return socialNetworkService.findUserById(userId)
                .orElseThrow(() -> new EntityNotFoundException("No user with ID " + userId + " exists."));
    }

    /** Validates that both inclusive period boundaries exist and are chronologically ordered. */
    private void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Both dates are required.");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("The start date cannot be after the end date.");
        }
    }

    /** Checks whether a calendar date belongs to the inclusive report period. */
    private boolean isWithinPeriod(LocalDate date, LocalDate startDate, LocalDate endDate) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
