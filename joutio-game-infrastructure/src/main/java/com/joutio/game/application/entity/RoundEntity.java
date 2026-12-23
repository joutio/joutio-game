package com.joutio.game.application.entity;

import com.joutio.game.application.aggregate.GameAggregate;
import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.ParticipantIdentifier;
import com.joutio.game.domain.identifier.RoundIdentifier;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.model.Rules;
import lombok.Getter;
import org.jmolecules.ddd.types.Entity;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/**
 * Une manche de la partie : sa question, son état et les places qui y ont répondu. Elle juge une réponse (justesse,
 * points, temps) ; l'agrégat décide quand elle est recevable.
 *
 * <p>Deux phases : la question est d'abord <b>affichée</b> sans chrono, puis les réponses sont <b>révélées</b> et le
 * chrono court jusqu'à {@code answerDeadlineAt}. Le temps de réponse se mesure depuis {@code revealedAt}.</p>
 */
@Getter
public class RoundEntity implements Entity<GameAggregate, RoundIdentifier> {

    private final RoundIdentifier id;
    private final QuestionEntity question;
    private RoundStatus status = RoundStatus.CREATED;
    private Instant revealedAt;
    private Instant answerDeadlineAt;
    private final Set<ParticipantIdentifier> answered = EnumSet.noneOf(ParticipantIdentifier.class);

    public RoundEntity(RoundIdentifier id, QuestionEntity question) {
        this.id = id;
        this.question = question;
    }

    public void show() {
        this.status = RoundStatus.QUESTION_SHOWN;
    }

    public void reveal(Instant revealedAt, Instant answerDeadlineAt) {
        this.status = RoundStatus.ANSWERABLE;
        this.revealedAt = revealedAt;
        this.answerDeadlineAt = answerDeadlineAt;
    }

    public void close() {
        this.status = RoundStatus.CLOSED;
    }

    public boolean is(RoundStatus expected) {
        return status == expected;
    }

    public boolean hasAnswered(ParticipantIdentifier seat) {
        return answered.contains(seat);
    }

    public void answeredBy(ParticipantIdentifier seat) {
        answered.add(seat);
    }

    /** La réponse de {@code participant} à {@code answeredAt}, jugée : justesse, points (vitesse comprise), temps. */
    public GameEvent.QuestionAnsweredEvent answer(GameIdentifier gameId, ParticipantEntity participant, Choice choice,
                                                  Instant answeredAt) {
        long timeMs = Math.max(0, Duration.between(revealedAt, answeredAt).toMillis());
        boolean correct = question.isCorrect(choice);
        int points = 0;
        if (correct) {
            points = Rules.getBasePoints(id.isBonus()) + Rules.calculateSpeedBonus(timeMs / 1000, id.isBonus());
        }

        return new GameEvent.QuestionAnsweredEvent(
                gameId,
                id,
                question.getId(),
                participant.getPlayerId(),
                participant.getPlayerType(),
                choice,
                correct,
                answeredAt,
                points,
                timeMs
        );
    }
}
