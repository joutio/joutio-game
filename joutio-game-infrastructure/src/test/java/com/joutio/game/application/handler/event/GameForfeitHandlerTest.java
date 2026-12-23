package com.joutio.game.application.handler.event;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.query.Game;
import com.joutio.player.domain.event.PlayerPresenceEvent.PlayerWentOfflineEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GameForfeitHandlerTest {

    private final GameRepositoryPort repository = mock(GameRepositoryPort.class);
    private final CommandGateway commandGateway = mock(CommandGateway.class);
    private final GameForfeitHandler handler = new GameForfeitHandler(repository, commandGateway);

    @Test
    void aPlayerGoingOfflineForfeitsTheDuel() {
        PlayerIdentifier playerId = new PlayerIdentifier("player-1");
        Game game = mock(Game.class);
        when(game.gameId()).thenReturn(new GameIdentifier("game-1"));
        when(repository.findActiveHumanGame(playerId)).thenReturn(Optional.of(game));

        handler.on(wentOffline(Instant.now()));

        verify(commandGateway).send(new GameCommand.ForfeitGameCommand(new GameIdentifier("game-1"), playerId));
    }

    @Test
    void aReplayedDepartureForfeitsNothing() {
        handler.on(wentOffline(Instant.now().minus(Duration.ofHours(1))));

        verifyNoInteractions(repository, commandGateway);
    }

    private static PlayerWentOfflineEvent wentOffline(Instant at) {
        return new PlayerWentOfflineEvent(new com.joutio.player.domain.identifier.PlayerIdentifier("player-1"), at);
    }
}
