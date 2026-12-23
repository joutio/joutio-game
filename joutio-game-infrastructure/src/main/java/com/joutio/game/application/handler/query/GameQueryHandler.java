package com.joutio.game.application.handler.query;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameQuery;
import com.joutio.game.domain.query.HeadToHead;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/** Lectures de game : les parties telles que la projection les tient, sans transformation. */
@Component
public class GameQueryHandler {

    private final GameRepositoryPort games;

    public GameQueryHandler(GameRepositoryPort games) {
        this.games = games;
    }

    /** {@code null} tant que la projection n'a pas écrit la partie (catalogue du BFF : ressource pas encore créée). */
    @QueryHandler
    public @Nullable Game handle(GameQuery.GetGameQuery query) {
        return games.findById(query.gameId()).orElse(null);
    }

    @QueryHandler
    public List<Game> handle(GameQuery.GetActiveGamesQuery query) {
        return games.findInProgressGames(query.playerId());
    }

    /** Veille : aucune valeur initiale, seuls les changements suivants sont poussés. */
    @QueryHandler
    public @Nullable Game handle(GameQuery.WatchGamesQuery query) {
        return null;
    }

    @QueryHandler
    public SearchResponse<Game> handle(GameQuery.GetPlayerHistoryQuery query) {
        return games.findPlayerHistory(query.playerId(), query.request());
    }

    @QueryHandler
    public HeadToHead handle(GameQuery.GetHeadToHeadQuery query) {
        return games.countHeadToHead(query.playerId(), query.againstId());
    }

    @QueryHandler
    public int handle(GameQuery.GetTopicCompletionQuery query) {
        return games.countAnsweredQuestions(query.playerId(), query.topicId());
    }

    @QueryHandler
    public List<QuestionIdentifier> handle(GameQuery.GetPlayedQuestionIdsQuery query) {
        return games.findPlayedQuestionIds(query.topicId(), query.playerIds());
    }
}
