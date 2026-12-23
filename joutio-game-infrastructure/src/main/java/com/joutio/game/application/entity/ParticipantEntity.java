package com.joutio.game.application.entity;

import com.joutio.game.application.aggregate.GameAggregate;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.Rules;
import lombok.Getter;
import org.jmolecules.ddd.types.Entity;

/**
 * Un joueur assis à une place de la partie ({@link ParticipantIdentifier}) : son identité, son score et le bilan de ses réponses que
 * rapporte la fin de partie.
 */
@Getter
public class ParticipantEntity implements Entity<GameAggregate, ParticipantIdentifier> {

    private final ParticipantIdentifier id;
    private final PlayerIdentifier playerId;
    private final PlayerName playerName;
    private final PlayerType playerType;
    private int score;
    private int correctAnswers;
    private int fastAnswers;
    private int illustratedCorrectAnswers;

    public ParticipantEntity(ParticipantIdentifier id, PlayerIdentifier playerId, PlayerName playerName, PlayerType playerType) {
        this.id = id;
        this.playerId = playerId;
        this.playerName = playerName;
        this.playerType = playerType;
    }

    public boolean is(PlayerIdentifier playerId) {
        return this.playerId.equals(playerId);
    }

    /** Une réponse jugée : points, et bilan (juste, rapide, sur une question illustrée). */
    public void record(int points, boolean correct, long timeMs, boolean illustrated) {
        score += points;
        if (correct) {
            correctAnswers++;
            if (timeMs < Rules.FAST_ANSWER_SECONDS * 1000) {
                fastAnswers++;
            }
            if (illustrated) {
                illustratedCorrectAnswers++;
            }
        }
    }
}
