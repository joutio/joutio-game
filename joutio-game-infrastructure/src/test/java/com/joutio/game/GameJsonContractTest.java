package com.joutio.game;

import com.joutio.game.domain.identifier.RoundIdentifier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import org.jmolecules.jackson.JMoleculesModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les identifiants typés voyagent comme leur valeur (bus, event store, REST), dans les deux sens. */
class GameJsonContractTest {

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JMoleculesModule())
            .registerModule(new JavaTimeModule());

    @Test
    void identifiersAreWrittenAndReadAsPlainStrings() throws Exception {
        GameEvent.QuestionAnsweredEvent event = new GameEvent.QuestionAnsweredEvent(new GameIdentifier("game-1"),
                RoundIdentifier.ROUND_1, new QuestionIdentifier("q-1"), new PlayerIdentifier("p-1"),
                com.joutio.game.domain.model.PlayerType.HUMAN, null, false, Instant.EPOCH, 0, 0);

        JsonNode json = mapper.valueToTree(event);

        assertTrue(json.get("gameId").isTextual());
        assertEquals("game-1", json.get("gameId").asText());
        assertEquals("q-1", json.get("questionId").asText());
        assertEquals("p-1", json.get("playerId").asText());
        assertEquals(event, mapper.treeToValue(json, GameEvent.QuestionAnsweredEvent.class));
    }

    @Test
    void identifiersAreReadFromPlainStrings() throws Exception {
        assertEquals(new TopicIdentifier("topic-1"), mapper.readValue("\"topic-1\"", TopicIdentifier.class));
    }
}
