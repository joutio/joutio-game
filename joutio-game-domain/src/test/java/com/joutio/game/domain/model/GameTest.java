package com.joutio.game.domain.model;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    private static final Instant T0 = Instant.parse("2026-12-03T10:00:00Z");
    private static final String GAME = "game-1";

    @Test
    void startsWithOneRoundPerQuestionAtTheCreationSequence() {
        Game game = created();

        assertEquals(0, game.version());
        assertEquals(GameStatus.IN_PROGRESS, game.status());
        assertEquals(GameRules.TOTAL_ROUNDS, game.rounds().size());
        assertTrue(game.rounds().stream().allMatch(round -> round.status() == GameRoundStatus.CREATED));
        assertEquals("Question 0", game.rounds().getFirst().questionText());
        assertEquals(GameQuestionChoice.B, game.rounds().getFirst().correctAnswer());
    }

    @Test
    void followsARoundFromItsDisplayToItsClosing() {
        Game game = created()
                .apply(new GameEvent.GameStartedEvent(GAME, T0, T0.plusSeconds(3)), 1)
                .apply(new GameEvent.RoundStartedEvent(GAME, GameRoundType.ROUND_1, null, T0.plusSeconds(3),
                        T0.plusSeconds(5)), 2)
                .apply(new GameEvent.QuestionRevealedEvent(GAME, GameRoundType.ROUND_1, T0.plusSeconds(5),
                        T0.plusSeconds(16), null), 3)
                .apply(answered("p1", GameQuestionChoice.B, 18), 4)
                .apply(answered("p2", GameQuestionChoice.A, 0), 5)
                .apply(new GameEvent.RoundClosedEvent(GAME, GameRoundType.ROUND_1, GameRoundType.ROUND_2,
                        GameQuestionChoice.B, T0.plusSeconds(17), T0.plusSeconds(20)), 6);

        GameRound round = game.rounds().getFirst();
        assertEquals(6, game.version());
        assertEquals(T0.plusSeconds(3), game.firstRoundAt());
        assertEquals(GameRoundStatus.CLOSED, round.status());
        assertEquals(T0.plusSeconds(3), round.shownAt());
        assertEquals(T0.plusSeconds(5), round.revealAt());
        assertEquals(T0.plusSeconds(16), round.answerDeadlineAt());
        assertEquals(T0.plusSeconds(20), round.nextRoundAt());
        assertEquals(GameQuestionChoice.B, round.player1Choice());
        assertEquals(GameQuestionChoice.A, round.player2Choice());
        assertEquals(18, game.player1Score());
        assertEquals(0, game.player2Score());
    }

    @Test
    void endsWithTheForfeitAndTheFinalScores() {
        Game game = created()
                .apply(new GameEvent.GameForfeitedEvent(GAME, "p2", T0.plusSeconds(30)), 1)
                .apply(new GameEvent.GameEndedEvent(GAME, "p1", "p1", "Alpha", "p2", "Bravo", "topic-1", 40, 10,
                        2, 1, 1, 0, 0, 0, T0.plusSeconds(30)), 2);

        assertEquals(GameStatus.FINISHED, game.status());
        assertEquals("p2", game.forfeiterId());
        assertEquals("p1", game.winnerId());
        assertEquals(40, game.player1Score());
        assertEquals(T0.plusSeconds(30), game.endedAt());
    }

    @Test
    void keepsTheCancellationReason() {
        Game game = created().apply(new GameEvent.GameCancelledEvent(GAME, "GAME_STALLED", T0.plusSeconds(60)), 1);

        assertEquals(GameStatus.CANCELED, game.status());
        assertEquals("GAME_STALLED", game.cancelReason());
    }

    private static Game created() {
        return Game.created(new GameEvent.GameCreatedEvent(GAME, "topic-1", "p1", "Alpha", "p2", "Bravo",
                GamePlayerType.HUMAN, questions(), null, new PlayerProgressSnapshot(1200),
                new PlayerProgressSnapshot(1100), T0), 0);
    }

    private static GameEvent.QuestionAnsweredEvent answered(String player, GameQuestionChoice choice, int points) {
        return new GameEvent.QuestionAnsweredEvent(GAME, GameRoundType.ROUND_1, "question-0", player,
                GamePlayerType.HUMAN, choice, choice == GameQuestionChoice.B, T0.plusSeconds(8), points, 3_000);
    }

    private static List<GameQuestion> questions() {
        return IntStream.range(0, GameRules.TOTAL_ROUNDS)
                .mapToObj(index -> new GameQuestion("question-" + index,
                        Map.of(Language.FR, new GameQuestionContent("Question " + index,
                                Map.of(GameQuestionChoice.A, "A", GameQuestionChoice.B, "B",
                                        GameQuestionChoice.C, "C", GameQuestionChoice.D, "D"), null)),
                        null, null, GameQuestionChoice.B))
                .toList();
    }
}
