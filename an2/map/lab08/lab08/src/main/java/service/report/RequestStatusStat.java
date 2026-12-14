package service.report;

import domain.model.FriendRequestStatus;

/** Number of friendship requests in one status for the current user. */
public record RequestStatusStat(FriendRequestStatus status, long requestCount) {
}
