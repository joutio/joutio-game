package com.joutio.game.application.handler.query;

import com.joutio.game.domain.model.HeadToHead;
import com.joutio.game.domain.model.PlayerGameResponse;
import com.joutio.game.domain.model.PlayerHistoryResponse;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.game.application.service.ActiveGamesService;
import com.joutio.game.domain.exception.GameExceptions;
import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.GameResultResponse;
import com.joutio.game.domain.model.ActiveGamesResponse;
import com.joutio.game.domain.model.PlayerGamesPage;
import com.joutio.game.domain.port.out.GameEventStorePort;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.GameQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * GameQueryHandler — Répond aux queries en s'appuyant sur les ports sortants.
 */
@Component
public class GameQueryHandler {

    private static final Logger logger = LoggerFactory.getLogger(GameQueryHandler.class);

    private final GameRepositoryPort gameRepositoryPort;
    private final GameEventStorePort gameEventStorePort;
    private final ActiveGamesService activeGames;

    public GameQueryHandler(GameRepositoryPort gameRepositoryPort,
                            GameEventStorePort gameEventStorePort,
                            ActiveGamesService activeGames) {
        this.gameRepositoryPort = gameRepositoryPort;
        this.gameEventStorePort = gameEventStorePort;
        this.activeGames = activeGames;
    }

    @QueryHandler
    public Game handle(GameQuery.GetGameByIdQuery query) {
        logger.debug("Handling GetGameByIdQuery: gameId={}", query.gameId());
        return gameRepositoryPort.findById(query.gameId())
                .orElseThrow(() -> new GameExceptions.GameNotFoundProblem(query.gameId()));
    }

    @QueryHandler
    public ActiveGamesResponse handle(GameQuery.GetActiveGamesQuery query) {
        return activeGames.activeGames(query.playerId());
    }

    @QueryHandler
    public List<EventEnvelope> handle(GameQuery.GetGameEventsQuery query) {
        logger.debug("Handling GetGameEventsQuery: gameId={}", query.gameId());
        return gameEventStorePort.findEventEnvelopesByGameId(query.gameId());
    }

    @QueryHandler
    public PlayerHistoryResponse handle(GameQuery.GetPlayerHistoryQuery query) {
        PlayerGamesPage page = gameRepositoryPort.findPlayerGames(query.playerId(), query.topicId(), query.opponentId(),
                query.opponentType(), query.outcome(), query.sort() == null ? GameHistorySort.RECENT : query.sort(),
                query.page(), query.size());
        return new PlayerHistoryResponse(
                page.games().stream().map(game -> PlayerGameResponse.of(game, query.playerId())).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    @QueryHandler
    public HeadToHead handle(GameQuery.GetHeadToHeadQuery query) {
        return gameRepositoryPort.countHeadToHead(query.playerId(), query.againstId());
    }

    @QueryHandler
    public GameResultResponse handle(GameQuery.GetGameResultQuery query) {
        return gameRepositoryPort.findById(query.gameId())
                .map(game -> GameResultResponse.of(game, query.playerId()))
                .orElseThrow(() -> new GameExceptions.GameNotFoundProblem(query.gameId()));
    }

    @QueryHandler
    public int handle(GameQuery.GetTopicCompletionQuery query) {
        logger.debug("Handling GetTopicCompletionQuery: playerId={}, topicId={}",
                query.playerId(), query.topicId());
        return gameRepositoryPort.countAnsweredQuestions(query.playerId(), query.topicId());
    }

    @QueryHandler
    public List<String> handle(GameQuery.GetPlayedQuestionIdsQuery query) {
        logger.debug("Handling GetPlayedQuestionIdsQuery: topicId={}, players={}",
                query.topicId(), query.playerIds().size());
        return gameRepositoryPort.findPlayedQuestionIds(query.topicId(), query.playerIds());
    }
}
