package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import com.joutio.game.domain.model.PlayerType;
import org.jspecify.annotations.Nullable;

/**
 * Un joueur de la partie servie, à sa place.
 *
 * @param progress Elo du joueur au début de la partie, {@code null} s'il n'a pas été fourni
 * @param score    points cumulés sur les manches répondues
 */
@QueryModel
public record GameParticipant(
        ParticipantIdentifier participantId,
        PlayerIdentifier playerId,
        PlayerName name,
        PlayerType type,
        @Nullable PlayerProgressSnapshot progress,
        int score
) {

    public GameParticipant withScore(int score) {
        return new GameParticipant(participantId, playerId, name, type, progress, score);
    }
}
