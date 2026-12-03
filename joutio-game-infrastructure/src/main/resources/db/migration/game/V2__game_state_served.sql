-- La partie est servie telle quelle aux joueurs puis tenue à jour par ses événements : elle porte la séquence du
-- dernier événement appliqué et tout l'état du duel (intro, abandon, annulation, instants de chaque manche).
-- `version` existait sans être tenue : elle devient la séquence, 0 pour les parties déjà écrites.
UPDATE public.game_entry SET version = 0 WHERE version IS NULL;

ALTER TABLE public.game_entry
    ALTER COLUMN version SET DEFAULT 0,
    ALTER COLUMN version SET NOT NULL,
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
