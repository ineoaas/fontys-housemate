package org.example.housematesolution.Presentation.controllers;

import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.dtos.HousemateCreditsResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// Its own controller so HouseController doesn't need ChoreService
@RestController
public class CreditsController {

    private final ChoreService choreService;

    public CreditsController(ChoreService choreService) {
        this.choreService = choreService;
    }

    @GetMapping("/houses/{houseId}/credits")
    public List<HousemateCreditsResponse> getCredits(@PathVariable UUID houseId) {
        return choreService.getCredits(houseId).stream()
                .map(HousemateCreditsResponse::fromDomain)
                .toList();
    }
}
