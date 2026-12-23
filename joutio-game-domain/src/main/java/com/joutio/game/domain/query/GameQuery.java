package com.joutio.game.domain.query;

import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;

import java.util.Set;

/** Requêtes de game. */
public interface GameQuery {

    /**
     * La partie ({@link Game}), puis sa valeur à chaque changement.
     */
    record GetGameQuery(GameIdentifier gameId) implements GameQuery {
    }

    /**
     * Parties en cours du joueur ({@code List<Game>}), les plus récentes d'abord. Lecture seule : la veille passe par
     * {@link WatchGamesQuery}.
     */
    record GetActiveGamesQuery(PlayerIdentifier playerId) implements GameQuery {
    }

    /**
     * Veille des parties du joueur : aucune valeur initiale ({@code null}), puis chaque partie du joueur créée ou dont
     * le statut change ({@link Game}) ; le déroulé des manches n'y passe pas.
     */
    record WatchGamesQuery(PlayerIdentifier playerId) implements GameQuery {
    }

    /** Bilan des duels terminés de {@code playerId} contre {@code againstId} ({@link HeadToHead}). */
    record GetHeadToHeadQuery(PlayerIdentifier playerId, PlayerIdentifier againstId) implements GameQuery {
    }

    /**
     * L'historique de {@code playerId} ({@code SearchResponse<Game>}), par la recherche du SDK. Filtres :
     * {@code topicId}, {@code opponentId}, {@code opponentType} ({@code HUMAN}, {@code BOT}), {@code outcome}
     * ({@link GameOutcome}, vue du joueur). Tris : {@code createdAt} (défaut, plus récentes d'abord), {@code score}.
     */
    record GetPlayerHistoryQuery(PlayerIdentifier playerId, SearchRequest request) implements GameQuery {
    }

    /** Nombre de questions distinctes auxquelles le joueur a répondu sur un sujet, non-réponses exclues. */
    record GetTopicCompletionQuery(PlayerIdentifier playerId, TopicIdentifier topicId) implements GameQuery {
    }

    /**
     * Questions déjà affichées aux joueurs sur un sujet, dans les parties où ils ont joué : la salle les écarte en
     * préparant la partie suivante.
     */
    record GetPlayedQuestionIdsQuery(TopicIdentifier topicId, Set<PlayerIdentifier> playerIds) implements GameQuery {
    }
}
