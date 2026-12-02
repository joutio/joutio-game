package com.joutio.game.domain.query;

import com.joutio.game.domain.model.GameHistoryOutcome;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.GamePlayerType;

import java.time.Instant;
import java.util.Set;

public interface GameQuery {
    record GetGameByIdQuery(String gameId) implements GameQuery {
    }

    /**
     * Parties en cours du joueur ({@link com.joutio.game.domain.model.ActiveGamesResponse}, humain ou bot), les plus
     * récentes d'abord, puis chaque entrée et sortie en {@code EventEnvelope<ActiveGamesEventResponse>}.
     */
    record GetActiveGamesQuery(String playerId) implements GameQuery {
    }

    record GetGameEventsQuery(String gameId) implements GameQuery {
    }

    /** Bilan des duels terminés de {@code playerId} contre {@code againstId} ({@link com.joutio.game.domain.model.HeadToHead}). */
    record GetHeadToHeadQuery(String playerId, String againstId) implements GameQuery {
    }

    /**
     * L'historique d'un joueur en page de {@link com.joutio.game.domain.model.PlayerGameResponse} (ids, issue, scores),
     * filtres facultatifs ({@code null} = aucun) : sujet, adversaire (quel que soit son côté), type d'adversaire
     * ({@link GamePlayerType#BOT} isole les entraînements), issue relative au joueur ({@link GameHistoryOutcome#ALL} =
     * toutes), ordre ({@code null} = {@link GameHistorySort#RECENT}).
     */
    record GetPlayerHistoryQuery(
            String playerId,
            String topicId,
            String opponentId,
            GamePlayerType opponentType,
            GameHistoryOutcome outcome,
            GameHistorySort sort,
            int page,
            int size
    ) implements GameQuery {
    }

    /**
     * Résultat d'une partie vu par l'un de ses joueurs ({@link com.joutio.game.domain.model.GameResultResponse}) ;
     * {@code GameAccessDeniedProblem} pour qui n'y a pas joué.
     */
    record GetGameResultQuery(String gameId, String playerId) implements GameQuery {
    }

    /**
     * Nombre de questions <b>distinctes</b> répondues par un joueur sur un thème (barre
     * « questions complétées » de la fiche sujet). Réponses effectives uniquement (timeouts exclus).
     */
    record GetTopicCompletionQuery(String playerId, String topicId) implements GameQuery {
    }

    /**
     * Questions <b>déjà jouées</b> par les joueurs sur un thème : questions de rounds réellement
     * affichés ({@code status != CREATED}) des parties où le joueur a participé. Une partie
     * annulée avant son premier round ne consomme donc aucune question. Sert à la préparation de
     * salle (éviter les répétitions) — collection potentiellement vide.
     */
    record GetPlayedQuestionIdsQuery(
            String topicId,
            Set<String> playerIds
    ) implements GameQuery {
    }
}
