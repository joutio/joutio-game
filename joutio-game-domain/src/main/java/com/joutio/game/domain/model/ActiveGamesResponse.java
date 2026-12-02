package com.joutio.game.domain.model;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * Les parties en cours d'un joueur ({@link com.joutio.game.domain.query.GameQuery.GetActiveGamesQuery}), les plus
 * récentes d'abord : bannière « Rejoindre ». Tenue à jour par les {@link ActiveGamesEventResponse}.
 *
 * @param version compteur de la liste du joueur
 */
public record ActiveGamesResponse(String playerId, List<ActiveGameResponse> games, long version) {

    /**
     * Une partie en cours vue par l'un de ses joueurs.
     *
     * @param opponentId   adversaire (le compte système pour un entraînement), {@code null} s'il n'y en a pas
     * @param opponentType joueur ou bot
     */
    public record ActiveGameResponse(String gameId, String topicId, @Nullable String opponentId,
                                     GamePlayerType opponentType, Instant createdAt) {

        public static ActiveGameResponse of(Game game, String playerId) {
            return new ActiveGameResponse(game.gameId(), game.topicId(),
                    playerId.equals(game.player1Id()) ? game.player2Id() : game.player1Id(),
                    game.opponent(), game.createdAt());
        }
    }
}
