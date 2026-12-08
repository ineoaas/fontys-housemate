package org.example.housematesolution.Business.repositories;

import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.ChoreSwap;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChoreRepository {

    Optional<Chore> findById(UUID id);
    List<Chore> findByHouseId(UUID houseId);
    Chore save(Chore chore);

    // Oldest first
    List<ChoreCompletion> findCompletionsByChoreId(UUID choreId);
    // Oldest first
    List<ChoreCompletion> findCompletionsByHouseId(UUID houseId);
    ChoreCompletion saveCompletion(ChoreCompletion choreCompletion);

    boolean existsByHouseIdAndName(UUID houseId, String name);

    List<ChoreSwap> findSwaps(UUID choreId, LocalDateTime periodStart);
    ChoreSwap saveSwap(ChoreSwap choreSwap);
}
