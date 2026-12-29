package org.example.housematesolution.Persistence.repositories;


import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.ChoreSwap;
import org.example.housematesolution.Business.repositories.ChoreRepository;
import org.example.housematesolution.Persistence.entities.ChoreCompletionEntity;
import org.example.housematesolution.Persistence.entities.ChoreEntity;
import org.example.housematesolution.Persistence.entities.ChoreSwapEntity;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ChoreRepositoryImpl implements ChoreRepository {

    private final ChoreJpaRepository jpa;
    private final ChoreCompletionJpaRepository completionJpa;
    private final ChoreSwapJpaRepository swapJpa;

    public ChoreRepositoryImpl(ChoreJpaRepository jpa, ChoreCompletionJpaRepository completionJpa,
                               ChoreSwapJpaRepository swapJpa) {
        this.jpa = jpa;
        this.completionJpa = completionJpa;
        this.swapJpa = swapJpa;
    }

    @Override
    public Optional<Chore> findById(UUID id) {
        Optional<ChoreEntity> choreEntity = jpa.findById(id);

        if (choreEntity.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(choreEntity.get().toDomain());
    }

    @Override
    public List<Chore> findByHouseId(UUID houseId) {
        List<ChoreEntity> choreEntities = jpa.findByHouseId(houseId);

        List<Chore> chore = new ArrayList<>();
        for (ChoreEntity choreEntity : choreEntities) {
            chore.add(choreEntity.toDomain());
        }
        return chore;
    }

    @Override
    public Chore save(Chore chore) {
        ChoreEntity choreEntity = ChoreEntity.fromDomain(chore);
        ChoreEntity savedEntity = jpa.save(choreEntity);
        return savedEntity.toDomain();
    }

    @Override
    public List<ChoreCompletion> findCompletionsByChoreId(UUID choreId) {
        List<ChoreCompletionEntity> completionEntities = completionJpa.findByChoreIdOrderByCompletedAtAsc(choreId);

        List<ChoreCompletion> completions = new ArrayList<>();
        for (ChoreCompletionEntity completionEntity : completionEntities) {
            completions.add(completionEntity.toDomain());
        }
        return completions;
    }

    @Override
    public List<ChoreCompletion> findCompletionsByHouseId(UUID houseId) {
        List<ChoreCompletionEntity> completionEntities = completionJpa.findByHouseIdOrderByCompletedAtAsc(houseId);

        List<ChoreCompletion> completions = new ArrayList<>();
        for (ChoreCompletionEntity completionEntity : completionEntities) {
            completions.add(completionEntity.toDomain());
        }
        return completions;
    }

    // A filter that is null adds no condition, so Postgres never has to guess the type of a null parameter
    @Override
    public List<ChoreCompletion> findCompletionHistory(UUID houseId, UUID choreId, UUID doneById) {
        Specification<ChoreCompletionEntity> spec =
                (root, query, cb) -> cb.equal(root.get("house").get("id"), houseId);
        if (choreId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("chore").get("id"), choreId));
        }
        if (doneById != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("doneBy").get("id"), doneById));
        }

        List<ChoreCompletion> completions = new ArrayList<>();
        for (ChoreCompletionEntity completionEntity : completionJpa.findAll(spec, Sort.by(Sort.Direction.DESC, "completedAt"))) {
            completions.add(completionEntity.toDomain());
        }
        return completions;
    }

    @Override
    public ChoreCompletion saveCompletion(ChoreCompletion choreCompletion) {
        ChoreCompletionEntity completionEntity = ChoreCompletionEntity.fromDomain(choreCompletion);
        ChoreCompletionEntity savedEntity = completionJpa.save(completionEntity);
        return savedEntity.toDomain();
    }

    @Override
    public boolean existsByHouseIdAndName(UUID houseId, String name) {
        return jpa.existsByHouseIdAndName(houseId, name);
    }

    @Override
    public List<ChoreSwap> findSwaps(UUID choreId, LocalDateTime periodStart) {
        List<ChoreSwap> swaps = new ArrayList<>();
        for (ChoreSwapEntity swapEntity : swapJpa.findByChoreIdAndPeriodStart(choreId, periodStart)) {
            swaps.add(swapEntity.toDomain());
        }
        return swaps;
    }

    @Override
    public ChoreSwap saveSwap(ChoreSwap choreSwap) {
        return swapJpa.save(ChoreSwapEntity.fromDomain(choreSwap)).toDomain();
    }
}
