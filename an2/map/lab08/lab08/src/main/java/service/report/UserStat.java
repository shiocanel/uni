package service.report;

import domain.model.User;

/** A user and the number of direct friends that user has. */
public record UserStat(User user, long friendCount) {
}
