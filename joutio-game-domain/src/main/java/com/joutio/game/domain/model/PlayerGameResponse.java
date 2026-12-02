package com.joutio.game.domain.model;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une partie de l'historique d'un joueur, vue par lui ({@link com.joutio.game.domain.query.GameQuery.GetPlayerHistoryQuery}) :
 * des ids pour le sujet et l'adversaire, l'issue et les scores orientés. Aucune question.
 *
 * @param opponentId adversaire, {@code null} s'il n'y en a pas encore
 * @param playedAt   fin de la partie, sinon sa création
 */
public record PlayerGameResponse(
        String gameId,
        String topicId,
        @Nullable String opponentId,
        GamePlayerType opponentType,
        Outcome outcome,
        int myScore,
        int opponentScore,
        Instant playedAt
) {

    public enum Outcome {
        WIN,
        LOSS,
        DRAW,
        IN_PROGRESS,
        CANCELLED
    }

    public static PlayerGameResponse of(Game game, String playerId) {
        boolean first = game.player1Id().equals(playerId);
        return new PlayerGameResponse(
                game.gameId(),
                game.topicId(),
                first ? game.player2Id() : game.player1Id(),
                game.opponent(),
                outcome(game, playerId),
                first ? game.player1Score() : game.player2Score(),
                first ? game.player2Score() : game.player1Score(),
                game.endedAt() != null ? game.endedAt() : game.createdAt());
    }

    private static Outcome outcome(Game game, String playerId) {
        return switch (game.status()) {
            case IN_PROGRESS -> Outcome.IN_PROGRESS;
            case CANCELED -> Outcome.CANCELLED;
            case FINISHED -> game.winnerId() == null ? Outcome.DRAW
                    : game.winnerId().equals(playerId) ? Outcome.WIN : Outcome.LOSS;
        };
    }
}
