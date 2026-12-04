package com.web.geosus.game.model.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "guess")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Guess {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "match_id")
    private GameMatch gameMatch;

    @ManyToOne(optional = false)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(name = "round_number", nullable = false)
    private int round;

    @Column(name = "guess_text", nullable = false, length = 50)
    private String text;

    @Column(nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
