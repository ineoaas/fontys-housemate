package org.example.housematesolution.Presentation.dtos;

import org.example.housematesolution.Business.domain.HousemateCredits;

import java.util.UUID;

public record HousemateCreditsResponse(UUID id, String name, long credits) {

    public static HousemateCreditsResponse fromDomain(HousemateCredits credits) {
        return new HousemateCreditsResponse(
                credits.housemate().getId(), credits.housemate().getName(), credits.credits());
    }
}
