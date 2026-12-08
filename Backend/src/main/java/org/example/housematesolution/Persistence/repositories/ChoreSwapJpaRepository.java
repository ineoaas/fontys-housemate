package org.example.housematesolution.Persistence.repositories;

import org.example.housematesolution.Persistence.entities.ChoreSwapEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ChoreSwapJpaRepository extends JpaRepository<ChoreSwapEntity, UUID> {

    List<ChoreSwapEntity> findByChoreIdAndPeriodStart(UUID choreId, LocalDateTime periodStart);
}
