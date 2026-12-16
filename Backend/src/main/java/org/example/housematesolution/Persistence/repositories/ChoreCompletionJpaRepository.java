package org.example.housematesolution.Persistence.repositories;

import org.example.housematesolution.Persistence.entities.ChoreCompletionEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface ChoreCompletionJpaRepository extends JpaRepository<ChoreCompletionEntity, UUID>,
        JpaSpecificationExecutor<ChoreCompletionEntity> {

    List<ChoreCompletionEntity> findByChoreIdOrderByCompletedAtAsc(UUID choreId);

    List<ChoreCompletionEntity> findByHouseIdOrderByCompletedAtAsc(UUID houseId);

    // Joins the chore and people into the same query, so a long history doesn't run a query per row
    @Override
    @EntityGraph(attributePaths = {"chore", "house", "doneBy", "assignedTo"})
    List<ChoreCompletionEntity> findAll(Specification<ChoreCompletionEntity> spec, Sort sort);
}
