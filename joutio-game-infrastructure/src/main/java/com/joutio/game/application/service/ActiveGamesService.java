package com.joutio.game.application.service;

import com.joutio.game.domain.model.ActiveGamesEventResponse;
import com.joutio.game.domain.model.ActiveGamesResponse;
import com.joutio.game.domain.model.ActiveGamesResponse.ActiveGameResponse;
import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GamePlayerType;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.port.out.ListVersionPort;
import com.joutio.game.domain.query.GameQuery.GetActiveGamesQuery;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Les parties en cours d'un joueur en liste du propriétaire ({@link GetActiveGamesQuery}) : lecture, puis une entrée à
 * la création et une sortie à la fin ou à l'annulation. Le bot n'a pas de liste.
 *
 * <p>Appelé par la projection qui vient d'écrire : la version est incrémentée dans sa transaction, l'émission part au
 * commit de l'unité de travail.</p>
 */
@Service
public class ActiveGamesService {

    static final String ACTIVE_GAMES = "active-games";

    private final GameRepositoryPort games;
    private final ListVersionPort versions;
    private final QueryUpdateEmitter emitter;

    public ActiveGamesService(GameRepositoryPort games, ListVersionPort versions, QueryUpdateEmitter emitter) {
        this.games = games;
        this.versions = versions;
        this.emitter = emitter;
    }

    public ActiveGamesResponse activeGames(String playerId) {
        return new ActiveGamesResponse(playerId, games.findInProgressGamesByPlayerId(playerId).stream()
                .map(game -> ActiveGameResponse.of(game, playerId))
                .toList(), versions.current(ACTIVE_GAMES, playerId));
    }

    /** La partie entre dans la liste de chacun de ses joueurs humains. */
    public void started(Game game, Instant at) {
        humans(game).forEach(playerId -> emit(playerId, at,
                new ActiveGamesEventResponse.Started(ActiveGameResponse.of(game, playerId))));
    }

    /** La partie sort de la liste de chacun de ses joueurs humains. */
    public void ended(Game game, Instant at) {
        humans(game).forEach(playerId -> emit(playerId, at, new ActiveGamesEventResponse.Ended(game.gameId())));
    }

    private static List<String> humans(Game game) {
        List<String> players = new ArrayList<>(2);
        players.add(game.player1Id());
        if (game.player2Id() != null && !GamePlayerType.BOT.equals(game.opponent())) {
            players.add(game.player2Id());
        }
        return players;
    }

    private void emit(String playerId, Instant at, ActiveGamesEventResponse event) {
        long version = versions.increment(ACTIVE_GAMES, playerId);
        emitter.emit(GetActiveGamesQuery.class, query -> query.playerId().equals(playerId),
                EventEnvelope.of(playerId, version, at, event));
    }
}
