-- La partie est servie telle quelle aux joueurs puis tenue à jour par ses événements : elle porte la séquence du
-- dernier événement appliqué et tout l'état du duel (intro, abandon, annulation, instants de chaque manche).
ALTER TABLE public.game_entry
    ADD COLUMN version        bigint                NOT NULL DEFAULT 0,
    ADD COLUMN forfeiter_id   character varying(255),
    ADD COLUMN cancel_reason  character varying(32),
    ADD COLUMN first_round_at timestamp without time zone;

ALTER TABLE public.round_entry
    ADD COLUMN shown_at      timestamp without time zone,
    ADD COLUMN reveal_at     timestamp without time zone,
    ADD COLUMN closed_at     timestamp without time zone,
    ADD COLUMN next_round_at timestamp without time zone;

-- Plus de liste vivante : les parties en cours se lisent une fois.
DROP TABLE public.list_version;
