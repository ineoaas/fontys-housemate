package org.example.housematesolution.Persistence.entities;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import org.example.housematesolution.Business.domain.JoinOrder;
import org.example.housematesolution.Business.domain.expense.Expense;
import org.example.housematesolution.Business.domain.expense.ExpenseCategory;
import org.example.housematesolution.Business.domain.expense.ExpenseShare;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
// The index makes "all expenses of a house, newest first" fast
@Table(name = "expenses",
        indexes = @Index(name = "idx_expenses_house_spent_at", columnList = "house_id, spent_at"),
        check = @CheckConstraint(name = "expenses_amount_positive", constraint = "amount_cents > 0"))
public class ExpenseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String description;

    @Column(nullable = false)
    private long amountCents;

    // A String, because ddl-auto=update never adds a new category to the check of an enum column
    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDateTime spentAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "house_id")
    private HouseEntity house;

    @ManyToOne(optional = false)
    @JoinColumn(name = "paid_by_id")
    private UserEntity paidBy;

    // Cascade saves the shares together with their expense
    @OneToMany(mappedBy = "expense", cascade = CascadeType.PERSIST)
    private List<ExpenseShareEntity> shares = new ArrayList<>();

    // JPA needs an empty constructor to create objects from database rows
    protected ExpenseEntity() {
    }

    public ExpenseEntity(UUID id, String description, long amountCents, String category,
                         LocalDateTime spentAt, HouseEntity house, UserEntity paidBy) {
        this.id = id;
        this.description = description;
        this.amountCents = amountCents;
        this.category = category;
        this.spentAt = spentAt;
        this.house = house;
        this.paidBy = paidBy;
    }

    public static ExpenseEntity fromDomain(Expense expense) {
        ExpenseEntity entity = new ExpenseEntity(
                expense.getId(),
                expense.getDescription(),
                expense.getAmountCents(),
                expense.getCategory().name(),
                expense.getSpentAt(),
                HouseEntity.fromDomain(expense.getHouse()),
                UserEntity.fromDomain(expense.getPaidBy()));
        for (ExpenseShare share : expense.getShares()) {
            entity.shares.add(new ExpenseShareEntity(share.getId(), entity,
                    UserEntity.fromDomain(share.getUser()), share.getAmountCents()));
        }
        return entity;
    }

    public Expense toDomain() {
        // The database returns the shares in any order
        List<ExpenseShare> sharesInJoinOrder = shares.stream()
                .map(ExpenseShareEntity::toDomain)
                .sorted(Comparator.comparing(ExpenseShare::getUser, JoinOrder.JOIN_ORDER))
                .toList();
        return new Expense(id, description, amountCents, ExpenseCategory.valueOf(category),
                spentAt, house.toDomain(), paidBy.toDomain(), sharesInJoinOrder);
    }
}
