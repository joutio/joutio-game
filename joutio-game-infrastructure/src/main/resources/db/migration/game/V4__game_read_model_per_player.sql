-- Le modèle de lecture des parties, une ligne par fait lu : la partie, chacun de ses joueurs vu de son côté (son
-- historique), chaque manche, chaque réponse. Remplace les colonnes player1_*/player2_* ; remise à zéro sans reprise.
DROP TABLE public.round_entry;
DROP TABLE public.game_entry;

CREATE TABLE public.game_entry (
    game_id           character varying(255) NOT NULL,
    version           bigint                 NOT NULL,
    topic_id          character varying(255) NOT NULL,
    bot_difficulty    character varying(10),
    status            character varying(20)  NOT NULL,
    winner_id         character varying(255),
    forfeiter_id      character varying(255),
    cancel_reason     character varying(32),
    created_at        timestamp without time zone NOT NULL,
    started_at        timestamp without time zone,
    first_round_at    timestamp without time zone,
    ended_at          timestamp without time zone,
    last_scheduled_at timestamp without time zone NOT NULL,
    CONSTRAINT game_entry_pkey PRIMARY KEY (game_id)
);

CREATE INDEX idx_game_status_last_scheduled ON public.game_entry (status, last_scheduled_at);
CREATE INDEX idx_game_topic ON public.game_entry (topic_id);

CREATE TABLE public.game_participant (
    id             character varying(300) NOT NULL,
    game_id        character varying(255) NOT NULL,
    participant_id character varying(10)  NOT NULL,
    player_id      character varying(255) NOT NULL,
    player_name    character varying(255) NOT NULL,
    player_type    character varying(10)  NOT NULL,
    rating         integer,
    score          integer                NOT NULL,
    opponent_id    character varying(255) NOT NULL,
    opponent_type  character varying(10)  NOT NULL,
    topic_id       character varying(255) NOT NULL,
    outcome        character varying(20)  NOT NULL,
    status         character varying(20)  NOT NULL,
    created_at     timestamp without time zone NOT NULL,
    CONSTRAINT game_participant_pkey PRIMARY KEY (id),
    CONSTRAINT fk_participant_game FOREIGN KEY (game_id) REFERENCES public.game_entry (game_id) ON DELETE CASCADE
);

CREATE INDEX idx_participant_game ON public.game_participant (game_id);
CREATE INDEX idx_participant_player_created ON public.game_participant (player_id, created_at);
CREATE INDEX idx_participant_player_opponent ON public.game_participant (player_id, opponent_id, outcome);

CREATE TABLE public.round_entry (
    id                 character varying(300)  NOT NULL,
    game_id            character varying(255)  NOT NULL,
    round              character varying(10)   NOT NULL,
    question_id        character varying(255)  NOT NULL,
    correct_answer     character varying(5)    NOT NULL,
    translations       jsonb                   NOT NULL,
    image_url          character varying(2048),
    difficulty         character varying(32),
    status             character varying(20)   NOT NULL,
    shown_at           timestamp without time zone,
    reveal_at          timestamp without time zone,
    revealed_at        timestamp without time zone,
    answer_deadline_at timestamp without time zone,
    closed_at          timestamp without time zone,
    next_round_at      timestamp without time zone,
    CONSTRAINT round_entry_pkey PRIMARY KEY (id),
    CONSTRAINT fk_round_game FOREIGN KEY (game_id) REFERENCES public.game_entry (game_id) ON DELETE CASCADE
);

CREATE INDEX idx_round_game ON public.round_entry (game_id);

CREATE TABLE public.round_answer (
    id             character varying(320) NOT NULL,
    round_id       character varying(300) NOT NULL,
    participant_id character varying(10)  NOT NULL,
    player_id      character varying(255) NOT NULL,
    choice         character varying(5),
    points         integer                NOT NULL,
    time_ms        bigint                 NOT NULL,
    CONSTRAINT round_answer_pkey PRIMARY KEY (id),
    CONSTRAINT fk_answer_round FOREIGN KEY (round_id) REFERENCES public.round_entry (id) ON DELETE CASCADE
);

CREATE INDEX idx_answer_round ON public.round_answer (round_id);
CREATE INDEX idx_answer_player ON public.round_answer (player_id);
