package com.joutio.game.infrastructure.out.persistence.adapter;

import com.joutio.game.application.port.out.GameRepositoryPort;
import com.joutio.game.domain.identifier.GameIdentifier;
import com.joutio.game.domain.identifier.PlayerIdentifier;
import com.joutio.game.domain.identifier.QuestionIdentifier;
import com.joutio.game.domain.identifier.TopicIdentifier;
import com.joutio.game.domain.model.GameStatus;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.RoundStatus;
import com.joutio.game.domain.query.Game;
import com.joutio.game.domain.query.GameOutcome;
import com.joutio.game.domain.query.HeadToHead;
import com.joutio.game.infrastructure.out.persistence.entity.GameJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.GameParticipantJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.GameRoundJpaEntity;
import com.joutio.game.infrastructure.out.persistence.entity.RoundAnswerJpaEntity;
import com.joutio.game.infrastructure.out.persistence.mapper.GameJpaEntityMapper;
import com.joutio.game.infrastructure.out.persistence.repository.GameJpaRepository;
import com.joutio.game.infrastructure.out.persistence.repository.GameParticipantJpaRepository;
import com.joutio.game.infrastructure.out.persistence.repository.GameRoundJpaRepository;
import com.joutio.game.infrastructure.out.persistence.repository.RoundAnswerJpaRepository;
import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.domain.model.search.SortDirection;
import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SortRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
@SecondaryAdapter
public class GameRepositoryAdapter implements GameRepositoryPort {

    private static final String DELETED_PLAYER_NAME = "Joueur supprimé";
    private static final String PLAYER_ID = "playerId";
    private static final SortRequest MOST_RECENT_FIRST = new SortRequest("createdAt", SortDirection.DESC);

    private final GameJpaRepository games;
    private final GameParticipantJpaRepository participants;
    private final GameRoundJpaRepository rounds;
    private final RoundAnswerJpaRepository answers;
    private final JpaSearchAdapter<GameParticipantJpaEntity> history;

    public GameRepositoryAdapter(GameJpaRepository games,
                                 GameParticipantJpaRepository participants,
                                 GameRoundJpaRepository rounds,
                                 RoundAnswerJpaRepository answers) {
        this.games = games;
        this.participants = participants;
        this.rounds = rounds;
        this.answers = answers;
        this.history = new JpaSearchAdapter<>(participants,
                new AnnotationSearchableEntity(GameParticipantJpaEntity.class));
    }

    @Override
    @Transactional
    public void save(Game game) {
        games.save(GameJpaEntityMapper.toEntity(game));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Game> findById(GameIdentifier gameId) {
        return games.findById(gameId.value()).map(GameJpaEntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Game> findActiveHumanGame(PlayerIdentifier playerId) {
        return participants.findFirstByPlayerIdAndStatusAndOpponentTypeOrderByCreatedAtDesc(
                        playerId.value(), GameStatus.IN_PROGRESS, PlayerType.HUMAN.name())
                .map(participant -> GameJpaEntityMapper.toDomain(participant.getGame()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Game> findInProgressGames(PlayerIdentifier playerId) {
        return participants.findByPlayerIdAndStatusOrderByCreatedAtDesc(playerId.value(), GameStatus.IN_PROGRESS)
                .stream()
                .map(participant -> GameJpaEntityMapper.toDomain(participant.getGame()))
                .toList();
    }

    /** La recherche du client, restreinte aux parties du joueur ; plus récentes d'abord sans tri demandé. */
    @Override
    @Transactional(readOnly = true)
    public SearchResponse<Game> findPlayerHistory(PlayerIdentifier playerId, SearchRequest request) {
        List<FilterRequest> filters = new ArrayList<>();
        List<SortRequest> sorts = new ArrayList<>();
        if (request.filters() != null) {
            for (FilterRequest filter : request.filters()) {
                if (!PLAYER_ID.equals(filter.property())) {
                    filters.add(filter);
                }
            }
        }
        filters.add(new FilterRequest(PLAYER_ID, FilterOperator.EQUALS, playerId.value(), null, null));
        if (request.sorts() != null) {
            sorts.addAll(request.sorts());
        }
        if (sorts.isEmpty()) {
            sorts.add(MOST_RECENT_FIRST);
        }

        return history.findAll(new SearchRequest(request.query(), filters, sorts, request.page()))
                .map(participant -> GameJpaEntityMapper.toDomain(participant.getGame()));
    }

    @Override
    @Transactional(readOnly = true)
    public HeadToHead countHeadToHead(PlayerIdentifier playerId, PlayerIdentifier againstId) {
        int wins = countOutcome(playerId, againstId, GameOutcome.WIN);
        int losses = countOutcome(playerId, againstId, GameOutcome.LOSS);
        int draws = countOutcome(playerId, againstId, GameOutcome.DRAW);
        return new HeadToHead(wins + losses + draws, wins, losses, draws);
    }

    @Override
    @Transactional(readOnly = true)
    public int countAnsweredQuestions(PlayerIdentifier playerId, TopicIdentifier topicId) {
        List<RoundAnswerJpaEntity> answered =
                answers.findByPlayerIdAndRoundGameTopicIdAndChoiceIsNotNull(playerId.value(), topicId.value());
        return (int) answered.stream()
                .map(answer -> answer.getRound().getQuestionId())
                .distinct()
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionIdentifier> findPlayedQuestionIds(TopicIdentifier topicId,
                                                          Collection<PlayerIdentifier> playerIds) {
        List<String> players = playerIds.stream().map(PlayerIdentifier::value).toList();
        List<GameRoundJpaEntity> played = rounds.findDistinctByGameTopicIdAndStatusNotAndGameParticipantsPlayerIdIn(
                topicId.value(), RoundStatus.CREATED, players);
        return played.stream()
                .map(GameRoundJpaEntity::getQuestionId)
                .distinct()
                .map(QuestionIdentifier::new)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GameIdentifier> findStalledGames(Instant before) {
        return games.findByStatusAndLastScheduledAtBefore(GameStatus.IN_PROGRESS, before).stream()
                .map(GameJpaEntity::getGameId)
                .map(GameIdentifier::new)
                .toList();
    }

    @Override
    @Transactional
    public void anonymizePlayer(PlayerIdentifier playerId) {
        List<GameParticipantJpaEntity> rows = participants.findByPlayerId(playerId.value());
        for (GameParticipantJpaEntity row : rows) {
            row.setPlayerName(DELETED_PLAYER_NAME);
        }
        participants.saveAll(rows);
    }

    private int countOutcome(PlayerIdentifier playerId, PlayerIdentifier againstId, GameOutcome outcome) {
        return participants.countByPlayerIdAndOpponentIdAndOutcome(playerId.value(), againstId.value(),
                outcome.name());
    }
}
