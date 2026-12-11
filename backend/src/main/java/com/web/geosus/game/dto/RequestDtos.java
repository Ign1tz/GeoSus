package com.web.geosus.game.dto;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RequestDtos {

    public record AuthRequest(String name, String password) {
    }

    public record SubmitGuessRequest(String text) {
    }

    public record SubmitVoteRequest(UUID targetPlayerId) {
    }
}
