package com.joutio.game.application.handler.query;

import com.joutio.game.domain.model.Game;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.HeadToHead;
import com.joutio.game.domain.model.PlayerGamesPage;
import com.joutio.game.domain.port.out.GameRepositoryPort;
import com.joutio.game.domain.query.GameQuery;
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
        return games.findInProgressGamesByPlayerId(query.playerId());
    }

    @QueryHandler
    public PlayerGamesPage handle(GameQuery.GetPlayerHistoryQuery query) {
        return games.findPlayerGames(query.playerId(), query.topicId(), query.opponentId(), query.opponentType(),
                query.outcome(), query.sort() == null ? GameHistorySort.RECENT : query.sort(), query.page(),
                query.size());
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
    public List<String> handle(GameQuery.GetPlayedQuestionIdsQuery query) {
        return games.findPlayedQuestionIds(query.topicId(), query.playerIds());
    }
}
