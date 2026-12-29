package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.Assignment;
import org.example.housematesolution.Business.domain.rotation.AssignmentReason;
import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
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

    // ---------- assign: which step of the ranking decided (shown to the house as the reason) ----------

    private static ChoreCompletion done(Chore chore, User by, LocalDateTime at) {
        return new ChoreCompletion(UUID.randomUUID(), at, chore, HOUSE, by, by);
    }

    @Test
    void assign_oneMember_reasonIsOnlyCandidate() {
        Assignment assignment = rule.assign(List.of(ANNA), DISHES, List.of());

        assertThat(assignment.reason()).isEqualTo(AssignmentReason.ONLY_CANDIDATE);
    }

    @Test
    void assign_otherMemberDidThisChoreMore_reasonIsFewestOfThisChore() {
        Assignment assignment = rule.assign(List.of(ANNA, BEN), DISHES,
                List.of(done(DISHES, ANNA, START.plusDays(5))));

        assertThat(assignment.assignee().getId()).isEqualTo(BEN.getId());
        assertThat(assignment.reason()).isEqualTo(AssignmentReason.FEWEST_OF_THIS_CHORE);
    }

    @Test
    void assign_tieOnThisChoreButNotOverall_reasonIsFewestChoresOverall() {
        Assignment assignment = rule.assign(List.of(ANNA, BEN), DISHES,
                List.of(done(TRASH, ANNA, START.plusDays(5))));

        assertThat(assignment.assignee().getId()).isEqualTo(BEN.getId());
        assertThat(assignment.reason()).isEqualTo(AssignmentReason.FEWEST_CHORES_OVERALL);
    }

    @Test
    void assign_tieOnBothCounts_reasonIsLongestSinceLastDone() {
        Assignment assignment = rule.assign(List.of(ANNA, BEN), DISHES, List.of(
                done(DISHES, BEN, START.plusDays(5)),
                done(DISHES, ANNA, START.plusDays(6))));

        assertThat(assignment.assignee().getId()).isEqualTo(BEN.getId());
        assertThat(assignment.reason()).isEqualTo(AssignmentReason.LONGEST_SINCE_LAST_DONE);
    }

    @Test
    void assign_nobodyDidAnything_reasonIsJoinedEarliest() {
        Assignment assignment = rule.assign(List.of(BEN, ANNA), DISHES, List.of());

        assertThat(assignment.assignee().getId()).isEqualTo(ANNA.getId());
        assertThat(assignment.reason()).isEqualTo(AssignmentReason.JOINED_EARLIEST);
    }

    @Test
    void assign_anyHouse_picksSameMemberAsNextAssignee() {
        List<ChoreCompletion> log = List.of(
                done(DISHES, ANNA, START.plusDays(5)),
                done(TRASH, BEN, START.plusDays(6)));

        Assignment assignment = rule.assign(FOUNDERS, DISHES, log);

        assertThat(assignment.assignee().getId()).isEqualTo(rule.nextAssignee(FOUNDERS, DISHES, log).getId());
    }

    @Test
    void assign_assigneeDidThisChoreTwice_timesDoneIsTwo() {
        Assignment assignment = rule.assign(List.of(ANNA), DISHES, List.of(
                done(DISHES, ANNA, START.plusDays(5)),
                done(DISHES, ANNA, START.plusDays(6)),
                done(TRASH, ANNA, START.plusDays(7))));

        assertThat(assignment.timesDone()).isEqualTo(2);
    }

    // A newcomer starts at the house minimum for the ranking, but the reason shows what they really did
    @Test
    void assign_newcomerWithBaseline_timesDoneCountsOnlyOwnCompletions() {
        List<ChoreCompletion> log = List.of(
                done(DISHES, ANNA, START.plusDays(2)),
                done(DISHES, BEN, START.plusDays(2)),
                done(DISHES, CEM, START.plusDays(2).plusHours(1)));

        Assignment assignment = rule.assign(List.of(ANNA, BEN, CEM, DANA), DISHES, log);

        assertThat(assignment.assignee().getId()).isEqualTo(DANA.getId());
        assertThat(assignment.timesDone()).isZero();
    }
}
