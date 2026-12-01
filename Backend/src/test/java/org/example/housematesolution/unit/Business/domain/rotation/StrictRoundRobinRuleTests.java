package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.StrictRoundRobinRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.housematesolution.unit.Business.domain.rotation.RotationScenarios.*;

// Variant A is expected to be unfair: these tests document the measured weaknesses
class StrictRoundRobinRuleTests extends ChoreRotationRuleContract {

    private final StrictRoundRobinRule rule = new StrictRoundRobinRule();

    @Override
    protected ChoreRotationRule rule() {
        return rule;
    }

    @Test
    void nextAssignee_tieOnCount_ignoresOtherChoresAndPicksNextInLine() {
        assertThat(tieOnCount(rule).picked()).isEqualTo("Anna");
    }

    @Test
    void nextAssignee_tieOnCount_leavesCountGapOfTwo() {
        assertThat(tieOnCount(rule).maxCountGap()).isEqualTo(2);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_newcomerGetsSixOfThirty() {
        assertThat(newcomerJoinsHalfway(rule).newcomerTurns()).isEqualTo(6);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_newcomerNeverGetsSameChoreTwiceInARow() {
        assertThat(newcomerJoinsHalfway(rule).newcomerStreak()).isEqualTo(1);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_leavesCountGapOfThree() {
        assertThat(newcomerJoinsHalfway(rule).maxCountGap()).isEqualTo(3);
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_skipsTheMemberWhoWasCoveredFor() {
        assertThat(coverForHousemate(rule).picked()).isEqualTo("Ben");
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_leavesCountGapOfTwo() {
        assertThat(coverForHousemate(rule).maxCountGap()).isEqualTo(2);
    }

    @Test
    void nextAssignee_thirtyCompletions_letsCountGapGrowToThree() {
        assertThat(fairnessOverTime(rule).maxCountGap()).isEqualTo(3);
    }

    @Test
    void nextAssignee_thirtyCompletions_letsEffortGapGrowToSix() {
        assertThat(fairnessOverTime(rule).maxEffortGap()).isEqualTo(6);
    }
}
