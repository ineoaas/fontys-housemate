package org.example.housematesolution.unit.Business.domain;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.JoinOrder;
import org.example.housematesolution.Business.domain.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class JoinOrderTests {

    private static final LocalDateTime FIRST_DAY = LocalDateTime.of(2026, 9, 1, 12, 0);
    private static final House HOUSE = new House(UUID.randomUUID(), "Student House", "ABC123");

    private static User user(int id, LocalDateTime joinedAt) {
        return new User(new UUID(0, id), "User " + id, "user" + id + "@example.com", HOUSE, joinedAt, null);
    }

    @Test
    void joinOrder_differentJoinDates_sortsEarliestFirst() {
        User later = user(1, FIRST_DAY.plusDays(1));
        User earlier = user(2, FIRST_DAY);

        assertThat(Stream.of(later, earlier).sorted(JoinOrder.JOIN_ORDER)).containsExactly(earlier, later);
    }

    @Test
    void joinOrder_sameJoinDate_sortsOnId() {
        User secondId = user(2, FIRST_DAY);
        User firstId = user(1, FIRST_DAY);

        assertThat(Stream.of(secondId, firstId).sorted(JoinOrder.JOIN_ORDER)).containsExactly(firstId, secondId);
    }

    @Test
    void joinOrder_noJoinDate_countsAsJoinedFirst() {
        User withDate = user(1, FIRST_DAY);
        User withoutDate = user(2, null);

        assertThat(Stream.of(withDate, withoutDate).sorted(JoinOrder.JOIN_ORDER)).containsExactly(withoutDate, withDate);
    }
}
