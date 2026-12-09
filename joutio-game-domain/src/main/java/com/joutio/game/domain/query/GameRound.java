package com.joutio.game.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.microservice.core.domain.model.i18n.Language;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;
import java.util.Map;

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
        Map<Language, QuestionContent> translations,
        @Nullable String imageUrl,
        @Nullable String difficulty,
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
