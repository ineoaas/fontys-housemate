package org.example.housematesolution.Business.domain.rotation;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.User;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Variant B: the member with the fewest completions of THIS chore
public class LeastCountPerChoreRule implements ChoreRotationRule {

    @Override
    public String name() {
        return "B least count per chore";
    }

    @Override
    public User nextAssignee(List<User> members, Chore chore, List<ChoreCompletion> completions) {
        return assign(members, chore, completions).assignee();
    }

    // Same choice as nextAssignee, plus the first ranking step that put the assignee ahead of the runner-up
    public Assignment assign(List<User> members, Chore chore, List<ChoreCompletion> completions) {
        List<User> order = RotationLoads.inJoinOrder(members);
        List<RotationLoads.RankingStep> steps = rankingSteps(order, chore, completions);
        Comparator<User> nextFirst = RotationLoads.combined(steps);

        List<User> ranked = order.stream().sorted(nextFirst).toList();
        User assignee = ranked.get(0);
        long timesDone = completions.stream()
                .filter(RotationLoads.sameChore(chore))
                .filter(completion -> RotationLoads.doneBy(completion, assignee))
                .count();

        if (ranked.size() == 1) {
            return new Assignment(assignee, AssignmentReason.ONLY_CANDIDATE, timesDone);
        }
        User runnerUp = ranked.get(1);
        AssignmentReason reason = steps.stream()
                .filter(step -> step.order().compare(assignee, runnerUp) != 0)
                .map(RotationLoads.RankingStep::reason)
                .findFirst()
                .orElseThrow(); // the last step ends on the unique id, so two members never tie on every step
        return new Assignment(assignee, reason, timesDone);
    }

    private static List<RotationLoads.RankingStep> rankingSteps(List<User> order, Chore chore,
                                                                List<ChoreCompletion> completions) {
        Map<UUID, Integer> choreCount = RotationLoads.baselinedLoads(
                order, completions, RotationLoads.sameChore(chore), completion -> 1);

        List<RotationLoads.RankingStep> steps = new ArrayList<>();
        steps.add(new RotationLoads.RankingStep(AssignmentReason.FEWEST_OF_THIS_CHORE,
                Comparator.comparingInt(member -> choreCount.get(member.getId()))));
        steps.addAll(RotationLoads.tieBreakSteps(order, chore, completions));
        return steps;
    }
}
