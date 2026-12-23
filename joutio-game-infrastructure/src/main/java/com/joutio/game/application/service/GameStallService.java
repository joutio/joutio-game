package com.joutio.game.application.service;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.application.saga.Deadline;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.model.CancelReason;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.jmolecules.ddd.annotation.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Filet des parties dont la deadline de manche (en mémoire) a été perdue avec son pod : une partie
 * en cours sans activité depuis {@link Deadline#GAME_STALL} est annulée
 * ({@link CancelReason#GAME_STALLED}) plutôt que d'attendre {@code GAME_EXPIRED} (24 h).
 * Commande idempotente (sans effet sur une partie close). Planifié par {@code SweepTaskConfiguration}.
 */
@Service
@Component
public class GameStallService {

    private static final Logger logger = LoggerFactory.getLogger(GameStallService.class);

    private final GameRepositoryPort gameRepositoryPort;
    private final CommandGateway commandGateway;

    public GameStallService(GameRepositoryPort gameRepositoryPort, CommandGateway commandGateway) {
        this.gameRepositoryPort = gameRepositoryPort;
        this.commandGateway = commandGateway;
    }

    public void cancelStalledGames() {
        gameRepositoryPort.findStalledGames(Instant.now().minus(Deadline.GAME_STALL))
                .forEach(gameId -> {
                    logger.warn("Partie bloquée, annulation: gameId={}", gameId);
                    commandGateway.send(new GameCommand.CancelGameCommand(gameId, CancelReason.GAME_STALLED))
                            .exceptionally(error -> {
                                logger.debug("Annulation de partie bloquée ignorée: gameId={} ({})",
                                        gameId, error.getMessage());
                                return null;
                            });
                });
    }
}
