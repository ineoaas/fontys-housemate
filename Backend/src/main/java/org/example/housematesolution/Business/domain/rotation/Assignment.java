package org.example.housematesolution.Business.domain.rotation;

import org.example.housematesolution.Business.domain.User;

// Who does a chore next and why. timesDone is how often they really did this chore
// (without the newcomer baseline), so it can be shown to the house as is.
public record Assignment(User assignee, AssignmentReason reason, long timesDone) {

    public Assignment withReason(AssignmentReason newReason) {
        return new Assignment(assignee, newReason, timesDone);
    }
}
