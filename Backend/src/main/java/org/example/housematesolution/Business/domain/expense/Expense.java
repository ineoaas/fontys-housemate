package org.example.housematesolution.Business.domain.expense;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class Expense {

    private UUID id;
    private String description;
    // Whole cents, because decimals like 0.1 can't be stored exactly in a double
    private long amountCents;
    private ExpenseCategory category;
    private LocalDateTime spentAt;
    private House house;
    private User paidBy;
    private List<ExpenseShare> shares;

    public Expense(UUID id, String description, long amountCents, ExpenseCategory category,
                   LocalDateTime spentAt, House house, User paidBy, List<ExpenseShare> shares) {
        // The balances are only right when no cent is lost or paid twice
        long sharesTotal = shares.stream().mapToLong(ExpenseShare::getAmountCents).sum();
        if (sharesTotal != amountCents) {
            throw new IllegalArgumentException(
                    "The shares add up to " + sharesTotal + " cents, but the expense is " + amountCents + " cents");
        }
        this.id = id;
        this.description = description;
        this.amountCents = amountCents;
        this.category = category;
        this.spentAt = spentAt;
        this.house = house;
        this.paidBy = paidBy;
        this.shares = List.copyOf(shares);
    }

    public UUID getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public LocalDateTime getSpentAt() {
        return spentAt;
    }

    public House getHouse() {
        return house;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public List<ExpenseShare> getShares() {
        return shares;
    }
}
