package com.joutio.game.domain.model;

import com.joutio.game.domain.exception.GameExceptions;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

import static java.util.Objects.isNull;

/**
 * Résultat d'une partie vu par l'un de ses joueurs ({@link com.joutio.game.domain.query.GameQuery.GetGameResultQuery}) :
 * scores, détail des points et manches closes orientés vers le lecteur, avec des ids pour le sujet et l'adversaire.
 * Ne change plus une fois la partie terminée ; le client compose le sujet, l'adversaire et la récompense (profile).
 *
 * @param opponentId     adversaire (le compte système pour un entraînement), {@code null} s'il n'y en a pas
 * @param winnerId       vainqueur, {@code null} pour un nul ou une partie annulée
 * @param botDifficulty  difficulté du bot, {@code null} pour un duel entre joueurs
 * @param rating         Elo du lecteur à la création de la partie
 * @param opponentRating Elo de l'adversaire à la création de la partie
 * @param rounds         manches closes, dans l'ordre, avec la question telle qu'elle a été jouée
 */
public record GameResultResponse(
        String gameId,
        String topicId,
        String playerId,
        @Nullable String opponentId,
        GameStatus status,
        int myScore,
        int opponentScore,
        @Nullable String winnerId,
        boolean botGame,
        @Nullable BotDifficulty botDifficulty,
        int basePoints,
        int speedBonus,
        int correctAnswers,
        int fastAnswers,
        int answeredRounds,
        int totalRounds,
        @Nullable Integer rating,
        @Nullable Integer opponentRating,
        List<RoundResponse> rounds
) {

    /**
     * Une manche close, orientée vers le lecteur.
     *
     * @param answers        réponses dans la langue source (repli FR)
     * @param translations   contenus par langue
     * @param myAnswer       réponse du lecteur, {@code null} sans réponse
     * @param opponentAnswer réponse de l'adversaire, {@code null} sans réponse
     */
    public record RoundResponse(
            GameRoundType round,
            String questionId,
            String questionText,
            Map<GameQuestionChoice, String> answers,
            Map<Language, GameQuestionContent> translations,
            @Nullable String imageUrl,
            @Nullable String imageAlt,
            boolean bonus,
            GameQuestionChoice correctAnswer,
            @Nullable AnswerResponse myAnswer,
            @Nullable AnswerResponse opponentAnswer
    ) {
    }

    /** Une réponse : choix, justesse, points et temps retenu. */
    public record AnswerResponse(GameQuestionChoice choice, boolean correct, int points, long timeMs) {
    }

    /**
     * Le résultat de {@code game} vu par {@code playerId}.
     *
     * @throws GameExceptions.GameAccessDeniedProblem si le lecteur n'a pas joué la partie
     */
    public static GameResultResponse of(Game game, String playerId) {
        boolean isPlayer1 = playerId.equals(game.player1Id());
        if (!isPlayer1 && !playerId.equals(game.player2Id())) {
            throw new GameExceptions.GameAccessDeniedProblem(game.gameId(), playerId);
        }

        int basePoints = 0;
        int speedBonus = 0;
        int correctAnswers = 0;
        int fastAnswers = 0;
        int answeredRounds = 0;
        for (GameRound round : game.rounds()) {
            GameQuestionChoice choice = isPlayer1 ? round.player1Choice() : round.player2Choice();
            if (isNull(choice)) {
                continue;
            }
            answeredRounds++;
            if (choice != round.correctAnswer()) {
                continue;
            }
            int points = isPlayer1 ? round.player1Points() : round.player2Points();
            Long timeMs = isPlayer1 ? round.player1TimeMs() : round.player2TimeMs();
            correctAnswers++;
            int roundBasePoints = GameRules.getBasePoints(round.round().isBonus());
            basePoints += roundBasePoints;
            speedBonus += Math.max(0, points - roundBasePoints);
            if (!isNull(timeMs) && timeMs < GameRules.FAST_ANSWER_SECONDS * 1000) {
                fastAnswers++;
            }
        }

        PlayerProgressSnapshot mine = isPlayer1 ? game.player1Progress() : game.player2Progress();
        PlayerProgressSnapshot theirs = isPlayer1 ? game.player2Progress() : game.player1Progress();
        return new GameResultResponse(
                game.gameId(),
                game.topicId(),
                playerId,
                isPlayer1 ? game.player2Id() : game.player1Id(),
                game.status(),
                isPlayer1 ? game.player1Score() : game.player2Score(),
                isPlayer1 ? game.player2Score() : game.player1Score(),
                game.winnerId(),
                GamePlayerType.BOT.equals(game.opponent()),
                game.botDifficulty(),
                basePoints,
                speedBonus,
                correctAnswers,
                fastAnswers,
                answeredRounds,
                game.rounds().size(),
                mine == null ? null : mine.rating(),
                theirs == null ? null : theirs.rating(),
                game.rounds().stream()
                        .filter(round -> round.status() == GameRoundStatus.CLOSED)
                        .map(round -> round(round, isPlayer1))
                        .toList());
    }

    private static RoundResponse round(GameRound round, boolean isPlayer1) {
        return new RoundResponse(
                round.round(),
                round.questionId(),
                round.questionText(),
                round.answers() == null ? Map.of() : round.answers(),
                round.translations() == null ? Map.of() : round.translations(),
                round.imageUrl(),
                round.imageAlt(),
                round.round().isBonus(),
                round.correctAnswer(),
                answer(round, isPlayer1),
                answer(round, !isPlayer1));
    }

    private static @Nullable AnswerResponse answer(GameRound round, boolean player1) {
        GameQuestionChoice choice = player1 ? round.player1Choice() : round.player2Choice();
        if (choice == null) {
            return null;
        }
        Long timeMs = player1 ? round.player1TimeMs() : round.player2TimeMs();
        return new AnswerResponse(choice, choice == round.correctAnswer(),
                player1 ? round.player1Points() : round.player2Points(), timeMs == null ? 0 : timeMs);
    }
}
