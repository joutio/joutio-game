package com.joutio.game.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.exception.GameProblems;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameQuery.GetGameQuery;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Les parties servies : chaque {@link GameEvent} s'applique à la partie ({@link Game#apply}), qui est enregistrée,
 * puis l'événement est poussé aux abonnés de {@link GetGameQuery} au commit, versionné par sa séquence.
 */
@Component
@ProcessingGroup("game-projection")
public class GameProjection {

    private final GameRepositoryPort games;
    private final QueryUpdateEmitter emitter;

    public GameProjection(GameRepositoryPort games, QueryUpdateEmitter emitter) {
        this.games = games;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        games.save(Game.created(event, sequence));
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(GameEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        Game game = games.findById(event.gameId())
                .orElseThrow(() -> new GameProblems.GameNotFoundProblem(event.gameId()));
        games.save(game.apply(event, sequence));
        emit(event, sequence, at);
    }

    private void emit(GameEvent event, long sequence, Instant at) {
        EventEnvelope envelope = EventEnvelope.of(event.gameId().value(), sequence, at, event);
        emitter.emit(GetGameQuery.class, query -> query.gameId().equals(event.gameId()), envelope);
    }
}
