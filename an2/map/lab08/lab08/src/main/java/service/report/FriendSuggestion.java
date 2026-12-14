package service.report;

import domain.model.User;

/** A candidate friend and the number of mutual friends shared with the current user. */
public record FriendSuggestion(User user, long mutualFriendCount) {
}
