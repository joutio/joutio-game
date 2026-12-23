package com.joutio.game.application.handler.query;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameQuery;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GameQueryHandlerTest {

    private final GameRepositoryPort repository = mock(GameRepositoryPort.class);
    private final GameQueryHandler handler = new GameQueryHandler(repository);

    @Test
    void servesTheGameAsTheProjectionHoldsIt() {
        Game game = Game.builder().gameId(new GameIdentifier("game-1")).version(12).build();
        when(repository.findById(new GameIdentifier("game-1"))).thenReturn(Optional.of(game));

        assertSame(game, handler.handle(new GameQuery.GetGameQuery(new GameIdentifier("game-1"))));
    }

    @Test
    void servesNothingBeforeTheProjectionWroteTheGame() {
        when(repository.findById(new GameIdentifier("game-1"))).thenReturn(Optional.empty());

        assertNull(handler.handle(new GameQuery.GetGameQuery(new GameIdentifier("game-1"))));
    }

    @Test
    void servesTheActiveGamesOfThePlayer() {
        List<Game> games = List.of(Game.builder().gameId(new GameIdentifier("game-1")).build());
        when(repository.findInProgressGames(new PlayerIdentifier("me"))).thenReturn(games);

        assertSame(games, handler.handle(new GameQuery.GetActiveGamesQuery(new PlayerIdentifier("me"))));
    }

    @Test
    void playerHistoryDelegatesTheSearch() {
        SearchRequest request = SearchRequest.of(List.of(), List.of(), null);
        SearchResponse<Game> page = new SearchResponse<>(List.of(), 0, 20, 0, 0, List.of(), true, true, true);
        when(repository.findPlayerHistory(new PlayerIdentifier("me"), request)).thenReturn(page);

        assertSame(page, handler.handle(new GameQuery.GetPlayerHistoryQuery(new PlayerIdentifier("me"), request)));
    }

    @Test
    void playedQuestionIdsDelegateTopicAndPlayers() {
        when(repository.findPlayedQuestionIds(new TopicIdentifier("topic-1"), Set.of(new PlayerIdentifier("p1"), new PlayerIdentifier("p2")))).thenReturn(List.of(new QuestionIdentifier("q1")));

        assertEquals(List.of(new QuestionIdentifier("q1")),
                handler.handle(new GameQuery.GetPlayedQuestionIdsQuery(new TopicIdentifier("topic-1"), Set.of(new PlayerIdentifier("p1"), new PlayerIdentifier("p2")))));
    }
}
