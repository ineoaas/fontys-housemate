package org.example.housematesolution.Presentation.controllers;

import org.example.housematesolution.Business.services.BalanceService;
import org.example.housematesolution.Presentation.dtos.DebtResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    // One debt per pair of housemates; a pair that is square is not in the list
    @GetMapping("/houses/{houseId}/balances")
    public List<DebtResponse> getBalances(@PathVariable UUID houseId) {
        return balanceService.getBalances(houseId).stream()
                .map(DebtResponse::fromDomain)
                .toList();
    }
}
