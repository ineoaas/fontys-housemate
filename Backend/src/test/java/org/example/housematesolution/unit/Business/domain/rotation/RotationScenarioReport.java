package org.example.housematesolution.unit.Business.domain.rotation;

import org.example.housematesolution.Business.domain.rotation.ChoreRotationRule;
import org.example.housematesolution.Business.domain.rotation.LeastCountPerChoreRule;
import org.example.housematesolution.Business.domain.rotation.LeastEffortRule;
import org.example.housematesolution.Business.domain.rotation.StrictRoundRobinRule;

import java.util.List;

import static org.example.housematesolution.unit.Business.domain.rotation.RotationScenarios.*;

// Not a test: prints a markdown table of every scenario for every variant, for the research document.
// Run main() from the IDE. The numbers it prints are checked by the *RuleTests classes.
final class RotationScenarioReport {

    private RotationScenarioReport() {
    }

    public static void main(String[] args) {
        List<ChoreRotationRule> rules =
                List.of(new StrictRoundRobinRule(), new LeastCountPerChoreRule(), new LeastEffortRule());

        StringBuilder table = new StringBuilder(
                "| Scenario | Variant | Result | Max gap (count) | Max gap (effort) |\n|---|---|---|---|---|\n");
        for (String scenario : SCENARIOS) {
            for (ChoreRotationRule rule : rules) {
                ScenarioResult result = run(scenario, rule);
                table.append("| ").append(scenario)
                        .append(" | ").append(rule.name())
                        .append(" | ").append(result.summary())
                        .append(" | ").append(result.maxCountGap())
                        .append(" | ").append(result.maxEffortGap())
                        .append(" |\n");
            }
        }
        System.out.println(table);
    }
}
