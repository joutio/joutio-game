package com.joutio.game.application.projection;

import com.joutio.game.domain.model.Choice;
import com.joutio.game.GameFixtures;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.GameQuery.GetGameQuery;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameProjectionTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    private final GameRepositoryPort games = mock(GameRepositoryPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final GameProjection projection = new GameProjection(games, emitter);

    @Test
    void createsTheGameAtTheCreationSequence() {
        projection.on(new GameEvent.GameCreatedEvent(new GameIdentifier("game-1"), new TopicIdentifier("topic-1"), new PlayerIdentifier("p1"), new PlayerName("Alpha"),
                new PlayerIdentifier("p2"), new PlayerName("Bravo"), PlayerType.HUMAN, GameFixtures.questions(Choice.A), null, null, null, AT), 0, AT);

        ArgumentCaptor<Game> saved = ArgumentCaptor.forClass(Game.class);
        verify(games).save(saved.capture());
        assertEquals(new GameIdentifier("game-1"), saved.getValue().gameId());
        assertEquals(0, saved.getValue().version());
    }

    @SuppressWarnings("unchecked")
    @Test
    void appliesTheEventThenEmitsItToTheSubscribersOfTheGame() {
        Game game = Game.builder().gameId(new GameIdentifier("game-1")).version(4).status(GameStatus.IN_PROGRESS).rounds(List.of())
                .build();
        when(games.findById(new GameIdentifier("game-1"))).thenReturn(Optional.of(game));
        GameEvent.GameCancelledEvent cancelled = new GameEvent.GameCancelledEvent(new GameIdentifier("game-1"), CancelReason.GAME_STALLED, AT);

        projection.on(cancelled, 5, AT);

        ArgumentCaptor<Game> saved = ArgumentCaptor.forClass(Game.class);
        verify(games).save(saved.capture());
        assertEquals(5, saved.getValue().version());
        assertEquals(GameStatus.CANCELED, saved.getValue().status());
        ArgumentCaptor<Predicate<GetGameQuery>> filter = ArgumentCaptor.forClass(Predicate.class);
        verify(emitter).emit(eq(GetGameQuery.class), filter.capture(),
                eq(EventEnvelope.of("game-1", 5, AT, cancelled)));
        assertTrue(filter.getValue().test(new GetGameQuery(new GameIdentifier("game-1"))));
        assertFalse(filter.getValue().test(new GetGameQuery(new GameIdentifier("game-2"))));
    }
}
