package org.example.housematesolution.Business.exceptions;

import java.util.UUID;

public class ChoreNotFoundException extends RuntimeException {

    public ChoreNotFoundException(UUID id) {
        super("No chore found with id: " + id);
    }
}
