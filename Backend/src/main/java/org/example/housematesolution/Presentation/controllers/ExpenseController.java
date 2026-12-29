package org.example.housematesolution.Presentation.controllers;

import jakarta.validation.Valid;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.services.ExpenseService;
import org.example.housematesolution.Presentation.dtos.CreateExpenseRequest;
import org.example.housematesolution.Presentation.dtos.CustomShareRequest;
import org.example.housematesolution.Presentation.dtos.ExpenseResponse;
import org.example.housematesolution.Presentation.websocket.ExpenseNotifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/houses/{houseId}/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final ExpenseNotifier expenseNotifier;

    public ExpenseController(ExpenseService expenseService, ExpenseNotifier expenseNotifier) {
        this.expenseService = expenseService;
        this.expenseNotifier = expenseNotifier;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse createExpense(@PathVariable UUID houseId,
                                         @Valid @RequestBody CreateExpenseRequest request) {
        Expense expense = save(houseId, request);
        // After the service, so the expense is saved before the browsers reload
        expenseNotifier.expensesChanged(houseId);
        return ExpenseResponse.fromDomain(expense);
    }

    private Expense save(UUID houseId, CreateExpenseRequest request) {
        if (request.customShares() == null) {
            return expenseService.createExpense(houseId, request.description(), request.amountCents(),
                    request.category(), request.paidById(), request.participantIds());
        }
        return expenseService.createCustomExpense(houseId, request.description(), request.amountCents(),
                request.category(), request.paidById(),
                request.customShares().stream().map(CustomShareRequest::toDomain).toList());
    }

    // Newest first
    @GetMapping
    public List<ExpenseResponse> getExpenses(@PathVariable UUID houseId) {
        return expenseService.getExpenses(houseId).stream()
                .map(ExpenseResponse::fromDomain)
                .toList();
    }
}
