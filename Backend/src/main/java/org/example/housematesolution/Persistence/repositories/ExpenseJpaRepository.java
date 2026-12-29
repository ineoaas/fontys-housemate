package org.example.housematesolution.Persistence.repositories;

import org.example.housematesolution.Persistence.entities.ExpenseEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExpenseJpaRepository extends JpaRepository<ExpenseEntity, UUID> {

    // Joins the people and shares into the same query, so a long list doesn't run a query per expense
    @EntityGraph(attributePaths = {"house", "paidBy", "shares", "shares.user"})
    List<ExpenseEntity> findByHouseIdOrderBySpentAtDesc(UUID houseId);
}
