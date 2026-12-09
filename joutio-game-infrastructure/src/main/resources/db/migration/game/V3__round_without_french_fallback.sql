-- La manche servie ne porte plus de repli en français : le client lit les contenus localisés (translations).
ALTER TABLE public.round_entry
    DROP COLUMN question_text,
    DROP COLUMN answers,
    DROP COLUMN image_alt;
