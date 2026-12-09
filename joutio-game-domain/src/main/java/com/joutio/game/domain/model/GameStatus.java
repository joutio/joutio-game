package com.joutio.game.domain.model;

/**
 * Statut d'une partie. Elle démarre dès sa création : la salle a garanti la présence des deux joueurs.
 * <ul>
 *   <li>{@link #IN_PROGRESS} : manches en cours ;</li>
 *   <li>{@link #FINISHED} : terminée, au score ou par abandon ;</li>
 *   <li>{@link #CANCELED} : annulée sans vainqueur ({@link CancelReason}).</li>
 * </ul>
 */
public enum GameStatus {
    IN_PROGRESS,
    FINISHED,
    CANCELED
}
