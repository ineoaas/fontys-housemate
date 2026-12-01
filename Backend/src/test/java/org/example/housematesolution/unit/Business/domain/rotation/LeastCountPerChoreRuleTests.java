package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.housematesolution.unit.Business.domain.rotation.RotationScenarios.*;

class LeastCountPerChoreRuleTests extends ChoreRotationRuleContract {

    private final LeastCountPerChoreRule rule = new LeastCountPerChoreRule();

    @Override
    protected ChoreRotationRule rule() {
        return rule;
    }

    @Test
    void nextAssignee_tieOnCount_picksFewestCompletionsAcrossAllChores() {
        assertThat(tieOnCount(rule).picked()).isEqualTo("Ben");
    }

    @Test
    void nextAssignee_tieOnCount_leavesNoCountGap() {
        assertThat(tieOnCount(rule).maxCountGap()).isZero();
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
    void nextAssignee_newcomerJoinsHalfway_keepsCountGapAtOne() {
        assertThat(newcomerJoinsHalfway(rule).maxCountGap()).isEqualTo(1);
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_picksTheMemberWhoWasCoveredFor() {
        assertThat(coverForHousemate(rule).picked()).isEqualTo("Cem");
    }

    @Test
    void nextAssignee_afterCoveringForHousemate_keepsCountGapAtOne() {
        assertThat(coverForHousemate(rule).maxCountGap()).isEqualTo(1);
    }

    @Test
    void nextAssignee_thirtyCompletions_keepsCountGapAtOne() {
        assertThat(fairnessOverTime(rule).maxCountGap()).isEqualTo(1);
    }
}
