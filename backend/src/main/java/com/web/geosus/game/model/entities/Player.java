package com.web.geosus.game.model.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "player")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // secret token of player, authenticates for actions and subscribes private channel.
    @Column(nullable = false, unique = true)
    @Builder.Default
    @Setter
    private UUID token = UUID.randomUUID();

    @Column(nullable = false, unique = true, length = 30)
    private String name;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
