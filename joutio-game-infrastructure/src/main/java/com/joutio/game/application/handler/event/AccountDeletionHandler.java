package com.joutio.game.application.handler.event;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.query.Game;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Suppression d'un compte : ses parties en cours sont annulées ({@link CancelReason#ACCOUNT_DELETED}) et son nom est
 * effacé des parties servies. Les événements de game restent inchangés : l'historique des adversaires est conservé.
 */
@Component
@ProcessingGroup("account-deletion-game")
public class AccountDeletionHandler {

    private final GameRepositoryPort games;
    private final CommandGateway commandGateway;

    public AccountDeletionHandler(GameRepositoryPort games, CommandGateway commandGateway) {
        this.games = games;
        this.commandGateway = commandGateway;
    }

    @EventHandler
    public void on(UserAccountDeletedEvent event) {
        PlayerIdentifier playerId = new PlayerIdentifier(event.userId().value());
        for (Game game : games.findInProgressGames(playerId)) {
            commandGateway.send(new GameCommand.CancelGameCommand(game.gameId(), CancelReason.ACCOUNT_DELETED));
        }
        games.anonymizePlayer(playerId);
    }
}
