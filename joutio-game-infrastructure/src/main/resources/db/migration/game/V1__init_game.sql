-- Schéma de joutio-game : migrations compressées à la remise à zéro de la prod (2026-12-23).
-- Tables Axon (V0) fournies par le SDK. Une évolution ajoute une migration V2, V3…

CREATE TABLE game_entry (
    game_id character varying(255) NOT NULL,
    version bigint NOT NULL,
    topic_id character varying(255) NOT NULL,
    bot_difficulty character varying(10),
    status character varying(20) NOT NULL,
    winner_id character varying(255),
    forfeiter_id character varying(255),
    cancel_reason character varying(32),
    created_at timestamp without time zone NOT NULL,
    started_at timestamp without time zone,
    first_round_at timestamp without time zone,
    ended_at timestamp without time zone,
    last_scheduled_at timestamp without time zone NOT NULL
);

CREATE TABLE game_participant (
    id character varying(300) NOT NULL,
    game_id character varying(255) NOT NULL,
    participant_id character varying(10) NOT NULL,
    player_id character varying(255) NOT NULL,
    player_name character varying(255) NOT NULL,
    player_type character varying(10) NOT NULL,
    rating integer,
    score integer NOT NULL,
    opponent_id character varying(255) NOT NULL,
    opponent_type character varying(10) NOT NULL,
    topic_id character varying(255) NOT NULL,
    outcome character varying(20) NOT NULL,
    status character varying(20) NOT NULL,
    created_at timestamp without time zone NOT NULL
);

CREATE TABLE round_answer (
    id character varying(320) NOT NULL,
    round_id character varying(300) NOT NULL,
    participant_id character varying(10) NOT NULL,
    player_id character varying(255) NOT NULL,
    choice character varying(5),
    points integer NOT NULL,
    time_ms bigint NOT NULL
);

CREATE TABLE round_entry (
    id character varying(300) NOT NULL,
    game_id character varying(255) NOT NULL,
    round character varying(10) NOT NULL,
    question_id character varying(255) NOT NULL,
    correct_answer character varying(5) NOT NULL,
    translations jsonb NOT NULL,
    image_url character varying(2048),
    difficulty character varying(32),
    status character varying(20) NOT NULL,
    shown_at timestamp without time zone,
    reveal_at timestamp without time zone,
    revealed_at timestamp without time zone,
    answer_deadline_at timestamp without time zone,
    closed_at timestamp without time zone,
    next_round_at timestamp without time zone
);

ALTER TABLE game_entry
    ADD CONSTRAINT game_entry_pkey PRIMARY KEY (game_id);

ALTER TABLE game_participant
    ADD CONSTRAINT game_participant_pkey PRIMARY KEY (id);

ALTER TABLE round_answer
    ADD CONSTRAINT round_answer_pkey PRIMARY KEY (id);

ALTER TABLE round_entry
    ADD CONSTRAINT round_entry_pkey PRIMARY KEY (id);

CREATE INDEX idx_answer_player ON round_answer USING btree (player_id);

CREATE INDEX idx_answer_round ON round_answer USING btree (round_id);

CREATE INDEX idx_game_status_last_scheduled ON game_entry USING btree (status, last_scheduled_at);

CREATE INDEX idx_game_topic ON game_entry USING btree (topic_id);

CREATE INDEX idx_participant_game ON game_participant USING btree (game_id);

CREATE INDEX idx_participant_player_created ON game_participant USING btree (player_id, created_at);

CREATE INDEX idx_participant_player_opponent ON game_participant USING btree (player_id, opponent_id, outcome);

CREATE INDEX idx_round_game ON round_entry USING btree (game_id);

ALTER TABLE round_answer
    ADD CONSTRAINT fk_answer_round FOREIGN KEY (round_id) REFERENCES round_entry(id) ON DELETE CASCADE;

ALTER TABLE game_participant
    ADD CONSTRAINT fk_participant_game FOREIGN KEY (game_id) REFERENCES game_entry(game_id) ON DELETE CASCADE;

ALTER TABLE round_entry
    ADD CONSTRAINT fk_round_game FOREIGN KEY (game_id) REFERENCES game_entry(game_id) ON DELETE CASCADE;
