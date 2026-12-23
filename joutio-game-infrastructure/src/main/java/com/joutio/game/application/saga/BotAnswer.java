package com.joutio.game.application.saga;

import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.BotDifficulty;
import com.joutio.game.domain.model.Choice;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.random.RandomGenerator;

/**
 * La réponse que le bot donnera à une manche : juste avec la probabilité de sa difficulté, dans sa fenêtre de délai
 * après la révélation.
 *
 * @param thinkingMs temps de réflexion tiré, envoyé comme le temps mesuré d'un client
 * @param answerAt   instant de l'envoi : la révélation plus le temps de réflexion
 */
public record BotAnswer(RoundIdentifier round, Choice choice, long thinkingMs, Instant answerAt) {

    public static BotAnswer draw(RoundIdentifier round, BotDifficulty difficulty, Choice correctAnswer,
                                 Instant revealedAt, RandomGenerator random) {
        Choice choice = correctAnswer;
        if (random.nextDouble() >= difficulty.correctProbability()) {
            choice = wrongAnswer(correctAnswer, random);
        }
        long delayMs = random.nextLong(difficulty.minAnswerDelayMillis(), difficulty.maxAnswerDelayMillis() + 1);
        return new BotAnswer(round, choice, delayMs, revealedAt.plus(Duration.ofMillis(delayMs)));
    }

    private static Choice wrongAnswer(Choice correctAnswer, RandomGenerator random) {
        Choice[] wrong = Arrays.stream(Choice.values())
                .filter(choice -> choice != correctAnswer)
                .toArray(Choice[]::new);
        return wrong[random.nextInt(wrong.length)];
    }
}
