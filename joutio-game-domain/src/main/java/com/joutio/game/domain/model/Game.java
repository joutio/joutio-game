package com.joutio.game.domain.model;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * Une partie, servie telle quelle aux joueurs ({@code GetGameQuery}) puis tenue à jour par ses {@link GameEvent} : la
 * projection et le client appliquent les mêmes événements ({@link #apply}).
 *
 * @param version      séquence du dernier événement appliqué
 * @param firstRoundAt début prévu de la première manche (intro du duel)
 * @param forfeiterId  joueur qui a abandonné, {@code null} sans abandon
 * @param cancelReason motif d'annulation ({@code PLAYER_CANCELLED}, {@code GAME_EXPIRED}…), {@code null} sinon
 */
@Builder(toBuilder = true)
public record Game(
        String gameId,
        long version,
        String topicId,
        String player1Id,
        String player1Name,
        @Nullable String player2Id,
        @Nullable String player2Name,
        GamePlayerType opponent,
        @Nullable BotDifficulty botDifficulty,
        @Nullable PlayerProgressSnapshot player1Progress,
        @Nullable PlayerProgressSnapshot player2Progress,
        GameStatus status,
        int player1Score,
        int player2Score,
        @Nullable String winnerId,
        @Nullable String forfeiterId,
        @Nullable String cancelReason,
        Instant createdAt,
        @Nullable Instant startedAt,
        @Nullable Instant firstRoundAt,
        @Nullable Instant endedAt,
        List<GameRound> rounds
) {

    /** La partie à sa création : une manche par question, aucune encore affichée. */
    public static Game created(GameEvent.GameCreatedEvent event, long version) {
        List<GameQuestion> questions = event.questions();
        GameRoundType[] types = GameRoundType.values();
        return Game.builder()
                .gameId(event.gameId())
                .version(version)
                .topicId(event.topicId())
                .player1Id(event.player1Id())
                .player1Name(event.player1Name())
                .player2Id(event.player2Id())
                .player2Name(event.player2Name())
                .opponent(event.player2Type())
                .botDifficulty(event.botDifficulty())
                .player1Progress(event.player1Progress())
                .player2Progress(event.player2Progress())
                .status(GameStatus.IN_PROGRESS)
                .createdAt(event.createdAt())
                .rounds(IntStream.range(0, questions.size())
                        .mapToObj(index -> round(types[index], questions.get(index)))
                        .toList())
                .build();
    }

    /** La partie après {@code event}, de séquence {@code version}. */
    public Game apply(GameEvent event, long version) {
        Game next = switch (event) {
            case GameEvent.GameCreatedEvent created -> created(created, version);
            case GameEvent.GameStartedEvent started -> toBuilder()
                    .status(GameStatus.IN_PROGRESS)
                    .startedAt(started.startedAt())
                    .firstRoundAt(started.firstRoundAt())
                    .build();
            case GameEvent.RoundStartedEvent started -> withRound(started.round(), round -> round.toBuilder()
                    .status(GameRoundStatus.QUESTION_SHOWN)
                    .shownAt(started.shownAt())
                    .revealAt(started.revealAt())
                    .build());
            case GameEvent.QuestionRevealedEvent revealed -> withRound(revealed.round(), round -> round.toBuilder()
                    .status(GameRoundStatus.ANSWERABLE)
                    .revealedAt(revealed.revealedAt())
                    .answerDeadlineAt(revealed.answerDeadlineAt())
                    .build());
            case GameEvent.QuestionAnsweredEvent answered -> answered(answered);
            case GameEvent.RoundClosedEvent closed -> withRound(closed.closedRound(), round -> round.toBuilder()
                    .status(GameRoundStatus.CLOSED)
                    .closedAt(closed.closedAt())
                    .nextRoundAt(closed.nextRoundAt())
                    .build());
            case GameEvent.GameForfeitedEvent forfeited -> toBuilder().forfeiterId(forfeited.forfeiterId()).build();
            case GameEvent.GameEndedEvent ended -> toBuilder()
                    .status(GameStatus.FINISHED)
                    .winnerId(ended.winnerId())
                    .player1Score(ended.player1FinalScore())
                    .player2Score(ended.player2FinalScore())
                    .endedAt(ended.endedAt())
                    .build();
            case GameEvent.GameCancelledEvent cancelled -> toBuilder()
                    .status(GameStatus.CANCELED)
                    .cancelReason(cancelled.reason())
                    .build();
        };
        return next.toBuilder().version(version).build();
    }

    /** {@code playerId} joue cette partie. */
    public boolean hasPlayer(String playerId) {
        return playerId.equals(player1Id) || playerId.equals(player2Id);
    }

    private Game answered(GameEvent.QuestionAnsweredEvent answered) {
        boolean first = answered.playerId().equals(player1Id);
        Game next = withRound(answered.round(), round -> first
                ? round.toBuilder()
                        .player1Choice(answered.choice())
                        .player1Points(answered.pointsEarned())
                        .player1TimeMs(answered.timeMs())
                        .build()
                : round.toBuilder()
                        .player2Choice(answered.choice())
                        .player2Points(answered.pointsEarned())
                        .player2TimeMs(answered.timeMs())
                        .build());
        return next.toBuilder()
                .player1Score(next.rounds.stream().mapToInt(GameRound::player1Points).sum())
                .player2Score(next.rounds.stream().mapToInt(GameRound::player2Points).sum())
                .build();
    }

    private Game withRound(GameRoundType type, UnaryOperator<GameRound> change) {
        return toBuilder()
                .rounds(rounds.stream().map(round -> round.round() == type ? change.apply(round) : round).toList())
                .build();
    }

    private static GameRound round(GameRoundType type, GameQuestion question) {
        GameQuestionContent content = question.content(Language.FR);
        return GameRound.builder()
                .round(type)
                .questionId(question.questionId())
                .questionText(content.text())
                .correctAnswer(question.correctAnswer())
                .answers(content.answers())
                .translations(question.translations())
                .imageUrl(question.imageUrl())
                .imageAlt(content.imageAlt())
                .difficulty(question.difficulty())
                .status(GameRoundStatus.CREATED)
                .build();
    }
}
