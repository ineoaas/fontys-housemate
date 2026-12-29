package org.example.housematesolution.Business.exceptions;

public class NoSwapCandidateException extends RuntimeException {

    public NoSwapCandidateException(String choreName) {
        super("Every other housemate already swapped chore " + choreName + " this period");
    }
}
