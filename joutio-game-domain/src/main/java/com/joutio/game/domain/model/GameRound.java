package com.joutio.game.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * Manche d'une partie : la question est un <b>snapshot</b> figé à la création de la partie (réponses, traductions,
 * image, difficulté), la question a pu changer dans theme depuis. Les instants sont ceux des événements de la manche :
 * affichage ({@code shownAt}), révélation prévue puis effective ({@code revealAt}, {@code revealedAt}), échéance,
 * clôture et début de la manche suivante ({@code nextRoundAt}).
 */
@Builder(toBuilder = true)
public record GameRound(
        GameRoundType round,
        String questionId,
        String questionText,
        GameQuestionChoice correctAnswer,
        @Nullable GameQuestionChoice player1Choice,
        int player1Points,
        @Nullable Long player1TimeMs,
        @Nullable GameQuestionChoice player2Choice,
        int player2Points,
        @Nullable Long player2TimeMs,
        GameRoundStatus status,
        @Nullable Instant shownAt,
        @Nullable Instant revealAt,
        @Nullable Instant revealedAt,
        @Nullable Instant answerDeadlineAt,
        @Nullable Instant closedAt,
        @Nullable Instant nextRoundAt,
        /** Réponses (repli FR), clé = choix (A-D). */
        Map<GameQuestionChoice, String> answers,
        /** Contenus localisés (clé = langue). */
        Map<Language, GameQuestionContent> translations,
        @Nullable String imageUrl,
        /** Description de l'image (repli FR). */
        @Nullable String imageAlt,
        @Nullable String difficulty
) {
}
