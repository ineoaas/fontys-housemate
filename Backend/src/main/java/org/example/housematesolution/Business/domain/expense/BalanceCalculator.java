package org.example.housematesolution.Business.domain.expense;

import org.example.housematesolution.Business.domain.JoinOrder;
import org.example.housematesolution.Business.domain.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Works out who owes who from the stored shares, so a balance is never stored itself
public class BalanceCalculator {

    // One debt per pair, in join order; pairs that are square are left out.
    // Debts are not simplified across more people, so each one can be traced to real expenses.
    public List<Debt> calculate(List<Expense> expenses) {
        List<User> people = peopleIn(expenses);

        List<Debt> debts = new ArrayList<>();
        for (int i = 0; i < people.size(); i++) {
            for (int j = i + 1; j < people.size(); j++) {
                User first = people.get(i);
                User second = people.get(j);
                long firstOwesSecond = owed(first, second, expenses) - owed(second, first, expenses);
                if (firstOwesSecond > 0) {
                    debts.add(new Debt(first, second, firstOwesSecond));
                } else if (firstOwesSecond < 0) {
                    debts.add(new Debt(second, first, -firstOwesSecond));
                }
            }
        }
        return debts;
    }

    // From the expenses, not the member list, so a debt stays when someone moves out
    private static List<User> peopleIn(List<Expense> expenses) {
        Map<UUID, User> people = new HashMap<>();
        for (Expense expense : expenses) {
            people.put(expense.getPaidBy().getId(), expense.getPaidBy());
            for (ExpenseShare share : expense.getShares()) {
                people.put(share.getUser().getId(), share.getUser());
            }
        }
        return people.values().stream().sorted(JoinOrder.JOIN_ORDER).toList();
    }

    // Everything debtor had a share in while payer paid the shop
    private static long owed(User debtor, User payer, List<Expense> expenses) {
        return expenses.stream()
                .filter(expense -> expense.getPaidBy().getId().equals(payer.getId()))
                .flatMap(expense -> expense.getShares().stream())
                .filter(share -> share.getUser().getId().equals(debtor.getId()))
                .mapToLong(ExpenseShare::getAmountCents)
                .sum();
    }
}
