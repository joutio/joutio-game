package com.joutio.game.application.saga;

import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.Choice;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotAnswerTest {

    private static final Instant REVEALED_AT = Instant.parse("2026-11-17T10:00:00Z");

    @Test
    void staysWithinTheDifficultyDelayWindow() {
        SplittableRandom random = new SplittableRandom(7);
        for (BotDifficulty difficulty : BotDifficulty.values()) {
            for (int i = 0; i < 500; i++) {
                BotAnswer answer = BotAnswer.draw(RoundIdentifier.ROUND_1, difficulty, Choice.A, REVEALED_AT, random);
                long delayMs = Duration.between(REVEALED_AT, answer.answerAt()).toMillis();
                assertTrue(delayMs >= difficulty.minAnswerDelayMillis(), difficulty + " : " + delayMs);
                assertTrue(delayMs <= difficulty.maxAnswerDelayMillis(), difficulty + " : " + delayMs);
            }
        }
    }

    @Test
    void isReproducibleForTheSameSeed() {
        BotAnswer first = BotAnswer.draw(RoundIdentifier.ROUND_1, BotDifficulty.NORMAL, Choice.B, REVEALED_AT,
                new SplittableRandom(42));
        BotAnswer second = BotAnswer.draw(RoundIdentifier.ROUND_1, BotDifficulty.NORMAL, Choice.B, REVEALED_AT,
                new SplittableRandom(42));
        assertEquals(first, second);
    }

    @Test
    void answersCorrectlyAboutAsOftenAsTheDifficultySays() {
        SplittableRandom random = new SplittableRandom(3);
        int draws = 4000;
        long correct = 0;
        for (int i = 0; i < draws; i++) {
            BotAnswer answer = BotAnswer.draw(RoundIdentifier.ROUND_1, BotDifficulty.HARD, Choice.C, REVEALED_AT, random);
            if (answer.choice() == Choice.C) {
                correct++;
            }
        }
        double rate = (double) correct / draws;
        assertTrue(rate >= 0.80 && rate <= 0.90, "taux : " + rate);
    }
}
