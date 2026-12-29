package org.example.housematesolution.unit.Business.domain.expense;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;
import org.example.housematesolution.Business.domain.expense.ShareAllocator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShareAllocatorTests {

    private static final LocalDateTime FIRST_DAY = LocalDateTime.of(2026, 9, 1, 12, 0);
    private static final House HOUSE = new House(UUID.randomUUID(), "Student House", "ABC123");

    private final ShareAllocator allocator = new ShareAllocator();

    // Each user joined a day after the one before
    private static List<User> usersInJoinOrder(int count) {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            users.add(new User(UUID.randomUUID(), "User " + i, "user" + i + "@example.com", HOUSE,
                    FIRST_DAY.plusDays(i), null));
        }
        return users;
    }

    static Stream<Arguments> splits() {
        return Stream.of(
                Arguments.of(1850, 3, List.of(617L, 617L, 616L)),
                Arguments.of(10000, 3, List.of(3334L, 3333L, 3333L)),
                Arguments.of(5, 3, List.of(2L, 2L, 1L)),
                Arguments.of(1000, 7, List.of(143L, 143L, 143L, 143L, 143L, 143L, 142L)),
                Arguments.of(2, 3, List.of(1L, 1L, 0L)),
                Arguments.of(999, 1, List.of(999L)));
    }

    @ParameterizedTest(name = "{0} cents over {1} people -> {2}")
    @MethodSource("splits")
    void splitEvenly_amountAndPeople_givesExpectedSharesInJoinOrder(long amountCents, int people, List<Long> expected) {
        List<User> users = usersInJoinOrder(people);

        List<ExpenseShare> shares = allocator.splitEvenly(amountCents, users);

        assertThat(shares).extracting(ExpenseShare::getUser).containsExactlyElementsOf(users);
        assertThat(shares).extracting(ExpenseShare::getAmountCents).containsExactlyElementsOf(expected);
    }

    @Test
    void splitEvenly_participantsInOtherOrder_stillGivesExtraCentToWhoJoinedFirst() {
        List<User> users = usersInJoinOrder(3);

        List<ExpenseShare> shares = allocator.splitEvenly(10000, List.of(users.get(2), users.get(0), users.get(1)));

        assertThat(shares.getFirst().getUser()).isSameAs(users.getFirst());
        assertThat(shares.getFirst().getAmountCents()).isEqualTo(3334);
    }

    // Fixed seed, so a failure can be repeated
    @Test
    void splitEvenly_randomAmountsAndPeople_addsUpAndDiffersByAtMostOneCent() {
        Random random = new Random(42);

        for (int i = 0; i < 1000; i++) {
            long amountCents = random.nextLong(1, 10_000_001);
            List<User> users = usersInJoinOrder(random.nextInt(1, 13));
            Collections.shuffle(users, random);

            LongSummaryStatistics shares = allocator.splitEvenly(amountCents, users).stream()
                    .mapToLong(ExpenseShare::getAmountCents)
                    .summaryStatistics();

            assertThat(shares.getSum()).isEqualTo(amountCents);
            assertThat(shares.getCount()).isEqualTo(users.size());
            assertThat(shares.getMax() - shares.getMin()).isLessThanOrEqualTo(1);
        }
    }

    @Test
    void splitEvenly_nobody_throws() {
        assertThatThrownBy(() -> allocator.splitEvenly(1850, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
