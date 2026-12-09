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
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.microservice.autoconfigure.jackson.JoutioJMoleculesModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les identifiants typés voyagent comme leur valeur (bus, event store, REST), dans les deux sens. */
class GameJsonContractTest {

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JoutioJMoleculesModule())
            .registerModule(new JavaTimeModule());

    @Test
    void identifiersAreWrittenAndReadAsPlainStrings() throws Exception {
        GameEvent.QuestionAnsweredEvent event = new GameEvent.QuestionAnsweredEvent(new GameIdentifier("game-1"),
                RoundIdentifier.ROUND_1, new QuestionIdentifier("q-1"), new PlayerIdentifier("p-1"),
                PlayerType.HUMAN, null, false, Instant.EPOCH, 0, 0);

        JsonNode json = mapper.valueToTree(event);

        assertTrue(json.get("gameId").isTextual());
        assertEquals("game-1", json.get("gameId").asText());
        assertEquals("q-1", json.get("questionId").asText());
        assertEquals("p-1", json.get("playerId").asText());
        assertEquals(event, mapper.treeToValue(json, GameEvent.QuestionAnsweredEvent.class));
    }

    @Test
    void valueObjectsAreWrittenAndReadAsTheirValue() throws Exception {
        GameEvent.GameCreatedEvent event = new GameEvent.GameCreatedEvent(new GameIdentifier("game-1"),
                new TopicIdentifier("topic-1"), new PlayerIdentifier("p-1"), new PlayerName("Alpha"),
                new PlayerIdentifier("p-2"), new PlayerName("Bravo"), PlayerType.HUMAN,
                GameFixtures.questions(Choice.A), null, null, null, Instant.EPOCH);

        JsonNode json = mapper.valueToTree(event);

        assertEquals("Alpha", json.get("player1Name").asText());
        assertTrue(json.get("questions").isArray());
        JsonNode content = json.get("questions").get(0).get("translations").get("fr");
        assertEquals("Question 0", content.get("text").asText());
        assertEquals("A", content.get("answers").get("A").asText());
        assertEquals(event, mapper.treeToValue(json, GameEvent.GameCreatedEvent.class));
    }

    @Test
    void identifiersAreReadFromPlainStrings() throws Exception {
        assertEquals(new TopicIdentifier("topic-1"), mapper.readValue("\"topic-1\"", TopicIdentifier.class));
    }
}
