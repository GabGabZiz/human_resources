UPDATE trio_item
SET comment = 'Justificación no registrada en el modelo anterior'
WHERE comment IS NULL OR btrim(comment) = '';

ALTER TABLE trio_item
    ALTER COLUMN comment SET NOT NULL,
    ADD CONSTRAINT ck_trio_item_comment_not_blank
        CHECK (btrim(comment) <> '');
