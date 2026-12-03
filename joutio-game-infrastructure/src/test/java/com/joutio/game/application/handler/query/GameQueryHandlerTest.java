package com.joutio.game.application.handler.query;

import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GameHistoryOutcome;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.model.PlayerGamesPage;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.GameQuery;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameQueryHandlerTest {

    private final GameRepositoryPort repository = mock(GameRepositoryPort.class);
    private final GameQueryHandler handler = new GameQueryHandler(repository);

    @Test
    void servesTheGameAsTheProjectionHoldsIt() {
        Game game = Game.builder().gameId("game-1").version(12).build();
        when(repository.findById("game-1")).thenReturn(Optional.of(game));

        assertSame(game, handler.handle(new GameQuery.GetGameQuery("game-1")));
    }

    @Test
    void servesNothingBeforeTheProjectionWroteTheGame() {
        when(repository.findById("game-1")).thenReturn(Optional.empty());

        assertNull(handler.handle(new GameQuery.GetGameQuery("game-1")));
    }

    @Test
    void servesTheActiveGamesOfThePlayer() {
        List<Game> games = List.of(Game.builder().gameId("game-1").build());
        when(repository.findInProgressGamesByPlayerId("me")).thenReturn(games);

        assertSame(games, handler.handle(new GameQuery.GetActiveGamesQuery("me")));
    }

    @Test
    void playerHistoryDelegatesAllFilters() {
        PlayerGamesPage page = new PlayerGamesPage(List.of(), 1, 20, 0, 0);
        when(repository.findPlayerGames("me", "topic-1", "opponent-1",
                GamePlayerType.BOT, GameHistoryOutcome.WIN, GameHistorySort.SCORE, 1, 20))
                .thenReturn(page);

        assertSame(page, handler.handle(new GameQuery.GetPlayerHistoryQuery(
                "me", "topic-1", "opponent-1", GamePlayerType.BOT, GameHistoryOutcome.WIN, GameHistorySort.SCORE,
                1, 20)));
    }

    @Test
    void playerHistoryDefaultsToTheRecentOrder() {
        handler.handle(new GameQuery.GetPlayerHistoryQuery("me", null, null, null, null, null, 0, 20));

        verify(repository).findPlayerGames("me", null, null, null, null, GameHistorySort.RECENT, 0, 20);
    }

    @Test
    void playedQuestionIdsDelegateTopicAndPlayers() {
        when(repository.findPlayedQuestionIds("topic-1", Set.of("p1", "p2"))).thenReturn(List.of("q1"));

        assertEquals(List.of("q1"),
                handler.handle(new GameQuery.GetPlayedQuestionIdsQuery("topic-1", Set.of("p1", "p2"))));
    }
}
