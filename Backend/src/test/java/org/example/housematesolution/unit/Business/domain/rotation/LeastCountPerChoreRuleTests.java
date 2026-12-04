package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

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

    // The count of THIS chore decides before the total over all chores does:
    // Anna has done more chores in total, but never the dishes, so the dishes are hers
    @Test
    void nextAssignee_fewerOfThisChoreButMoreInTotal_picksFewestOfThisChore() {
        List<ChoreCompletion> log = List.of(
                new ChoreCompletion(UUID.randomUUID(), START.plusDays(5), TRASH, HOUSE, ANNA, ANNA),
                new ChoreCompletion(UUID.randomUUID(), START.plusDays(6), VACUUM, HOUSE, ANNA, ANNA),
                new ChoreCompletion(UUID.randomUUID(), START.plusDays(7), DISHES, HOUSE, BEN, BEN));

        User picked = rule.nextAssignee(List.of(ANNA, BEN), DISHES, log);

        assertThat(picked.getId()).isEqualTo(ANNA.getId());
    }
}
