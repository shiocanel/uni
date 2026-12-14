package service;

import domain.model.FriendRequest;
import domain.model.FriendRequestStatus;
import domain.model.Friendship;
import domain.model.FriendshipId;
import domain.model.User;
import exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import repository.FriendRequestRepository;
import repository.FriendshipRepository;
import repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for friendship-request rules. Repositories are mocked; no database is used. */
class FriendRequestServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private FriendshipRepository friendshipRepository;

    @Mock
    private FriendRequestRepository requestRepository;

    private FriendRequestService friendRequestService;
    private AutoCloseable mocks;

    /** Creates the service with mocked repositories and in-memory validation callbacks. */
    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        SocialNetworkService socialNetworkService = new SocialNetworkService(
                userRepository, friendshipRepository, user -> { }, friendship -> { });
        friendRequestService = new FriendRequestService(requestRepository, socialNetworkService);
        when(friendshipRepository.findAll()).thenReturn(Collections.emptyList());
    }

    /** Releases Mockito's field-injection resources after each test. */
    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    /** A user must not be able to create a request addressed to themselves. */
    @Test
    void sendingRequestToYourselfThrowsValidationException() {
        assertThrows(ValidationException.class,
                () -> friendRequestService.sendRequest(1L, 1L));
        verify(requestRepository, never()).save(any(FriendRequest.class));
    }

    /** A pending request in either direction blocks a second request between the same pair. */
    @Test
    void sendingDuplicatePendingRequestInEitherDirectionThrowsValidationException() {
        User sender = new User(1L, "Alex", "Pop");
        User recipient = new User(2L, "Mara", "Ionescu");
        FriendRequest existingRequest = new FriendRequest(50L, 2L, 1L,
                FriendRequestStatus.PENDING, LocalDateTime.of(2026, 10, 1, 10, 0));

        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.of(recipient));
        when(friendshipRepository.findById(any(FriendshipId.class))).thenReturn(Optional.empty());
        when(requestRepository.findAll()).thenReturn(Collections.singletonList(existingRequest));

        assertThrows(ValidationException.class,
                () -> friendRequestService.sendRequest(1L, 2L));
        verify(requestRepository, never()).save(any(FriendRequest.class));
    }

    /** Accepting a pending request changes its status and persists the resulting friendship. */
    @Test
    void acceptingRequestApprovesItAndCreatesFriendship() {
        FriendRequest pending = new FriendRequest(70L, 1L, 2L,
                FriendRequestStatus.PENDING, LocalDateTime.of(2026, 10, 2, 11, 30));
        when(requestRepository.findById(70L)).thenReturn(Optional.of(pending));
        when(requestRepository.update(any(FriendRequest.class))).thenAnswer(invocation ->
                Optional.of((FriendRequest) invocation.getArgument(0)));

        FriendRequest result = friendRequestService.approveRequest(70L, 2L);

        assertEquals(FriendRequestStatus.APPROVED, result.getStatus());
        ArgumentCaptor<FriendRequest> requestCaptor = ArgumentCaptor.forClass(FriendRequest.class);
        verify(requestRepository).update(requestCaptor.capture());
        assertEquals(FriendRequestStatus.APPROVED, requestCaptor.getValue().getStatus());
        verify(friendshipRepository).save(any(Friendship.class));
    }

    /** Rejecting a pending request changes its status but must not persist a friendship. */
    @Test
    void rejectingRequestSetsRejectedStatusWithoutCreatingFriendship() {
        FriendRequest pending = new FriendRequest(80L, 1L, 2L,
                FriendRequestStatus.PENDING, LocalDateTime.of(2026, 10, 3, 9, 15));
        when(requestRepository.findById(80L)).thenReturn(Optional.of(pending));
        when(requestRepository.update(any(FriendRequest.class))).thenAnswer(invocation ->
                Optional.of((FriendRequest) invocation.getArgument(0)));

        FriendRequest result = friendRequestService.rejectRequest(80L, 2L);

        assertEquals(FriendRequestStatus.REJECTED, result.getStatus());
        ArgumentCaptor<FriendRequest> requestCaptor = ArgumentCaptor.forClass(FriendRequest.class);
        verify(requestRepository).update(requestCaptor.capture());
        assertEquals(FriendRequestStatus.REJECTED, requestCaptor.getValue().getStatus());
        verify(friendshipRepository, never()).save(any(Friendship.class));
    }
}
