package com.joutio.game.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlayerIdentifierTest {

    @Test
    void blankOrMissingValueIsRejected() {
        assertThrows(IdentifierProblems.InvalidIdentifierProblem.class, () -> new PlayerIdentifier(" "));
        assertThrows(IdentifierProblems.InvalidIdentifierProblem.class, () -> new PlayerIdentifier(null));
    }

    @Test
    void printsItsValue() {
        assertEquals("player-1", new PlayerIdentifier("player-1").toString());
    }
}
