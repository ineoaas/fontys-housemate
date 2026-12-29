package org.example.housematesolution.Business.services;

import org.example.housematesolution.Business.domain.expense.BalanceCalculator;
import org.example.housematesolution.Business.domain.expense.Debt;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.repositories.ExpenseRepository;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class BalanceService {

    private final ExpenseRepository expenseRepository;
    private final HouseRepository houseRepository;
    private final BalanceCalculator balanceCalculator = new BalanceCalculator();

    public BalanceService(ExpenseRepository expenseRepository, HouseRepository houseRepository) {
        this.expenseRepository = expenseRepository;
        this.houseRepository = houseRepository;
    }

    public List<Debt> getBalances(UUID houseId) {
        if (!houseRepository.existsById(houseId)) {
            throw new HouseNotFoundException(houseId);
        }
        return balanceCalculator.calculate(expenseRepository.findByHouseId(houseId));
    }
}
