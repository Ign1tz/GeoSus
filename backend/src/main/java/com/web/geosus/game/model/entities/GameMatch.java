package com.web.geosus.game.model.entities;

import com.web.geosus.game.model.enums.MatchStatus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "game_match")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID voiceRoomId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MatchStatus status = MatchStatus.GUESSING;

    @Column(name = "current_round", nullable = false)
    @Builder.Default
    private int currentRound = 1;

    @Column(name = "current_turn", nullable = false)
    @Builder.Default
    private int currentTurn = 0;

    @Column(name = "max_rounds", nullable = false)
    private int maxRounds;

    // Mapillary-Thumbnail-URLs sind signiert und deutlich laenger als 255 Zeichen
    @Column(nullable = false, length = 2048)
    private String imageUrl;

    @Column(nullable = false, length = 2048)
    private String imposterImageUrl;

    @Column(nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Version
    private long version;

    @Column(name = "eliminated_player_id")
    private UUID eliminatedPlayerId;
}
