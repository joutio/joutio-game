package com.joutio.game.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Bornes du bonus de vitesse : un temps négatif (dérive d'horloge client) ne doit pas
 * dépasser le bonus maximum, pour garantir un score de duel ≤ 160.
 */
class RulesTest {

    @Test
    void normalSpeedBonus_isWithinBounds() {
        assertEquals(Rules.MAX_SPEED_BONUS, Rules.calculateSpeedBonus(0, false));
        assertEquals(0, Rules.calculateSpeedBonus(Rules.MAX_SPEED_BONUS, false));
        assertEquals(0, Rules.calculateSpeedBonus(999, false));
        assertEquals(Rules.MAX_SPEED_BONUS, Rules.calculateSpeedBonus(-5, false));
    }

    @Test
    void bonusSpeedBonus_isWithinBounds() {
        assertEquals(Rules.MAX_SPEED_BONUS_BONUS_QUESTION, Rules.calculateSpeedBonus(0, true));
        assertEquals(0, Rules.calculateSpeedBonus(Rules.MAX_SPEED_BONUS_BONUS_QUESTION, true));
        assertEquals(Rules.MAX_SPEED_BONUS_BONUS_QUESTION, Rules.calculateSpeedBonus(-3, true));
    }

    @Test
    void maxDuelScore_isOneHundredSixty() {
        int normal = 6 * (Rules.POINTS_NORMAL + Rules.MAX_SPEED_BONUS);
        int bonus = Rules.POINTS_BONUS_QUESTION + Rules.MAX_SPEED_BONUS_BONUS_QUESTION;
        assertEquals(160, normal + bonus);
    }
}
