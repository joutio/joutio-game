package com.joutio.game.domain.command;

import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.GameQuestions;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.PlayerProgressSnapshot;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

public interface GameCommand {

    GameIdentifier gameId();

    /**
     * Crée une partie avec les deux joueurs déclarés. {@code player2Id} est toujours requis :
     * un duel contre le bot utilise {@code JoutioConstants.SYSTEM_USER_ID} avec
     * {@code player2Type = BOT}.
     *
     * <p>{@code questions} est préparé par l'appelant (salle, appariement ou façade) : la
     * sélection (sujet, langues, nombre) est un I/O inter-service qui ne doit pas s'exécuter
     * dans le handler de commande ; {@link GameQuestions} garantit une question par manche.</p>
     *
     * <p>{@code player1Progress}/{@code player2Progress} figent l'Elo des joueurs à la
     * création : l'écran de résultat l'affiche au lieu de la progression courante du compte.</p>
     */
    @Command
    record CreateGameCommand(
            @TargetAggregateIdentifier GameIdentifier gameId,
            TopicIdentifier topicId,
            PlayerIdentifier player1Id,
            PlayerName player1Name,
            PlayerIdentifier player2Id,
            @Nullable PlayerName player2Name,
            PlayerType player2Type,
            BotDifficulty botDifficulty,
            PlayerProgressSnapshot player1Progress,
            PlayerProgressSnapshot player2Progress,
            GameQuestions questions
    ) implements GameCommand {
    }

    /**
     * Un joueur abandonne une partie en cours : l'adversaire est déclaré vainqueur.
     */
    @Command
    record ForfeitGameCommand(
            @TargetAggregateIdentifier GameIdentifier gameId,
            PlayerIdentifier playerId
    ) implements GameCommand {
    }

    /**
     * Clôt la partie au score (fin normale après le dernier round, ou expiration serveur).
     */
    @Command
    record EndGameCommand(
            @TargetAggregateIdentifier GameIdentifier gameId
    ) implements GameCommand {
    }

    /** Annule la partie sans vainqueur, pour le motif {@code reason}. */
    @Command
    record CancelGameCommand(
            @TargetAggregateIdentifier GameIdentifier gameId,
            CancelReason reason
    ) implements GameCommand {
    }

    @Command
    record StartRoundCommand(
            @TargetAggregateIdentifier GameIdentifier gameId
    ) implements GameCommand {
    }

    /**
     * Révèle les réponses du round courant et arme le chrono. Émise par la saga après
     * la phase de lecture — jamais par le client, afin de rester autoritaire sur le temps.
     */
    @Command
    record RevealQuestionCommand(
            @TargetAggregateIdentifier GameIdentifier gameId
    ) implements GameCommand {
    }

    /**
     * Réponse d'un joueur à la manche {@code round}. Idempotente : un renvoi (réseau instable) pour une manche à
     * laquelle le joueur a déjà répondu est sans effet ; une autre manche que la courante est refusée
     * ({@code RoundMismatchProblem}), un renvoi tardif n'atteint donc jamais la manche suivante.
     */
    @Command
    record AnswerQuestionCommand(
            @TargetAggregateIdentifier GameIdentifier gameId,
            PlayerIdentifier playerId,
            RoundIdentifier round,
            Choice choice,
            /** Réception par le BFF ; pour le bot, l'instant prévu de sa réponse. */
            Instant timestamp,
            /**
             * Temps de réflexion mesuré par le client depuis l'affichage réel des réponses (ms), {@code null} s'il
             * ne l'envoie pas : le temps serveur fait alors foi ({@link Rules#retainedAnswerMs}).
             */
            @Nullable Long clientElapsedMs
    ) implements GameCommand {
    }

    @Command
    record CloseRoundCommand(
            @TargetAggregateIdentifier GameIdentifier gameId
    ) implements GameCommand {
    }

    /** Échéance de {@code round} : chaque participant qui n'a pas répondu reçoit une réponse vide, comptée fausse. */
    @Command
    record ExpireRoundCommand(
            @TargetAggregateIdentifier GameIdentifier gameId,
            RoundIdentifier round
    ) implements GameCommand {
    }
}
