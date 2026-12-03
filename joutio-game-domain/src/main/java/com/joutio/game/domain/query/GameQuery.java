package com.joutio.game.domain.query;

import com.joutio.game.domain.model.GameHistoryOutcome;
import com.joutio.game.domain.model.GameHistorySort;
import com.joutio.game.domain.model.GamePlayerType;

import java.time.Instant;
import java.util.Set;

public interface GameQuery {

    /**
     * La partie ({@link com.joutio.game.domain.model.Game}), puis chacun de ses événements en
     * {@code EventEnvelope<GameEvent>} versionné par sa séquence ({@code GameProjection}).
     */
    record GetGameQuery(String gameId) implements GameQuery {
    }

    /** Parties en cours du joueur ({@code List<Game>}, humain ou bot), les plus récentes d'abord. Lue une fois. */
    record GetActiveGamesQuery(String playerId) implements GameQuery {
    }

    /** Bilan des duels terminés de {@code playerId} contre {@code againstId} ({@link com.joutio.game.domain.model.HeadToHead}). */
    record GetHeadToHeadQuery(String playerId, String againstId) implements GameQuery {
    }

    /**
     * L'historique d'un joueur en {@link com.joutio.game.domain.model.PlayerGamesPage} de parties,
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
