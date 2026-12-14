package service.report;

import java.time.YearMonth;

/** Number of new friendships involving the current user in one calendar month. */
public record MonthlyFriendshipStat(YearMonth month, long friendshipCount) {
}
