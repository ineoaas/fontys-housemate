package org.example.housematesolution.Persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.example.housematesolution.Business.domain.User;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    // Many users can live in one house
    @ManyToOne(optional = false)
    @JoinColumn(name = "house_id")
    private HouseEntity house;

    // Set by Hibernate when the user is first saved; chore rotation needs the join order.
    // @CreationTimestamp makes the column NOT NULL, so the default lets ddl-auto add it to a users table that already has rows (they get the time of the update as their join time)
    @CreationTimestamp
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(updatable = false)
    private LocalDateTime joinedAt;

    private LocalDateTime movedOutAt;

    // JPA needs an empty constructor to create objects from database rows
    protected UserEntity() {
    }

    public UserEntity(UUID id, String name, String email, HouseEntity house) {
        this(id, name, email, house, null, null);
    }

    public UserEntity(UUID id, String name, String email, HouseEntity house,
                      LocalDateTime joinedAt, LocalDateTime movedOutAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.house = house;
        this.joinedAt = joinedAt;
        this.movedOutAt = movedOutAt;
    }

    public static UserEntity fromDomain(User user) {
        HouseEntity houseEntity = HouseEntity.fromDomain(user.getHouse());
        return new UserEntity(user.getId(), user.getName(), user.getEmail(), houseEntity,
                user.getJoinedAt(), user.getMovedOutAt());
    }

    public User toDomain() {
        return new User(id, name, email, house.toDomain(), joinedAt, movedOutAt);
    }

}
