package com.joutio.game.infrastructure.in.scheduler;

import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import com.github.kagkarlsson.scheduler.task.schedule.FixedDelay;
import com.joutio.game.application.service.GameStallService;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Balayeurs planifiés en tâches récurrentes db-scheduler : une seule réplique exécute chaque
 * passage (verrou par ligne de {@code scheduled_tasks}).
 */
@Configuration
@PrimaryAdapter
public class SweepTaskConfiguration {

    private static final Duration SWEEP_INTERVAL = Duration.ofMinutes(1);

    @Bean
    public RecurringTask<Void> gameStallSweepTask(GameStallService gameStall) {
        return Tasks.recurring("game-stall-sweep", FixedDelay.of(SWEEP_INTERVAL))
                .execute((instance, context) -> gameStall.cancelStalledGames());
    }
}
