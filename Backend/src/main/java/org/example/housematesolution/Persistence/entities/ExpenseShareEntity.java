package org.example.housematesolution.Persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;

import java.util.UUID;

@Getter
@Entity
// One share per person per expense, also when a bug gets past the service
@Table(name = "expense_shares",
        uniqueConstraints = @UniqueConstraint(name = "uk_expense_shares_expense_user", columnNames = {"expense_id", "user_id"}))
public class ExpenseShareEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "expense_id")
    private ExpenseEntity expense;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(nullable = false)
    private long amountCents;

    // JPA needs an empty constructor to create objects from database rows
    protected ExpenseShareEntity() {
    }

    public ExpenseShareEntity(UUID id, ExpenseEntity expense, UserEntity user, long amountCents) {
        this.id = id;
        this.expense = expense;
        this.user = user;
        this.amountCents = amountCents;
    }

    public ExpenseShare toDomain() {
        return new ExpenseShare(id, user.toDomain(), amountCents);
    }
}
