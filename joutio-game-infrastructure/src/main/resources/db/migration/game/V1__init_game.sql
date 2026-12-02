-- Joutio game : schéma initial (compressé avant l'ouverture publique).

-- Parties : une ligne par partie, scores et vainqueur.
CREATE TABLE public.game_entry (
    game_id        character varying(255) NOT NULL,
    topic_id       character varying(255) NOT NULL,
    player1_id     character varying(255) NOT NULL,
    player1_name   character varying(255) NOT NULL,
    player2_id     character varying(255) NOT NULL,
    player2_name   character varying(255) NOT NULL,
    player2type    character varying(10)  NOT NULL,
    bot_difficulty character varying(10),
    status         character varying(20)  NOT NULL,
    player1_score  integer DEFAULT 0,
    player2_score  integer DEFAULT 0,
    winner_id      character varying(255),
    created_at     timestamp without time zone NOT NULL,
    started_at     timestamp without time zone,
    ended_at       timestamp without time zone,
    version        bigint,
    player1_rating integer,
    player2_rating integer,
    CONSTRAINT game_entry_pkey PRIMARY KEY (game_id)
);

-- Manches d'une partie. Le contenu de la question (answers, translations, image, difficulté) est figé au moment
-- de la partie : l'écran résultat montre la question telle qu'elle a été jouée, pas son état actuel dans theme.
CREATE TABLE public.round_entry (
    id                 character varying(255)  NOT NULL,
    game_id            character varying(255)  NOT NULL,
    round              character varying(10)   NOT NULL,
    question_id        character varying(255)  NOT NULL,
    question_text      character varying(1000) NOT NULL,
    correct_answer     character varying(5)    NOT NULL,
    player1_choice     character varying(5),
    player1_time_ms    bigint,
    player1_points     integer DEFAULT 0,
    player2_choice     character varying(5),
    player2_time_ms    bigint,
    player2_points     integer DEFAULT 0,
    status             character varying(20)   NOT NULL,
    revealed_at        timestamp without time zone,
    answer_deadline_at timestamp without time zone,
    answers            jsonb NOT NULL DEFAULT '{}'::jsonb,
    translations       jsonb NOT NULL DEFAULT '{}'::jsonb,
    image_url          character varying(2048),
    image_alt          character varying(2048),
    difficulty         character varying(32),
    CONSTRAINT round_entry_pkey PRIMARY KEY (id),
    CONSTRAINT fk_round_game FOREIGN KEY (game_id) REFERENCES public.game_entry (game_id) ON DELETE CASCADE
);

CREATE INDEX idx_round_game_id ON public.round_entry USING btree (game_id);

-- Listes en ressource (active-games) : version = compteur par liste et propriétaire.
CREATE TABLE public.list_version (
    list     character varying(40)  NOT NULL,
    owner_id character varying(255) NOT NULL,
    version  bigint                 NOT NULL,
    CONSTRAINT list_version_pkey PRIMARY KEY (list, owner_id)
);

COMMENT ON TABLE public.list_version IS 'Version des listes servies en ressource, incrémentée à chaque entrée ou sortie';
