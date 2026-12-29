package org.example.housematesolution.Business.domain;

import java.time.LocalDateTime;
import java.util.Comparator;

// Who joined the house first; decides ties in the chore rotation and who pays the extra cents
public final class JoinOrder {

    private JoinOrder() {
    }

    // Users saved before joinedAt existed have none; they count as founders (joined first)
    public static final Comparator<LocalDateTime> JOINED_AT =
            Comparator.nullsFirst(Comparator.naturalOrder());

    // The id only decides between people who joined at the same moment, so the order is always the same
    public static final Comparator<User> JOIN_ORDER =
            Comparator.comparing(User::getJoinedAt, JOINED_AT).thenComparing(User::getId);
}
