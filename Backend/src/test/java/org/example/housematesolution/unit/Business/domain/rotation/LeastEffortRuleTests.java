package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastEffortRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.housematesolution.unit.Business.domain.rotation.RotationScenarios.*;

class LeastEffortRuleTests extends ChoreRotationRuleContract {

    private final LeastEffortRule rule = new LeastEffortRule();

    @Override
    protected ChoreRotationRule rule() {
        return rule;
    }

    @Test
    void nextAssignee_tieOnCount_picksLowestEffort() {
        assertThat(tieOnCount(rule).picked()).isEqualTo("Ben");
    }

    @Test
    void nextAssignee_tieOnCount_keepsEffortGapAtOne() {
        assertThat(tieOnCount(rule).maxEffortGap()).isEqualTo(1);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_newcomerGetsFairShareOfEightOfThirty() {
        assertThat(newcomerJoinsHalfway(rule).newcomerTurns()).isEqualTo(8);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_newcomerNeverGetsSameChoreTwiceInARow() {
        assertThat(newcomerJoinsHalfway(rule).newcomerStreak()).isEqualTo(1);
    }

    @Test
    void nextAssignee_newcomerJoinsHalfway_keepsEffortGapAtFour() {
        assertThat(newcomerJoinsHalfway(rule).maxEffortGap()).isEqualTo(4);
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_picksTheMemberWhoWasCoveredFor() {
        assertThat(coverForHousemate(rule).picked()).isEqualTo("Cem");
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_keepsEffortGapAtTwo() {
        assertThat(coverForHousemate(rule).maxEffortGap()).isEqualTo(2);
    }

    @Test
    void nextAssignee_thirtyCompletions_keepsEffortGapWithinHeaviestChore() {
        // 3 is the effort of the heaviest chore
        assertThat(fairnessOverTime(rule).maxEffortGap()).isEqualTo(3);
    }
}
