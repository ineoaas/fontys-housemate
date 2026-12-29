package org.example.housematesolution.Business.exceptions;

import java.util.UUID;

public class HousemateNotFoundException extends RuntimeException {

    public HousemateNotFoundException(UUID id) {
        super("No current housemate found with id: " + id);
    }
}
