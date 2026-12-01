package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.housematesolution.unit.Business.domain.rotation.RotationScenarios.*;

// Every variant's test class extends this, so all variants must pass these tests
abstract class ChoreRotationRuleContract {

    protected abstract ChoreRotationRule rule();

    private List<ChoreCompletion> sampleLog() {
        Simulation sim = new Simulation(rule());
        for (int i = 0; i < 7; i++) {
            sim.assign(FOUNDERS, CHORES.get(i % CHORES.size()));
        }
        return sim.log;
    }

    @Test
    void nextAssignee_sameInputTwice_returnsSameMember() {
        List<ChoreCompletion> log = sampleLog();

        User first = rule().nextAssignee(FOUNDERS, DISHES, log);
        User second = rule().nextAssignee(FOUNDERS, DISHES, log);

        assertThat(second.getId()).isEqualTo(first.getId());
    }

    @Test
    void nextAssignee_inputListsShuffled_returnsSameMember() {
        List<ChoreCompletion> log = sampleLog();
        List<User> shuffledMembers = new ArrayList<>(FOUNDERS);
        List<ChoreCompletion> shuffledLog = new ArrayList<>(log);
        Collections.shuffle(shuffledMembers, new Random(42));
        Collections.shuffle(shuffledLog, new Random(42));

        User ordered = rule().nextAssignee(FOUNDERS, DISHES, log);
        User shuffled = rule().nextAssignee(shuffledMembers, DISHES, shuffledLog);

        assertThat(shuffled.getId()).isEqualTo(ordered.getId());
    }

    @Test
    void nextAssignee_anyChore_returnsAMemberOfTheHouse() {
        List<ChoreCompletion> log = sampleLog();

        for (Chore chore : CHORES) {
            User picked = rule().nextAssignee(FOUNDERS, chore, log);

            assertThat(FOUNDERS).extracting(User::getId).contains(picked.getId());
        }
    }

    @Test
    void nextAssignee_houseWithoutMembers_throws() {
        assertThatThrownBy(() -> rule().nextAssignee(List.of(), DISHES, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A house needs at least one member to assign a chore");
    }

    @Test
    void nextAssignee_choreNeverDone_returnsFirstMemberInJoinOrder() {
        assertThat(coldStart(rule()).picked()).isEqualTo("Anna");
    }
}
