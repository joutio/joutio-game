package com.joutio.game.application.service;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.command.GameCommand;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.model.CancelReason;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GameStallServiceTest {

    private final GameRepositoryPort repository = mock(GameRepositoryPort.class);
    private final CommandGateway commandGateway = mock(CommandGateway.class);
    private final GameStallService service = new GameStallService(repository, commandGateway);

    @Test
    void sweepCancelsStalledGames() {
        when(repository.findStalledGames(any(Instant.class))).thenReturn(List.of(new GameIdentifier("game-1")));
        when(commandGateway.send(any())).thenReturn(CompletableFuture.completedFuture(null));

        service.cancelStalledGames();

        verify(commandGateway).send(new GameCommand.CancelGameCommand(new GameIdentifier("game-1"), CancelReason.GAME_STALLED));
    }

    @Test
    void sweepIsNoOpWithoutStalledGames() {
        when(repository.findStalledGames(any(Instant.class))).thenReturn(List.of());

        service.cancelStalledGames();

        verifyNoInteractions(commandGateway);
    }
}
