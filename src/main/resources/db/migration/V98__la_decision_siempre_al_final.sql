-- La Decisión, si está, va siempre al final (04/12/2026). Ver specs/Ready/decision-siempre-al-final.md.
--
-- Desde la V95 cada vacante elige sus etapas y su orden, y la única regla de orden era que el
-- Perfil Integral fuera primero (etapa.fija_primera). La Decisión se podía poner en medio, donde
-- decide con notas a medias. Desde aquí sigue siendo opcional, pero si una vacante la tiene, va la
-- última: igual que fija_primera, una marca del catálogo para que una etapa futura pueda llevarla
-- sin tocar código.
--
-- Los recorridos guardados no se tocan: ninguno tiene la Decisión en medio. La regla la exige el
-- servicio al guardar (PUT /api/v1/panel/vacantes/{id}/etapas).

ALTER TABLE etapa
    ADD COLUMN fija_ultima boolean NOT NULL DEFAULT false;

UPDATE etapa SET fija_ultima = (codigo = 'DECISION');

-- Como máximo una etapa del catálogo va siempre la última: dos no pueden ir las dos al final.
CREATE UNIQUE INDEX etapa_una_sola_fija_ultima ON etapa (fija_ultima) WHERE fija_ultima;

COMMENT ON COLUMN etapa.fija_ultima IS
    'Si el recorrido de una vacante tiene esta etapa, va siempre la última (V98). Se puede quitar, '
    'pero no mover. Solo la Decisión; como máximo una etapa del catálogo.';
