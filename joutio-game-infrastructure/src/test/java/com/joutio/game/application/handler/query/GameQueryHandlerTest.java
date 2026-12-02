package com.joutio.game.application.handler.query;

import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GameHistoryOutcome;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.model.GameQuestionChoice;
import com.joutio.game.domain.exception.GameExceptions;
import com.joutio.game.domain.model.GameResultResponse;
import com.joutio.game.domain.model.PlayerHistoryResponse;
import com.joutio.game.domain.model.GameRound;
import com.joutio.game.domain.model.GameRoundStatus;
import com.joutio.game.domain.model.GameRoundType;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerGamesPage;
import com.joutio.game.application.service.ActiveGamesService;
import com.joutio.game.domain.port.out.GameEventStorePort;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.GameQuery;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameQueryHandlerTest {

    private final GameRepositoryPort repository = mock(GameRepositoryPort.class);
    private final GameEventStorePort eventStore = mock(GameEventStorePort.class);
    private final GameQueryHandler handler = new GameQueryHandler(repository, eventStore,
            mock(ActiveGamesService.class));

    @Test
    void player_history_delegates_all_filters() {
        PlayerGamesPage page = PlayerGamesPage.builder()
                .games(List.of())
                .page(1)
                .size(20)
                .totalElements(0)
                .totalPages(0)
                .build();
        when(repository.findPlayerGames("me", "topic-1", "opponent-1",
                GamePlayerType.BOT, GameHistoryOutcome.WIN, GameHistorySort.SCORE, 1, 20))
                .thenReturn(page);

        PlayerHistoryResponse result = handler.handle(new GameQuery.GetPlayerHistoryQuery(
                "me", "topic-1", "opponent-1",
                GamePlayerType.BOT, GameHistoryOutcome.WIN, GameHistorySort.SCORE, 1, 20));

        assertEquals(new PlayerHistoryResponse(List.of(), 1, 20, 0, 0), result);
        verify(repository).findPlayerGames("me", "topic-1", "opponent-1",
                GamePlayerType.BOT, GameHistoryOutcome.WIN, GameHistorySort.SCORE, 1, 20);
    }

    @Test
    void player_history_defaults_to_recent_order_without_filters() {
        PlayerGamesPage page = PlayerGamesPage.builder()
                .games(List.of())
                .page(0)
                .size(20)
                .totalElements(0)
                .totalPages(0)
                .build();
        when(repository.findPlayerGames("me", null, null, null, null, GameHistorySort.RECENT, 0, 20))
                .thenReturn(page);

        handler.handle(new GameQuery.GetPlayerHistoryQuery("me", null, null, null, null, null, 0, 20));

        verify(repository).findPlayerGames("me", null, null, null, null, GameHistorySort.RECENT, 0, 20);
    }


    @Test
    void game_result_computes_score_breakdown_with_bonus_round() {
        Game game = finishedGame();
        when(repository.findById("game-1")).thenReturn(Optional.of(game));

        GameResultResponse result = handler.handle(new GameQuery.GetGameResultQuery("game-1", "player-1"));

        assertEquals("player-2", result.opponentId());
        assertEquals(48, result.myScore());
        assertEquals(10, result.opponentScore());
        assertEquals(30, result.basePoints());
        assertEquals(26, result.speedBonus());
        assertEquals(2, result.correctAnswers());
        assertEquals(2, result.fastAnswers());
        assertEquals(3, result.answeredRounds());
        GameResultResponse.RoundResponse bonus = result.rounds().get(1);
        assertEquals(true, bonus.bonus());
        assertEquals(new GameResultResponse.AnswerResponse(GameQuestionChoice.A, true, 38, 1500L), bonus.myAnswer());
        assertNull(bonus.opponentAnswer());
    }

    @Test
    void game_result_is_oriented_to_the_reader() {
        when(repository.findById("game-1")).thenReturn(Optional.of(finishedGame()));

        GameResultResponse result = handler.handle(new GameQuery.GetGameResultQuery("game-1", "player-2"));

        assertEquals("player-1", result.opponentId());
        assertEquals(10, result.myScore());
        assertNull(result.rounds().getFirst().myAnswer());
        assertEquals(GameQuestionChoice.A, result.rounds().getFirst().opponentAnswer().choice());
    }

    @Test
    void game_result_is_denied_to_a_third_party() {
        when(repository.findById("game-1")).thenReturn(Optional.of(finishedGame()));

        assertThrows(GameExceptions.GameAccessDeniedProblem.class,
                () -> handler.handle(new GameQuery.GetGameResultQuery("game-1", "stranger")));
    }

    @Test
    void played_question_ids_delegates_topic_and_players() {
        when(repository.findPlayedQuestionIds("topic-1", Set.of("player-1", "player-2")))
                .thenReturn(List.of("question-1", "question-2"));

        List<String> result = handler.handle(
                new GameQuery.GetPlayedQuestionIdsQuery("topic-1", Set.of("player-1", "player-2")));

        assertEquals(List.of("question-1", "question-2"), result);
        verify(repository).findPlayedQuestionIds("topic-1", Set.of("player-1", "player-2"));
    }

    private static Game finishedGame() {
        return Game.builder()
                .gameId("game-1")
                .topicId("topic-1")
                .player1Id("player-1")
                .player1Name("Alpha")
                .player2Id("player-2")
                .player2Name("Bravo")
                .opponent(GamePlayerType.HUMAN)
                .status(GameStatus.FINISHED)
                .player1Score(48)
                .player2Score(10)
                .winnerId("player-1")
                .createdAt(Instant.parse("2026-09-01T00:00:00Z"))
                .endedAt(Instant.parse("2026-09-01T00:05:00Z"))
                .rounds(List.of(
                        round(GameRoundType.ROUND_1, GameQuestionChoice.A, true, 18, 2000L),
                        round(GameRoundType.ROUND_7, GameQuestionChoice.A, true, 38, 1500L),
                        round(GameRoundType.ROUND_2, GameQuestionChoice.A, false, 0, 4000L)))
                .build();
    }

    private static GameRound round(GameRoundType type,
                                   GameQuestionChoice correctAnswer,
                                   boolean sameChoice,
                                   int points,
                                   Long timeMs) {
        return GameRound.builder()
                .round(type)
                .questionId("question-" + type.name())
                .questionText("Question " + type.name())
                .correctAnswer(correctAnswer)
                .player1Choice(sameChoice ? correctAnswer : GameQuestionChoice.B)
                .player1Points(points)
                .player1TimeMs(timeMs)
                .status(GameRoundStatus.CLOSED)
                .build();
    }
}
