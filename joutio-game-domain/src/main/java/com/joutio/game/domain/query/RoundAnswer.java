package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.model.Choice;
import org.jspecify.annotations.Nullable;

/**
 * La réponse d'une place à une manche.
 *
 * @param choice choix du joueur, {@code null} s'il n'a pas répondu avant l'échéance
 * @param points points gagnés, vitesse comprise
 * @param timeMs temps retenu depuis la révélation des réponses
 */
@QueryModel
public record RoundAnswer(
        ParticipantIdentifier participantId,
        @Nullable Choice choice,
        int points,
        long timeMs
) {
}
