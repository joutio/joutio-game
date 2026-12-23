package com.joutio.game.application.projection;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.exception.GameProblems;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameQuery.GetGameQuery;
import com.joutio.game.domain.query.GameQuery.WatchGamesQuery;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/**
 * Les parties servies : chaque {@link GameEvent} s'applique à la partie ({@link Game#apply}), qui est enregistrée,
 * puis la partie entière est poussée au commit aux abonnés de {@link GetGameQuery}, et à ceux de
 * {@link WatchGamesQuery} de ses joueurs quand elle naît ou change de statut.
 */
@Component
@ProcessingGroup("game-projection")
public class GameProjection {

    private final GameRepositoryPort games;
    private final QueryUpdateEmitter emitter;
    private final MeterRegistry meterRegistry;

    public GameProjection(GameRepositoryPort games, QueryUpdateEmitter emitter, MeterRegistry meterRegistry) {
        this.games = games;
        this.emitter = emitter;
        this.meterRegistry = meterRegistry;
    }

    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event, @SequenceNumber long sequence) {
        Game game = Game.created(event, sequence);
        save(game);
        emitMilestone(game);
        Counter.builder("joutio.game.started")
                .description("Parties créées, par type d'adversaire")
                .tag("opponent", event.player2Type() == PlayerType.BOT ? "bot" : "human")
                .register(meterRegistry)
                .increment();
    }

    @EventHandler
    @Transactional
    public void on(GameEvent event, @SequenceNumber long sequence) {
        Game game = games.findById(event.gameId())
                .orElseThrow(() -> new GameProblems.GameNotFoundProblem(event.gameId()));
        Game next = game.apply(event, sequence);
        save(next);
        if (next.status() != game.status()) {
            emitMilestone(next);
        }
    }

    private void save(Game game) {
        games.save(game);
        emitter.emit(GetGameQuery.class, query -> query.gameId().equals(game.gameId()), game);
    }

    private void emitMilestone(Game game) {
        emitter.emit(WatchGamesQuery.class, query -> game.involves(query.playerId()), game);
    }
}
