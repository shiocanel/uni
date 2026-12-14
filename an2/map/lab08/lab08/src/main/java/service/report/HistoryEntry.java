package service.report;

import domain.model.FriendRequestStatus;
import domain.model.User;

import java.time.LocalDateTime;

/** One friendship or friendship-request event in a user's chronological history. */
public record HistoryEntry(
        LocalDateTime date,
        HistoryEventType eventType,
        User otherUser,
        FriendRequestStatus requestStatus) {
}
