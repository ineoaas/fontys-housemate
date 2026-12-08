package org.example.housematesolution.Business.exceptions;

import java.time.LocalDateTime;

public class ChoreAlreadyDoneException extends RuntimeException {

    public ChoreAlreadyDoneException(String choreName, LocalDateTime dueAt) {
        super("Chore " + choreName + " is already done for the period ending " + dueAt);
    }
}
