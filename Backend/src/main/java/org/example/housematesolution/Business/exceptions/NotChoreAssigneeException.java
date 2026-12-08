package org.example.housematesolution.Business.exceptions;

public class NotChoreAssigneeException extends RuntimeException {

    public NotChoreAssigneeException(String choreName) {
        super("Only the current assignee can ask to swap chore: " + choreName);
    }
}
