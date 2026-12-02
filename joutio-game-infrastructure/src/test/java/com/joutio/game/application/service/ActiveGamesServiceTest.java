package com.joutio.game.application.service;

import com.joutio.game.domain.model.ActiveGamesEventResponse;
import com.joutio.game.domain.model.ActiveGamesResponse;
import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.port.out.ListVersionPort;
import com.joutio.game.domain.query.GameQuery.GetActiveGamesQuery;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActiveGamesServiceTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");

    private final GameRepositoryPort games = mock(GameRepositoryPort.class);
    private final ListVersionPort versions = mock(ListVersionPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final ActiveGamesService service = new ActiveGamesService(games, versions, emitter);

    @Test
    void reads_the_games_of_the_player_with_the_list_version() {
        when(games.findInProgressGamesByPlayerId("p2")).thenReturn(List.of(game(GamePlayerType.HUMAN)));
        when(versions.current("active-games", "p2")).thenReturn(4L);

        ActiveGamesResponse response = service.activeGames("p2");

        assertEquals(4L, response.version());
        assertEquals(new ActiveGamesResponse.ActiveGameResponse("g1", "t1", "p1", GamePlayerType.HUMAN, AT),
                response.games().getFirst());
    }

    @Test
    void a_new_duel_enters_the_list_of_both_players() {
        when(versions.increment(eq("active-games"), any())).thenReturn(1L);

        service.started(game(GamePlayerType.HUMAN), AT);

        verify(versions).increment("active-games", "p1");
        verify(versions).increment("active-games", "p2");
        verify(emitter, times(2)).emit(eq(GetActiveGamesQuery.class), any(Predicate.class), any(EventEnvelope.class));
    }

    @SuppressWarnings("unchecked")
    @Test
    void a_training_game_only_enters_the_list_of_the_human() {
        when(versions.increment("active-games", "p1")).thenReturn(7L);

        service.ended(game(GamePlayerType.BOT), AT);

        ArgumentCaptor<Predicate<GetActiveGamesQuery>> filter = ArgumentCaptor.forClass(Predicate.class);
        ArgumentCaptor<EventEnvelope> envelope = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(emitter).emit(eq(GetActiveGamesQuery.class), filter.capture(), envelope.capture());
        assertTrue(filter.getValue().test(new GetActiveGamesQuery("p1")));
        assertEquals(7L, envelope.getValue().sequenceNumber());
        assertEquals(new ActiveGamesEventResponse.Ended("g1"), envelope.getValue().payload());
    }

    private static Game game(GamePlayerType opponent) {
        return Game.builder()
                .gameId("g1")
                .topicId("t1")
                .player1Id("p1")
                .player2Id("p2")
                .opponent(opponent)
                .status(GameStatus.IN_PROGRESS)
                .createdAt(AT)
                .rounds(List.of())
                .build();
    }
}
