package org.example.housematesolution.Business.exceptions;

// Thrown when an email and join code do not belong to the same housemate
public class InvalidLoginException extends RuntimeException {

    public InvalidLoginException() {
        super("No housemate found with that email and join code.");
    }
}
