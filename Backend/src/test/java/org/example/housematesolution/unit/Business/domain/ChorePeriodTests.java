package org.example.housematesolution.unit.Business.domain;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChorePeriod;
import org.example.housematesolution.Business.domain.House;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ChorePeriodTests {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 11, 2, 9, 0);

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");
    private final Chore weekly = new Chore(UUID.randomUUID(), "trash", 7, 1, CREATED, house);

    // ---------- current ----------

    @Test
    void current_atCreation_startsAtCreationAndIsDueOneIntervalLater() {
        ChorePeriod period = ChorePeriod.current(weekly, CREATED);

        assertThat(period).isEqualTo(new ChorePeriod(CREATED, CREATED.plusDays(7)));
    }

    // Boundary: the last moment before dueAt still belongs to the first period
    @Test
    void current_justBeforeDue_isStillFirstPeriod() {
        ChorePeriod period = ChorePeriod.current(weekly, CREATED.plusDays(7).minusNanos(1));

        assertThat(period.start()).isEqualTo(CREATED);
    }

    // Boundary: dueAt itself is the start of the next period
    @Test
    void current_exactlyAtDue_isNextPeriod() {
        ChorePeriod period = ChorePeriod.current(weekly, CREATED.plusDays(7));

        assertThat(period).isEqualTo(new ChorePeriod(CREATED.plusDays(7), CREATED.plusDays(14)));
    }

    @Test
    void current_severalPeriodsLater_startsOnTheRightPeriod() {
        ChorePeriod period = ChorePeriod.current(weekly, CREATED.plusDays(23));

        assertThat(period.start()).isEqualTo(CREATED.plusDays(21));
    }

    @Test
    void current_dailyChore_periodIsOneDayLong() {
        Chore daily = new Chore(UUID.randomUUID(), "dishes", 1, 2, CREATED, house);

        ChorePeriod period = ChorePeriod.current(daily, CREATED.plusHours(30));

        assertThat(period).isEqualTo(new ChorePeriod(CREATED.plusDays(1), CREATED.plusDays(2)));
    }

    // A clock that is behind the chore's createdAt must not give a period before the chore existed
    @Test
    void current_beforeCreation_returnsFirstPeriod() {
        ChorePeriod period = ChorePeriod.current(weekly, CREATED.minusDays(3));

        assertThat(period.start()).isEqualTo(CREATED);
    }

    // ---------- previous ----------

    @Test
    void previous_anyPeriod_isTheSameLengthAndEndsWhereThisOneStarts() {
        ChorePeriod period = new ChorePeriod(CREATED.plusDays(7), CREATED.plusDays(14));

        assertThat(period.previous()).isEqualTo(new ChorePeriod(CREATED, CREATED.plusDays(7)));
    }

    // ---------- contains ----------

    @Test
    void contains_start_isTrue() {
        assertThat(new ChorePeriod(CREATED, CREATED.plusDays(7)).contains(CREATED)).isTrue();
    }

    @Test
    void contains_justBeforeStart_isFalse() {
        assertThat(new ChorePeriod(CREATED, CREATED.plusDays(7)).contains(CREATED.minusNanos(1))).isFalse();
    }

    @Test
    void contains_justBeforeDue_isTrue() {
        assertThat(new ChorePeriod(CREATED, CREATED.plusDays(7)).contains(CREATED.plusDays(7).minusNanos(1))).isTrue();
    }

    @Test
    void contains_due_isFalse() {
        assertThat(new ChorePeriod(CREATED, CREATED.plusDays(7)).contains(CREATED.plusDays(7))).isFalse();
    }
}
