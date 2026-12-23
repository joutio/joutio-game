package com.joutio.game.application.port.out;

import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.HeadToHead;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Les parties servies, telles que {@code GameProjection} les tient. */
@SecondaryPort
public interface GameRepositoryPort {

    void save(Game game);

    Optional<Game> findById(GameIdentifier gameId);

    /** La partie en cours la plus récente du joueur face à un humain. */
    Optional<Game> findActiveHumanGame(PlayerIdentifier playerId);

    /** Les parties en cours du joueur, les plus récentes d'abord. */
    List<Game> findInProgressGames(PlayerIdentifier playerId);

    /** L'historique du joueur, filtré et trié par {@code request}. */
    SearchResponse<Game> findPlayerHistory(PlayerIdentifier playerId, SearchRequest request);

    HeadToHead countHeadToHead(PlayerIdentifier playerId, PlayerIdentifier againstId);

    int countAnsweredQuestions(PlayerIdentifier playerId, TopicIdentifier topicId);

    List<QuestionIdentifier> findPlayedQuestionIds(TopicIdentifier topicId, Collection<PlayerIdentifier> playerIds);

    /** Parties en cours dont aucune phase n'était prévue après {@code before} : leur deadline s'est perdue. */
    List<GameIdentifier> findStalledGames(Instant before);

    /** Efface le nom du joueur des parties servies (compte supprimé). */
    void anonymizePlayer(PlayerIdentifier playerId);
}
