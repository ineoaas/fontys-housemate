package org.example.housematesolution.Persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.example.housematesolution.Business.domain.ChoreSwap;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
// The index makes "the swaps of a chore in this period" fast
@Table(name = "chore_swaps",
        indexes = @Index(name = "idx_chore_swaps_chore_period_start", columnList = "chore_id, period_start"))
public class ChoreSwapEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "chore_id")
    private ChoreEntity chore;

    @ManyToOne(optional = false)
    @JoinColumn(name = "requested_by_id")
    private UserEntity requestedBy;

    @Column(nullable = false)
    private LocalDateTime periodStart;

    @Column(nullable = false)
    private LocalDateTime requestedAt;

    // JPA needs an empty constructor to create objects from database rows
    protected ChoreSwapEntity() {
    }

    public ChoreSwapEntity(UUID id, ChoreEntity chore, UserEntity requestedBy,
                           LocalDateTime periodStart, LocalDateTime requestedAt) {
        this.id = id;
        this.chore = chore;
        this.requestedBy = requestedBy;
        this.periodStart = periodStart;
        this.requestedAt = requestedAt;
    }

    public static ChoreSwapEntity fromDomain(ChoreSwap swap) {
        return new ChoreSwapEntity(
                swap.getId(),
                ChoreEntity.fromDomain(swap.getChore()),
                UserEntity.fromDomain(swap.getRequestedBy()),
                swap.getPeriodStart(),
                swap.getRequestedAt());
    }

    public ChoreSwap toDomain() {
        return new ChoreSwap(id, chore.toDomain(), requestedBy.toDomain(), periodStart, requestedAt);
    }
}
