package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.MediaUrl;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionDifficulty;
import com.joutio.game.domain.model.RoundStatus;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * Une manche de la partie servie. La question est figée à la création de la partie (contenus localisés, image,
 * difficulté) : la revue montre la question telle qu'elle a été jouée.
 *
 * @param answers      réponses des places, dans l'ordre d'arrivée
 * @param translations contenus de la question, par langue
 * @param shownAt      affichage de la question
 * @param revealAt     révélation prévue des réponses
 * @param revealedAt   révélation effective, départ du chrono
 * @param nextRoundAt  début prévu de la manche suivante, {@code null} après la dernière
 */
@QueryModel
@Builder(toBuilder = true)
public record GameRound(
        RoundIdentifier round,
        QuestionIdentifier questionId,
        Choice correctAnswer,
        QuestionContents translations,
        @Nullable MediaUrl imageUrl,
        @Nullable QuestionDifficulty difficulty,
        RoundStatus status,
        List<RoundAnswer> answers,
        @Nullable Instant shownAt,
        @Nullable Instant revealAt,
        @Nullable Instant revealedAt,
        @Nullable Instant answerDeadlineAt,
        @Nullable Instant closedAt,
        @Nullable Instant nextRoundAt
) {
}
