-- WhatsApp con un interruptor, sin tener que escribir primero (09/12/2026,
-- specs/Ready/whatsapp-con-un-interruptor.md, «Datos y compatibilidad»).
--
-- Hasta hoy, quien encendía WhatsApp con un número que nunca había escrito al bot quedaba
-- «esperando su mensaje»: un vínculo PENDIENTE por proceso (o uno sin postulación, si no tenía
-- procesos vivos) hasta que escribiera desde ese número. Casi nadie lo hizo: al 08/12/2026 eran
-- 123 personas con vínculos PENDIENTE, 116 ya caducados. Desde ahora encender es siempre un clic
-- y el camino por mensaje desaparece, con sus estados «Envía el mensaje…» y «No nos llegó tu
-- mensaje».
--
-- Esas personas pasan a verlo apagado, sin activarlas de oficio y sin mandarles nada:
--   - sus vínculos PENDIENTE se cierran como REVOCADO con el motivo nuevo CADUCO_SIN_MENSAJE;
--   - su preferencia de WhatsApp queda apagada.
--
-- No se toca a quien tenga algún vínculo ACTIVO: un PENDIENTE suyo es una postulación nueva que
-- el bot aún no confirmó, y sigue su curso con el sondeo de siempre.
--
-- La revocación no viaja al bot (revocacion_enviada_en se marca ya): CADUCO_SIN_MENSAJE no es un
-- motivo de su contrato, y su anuncio caduca solo. Como la BAJA, que tampoco se le revoca.
--
-- Antes de fusionar, contar en producción lo que tocará (se esperan unas 130 personas):
--   SELECT count(DISTINCT v.persona_id), count(*) FROM vinculo_whatsapp v
--    WHERE v.estado = 'PENDIENTE'
--      AND NOT EXISTS (SELECT 1 FROM vinculo_whatsapp a
--                       WHERE a.persona_id = v.persona_id AND a.estado = 'ACTIVO');


-- 1 · El motivo nuevo entra en el catálogo. Soltar el CHECK y volverlo a atar, como la V73.

ALTER TABLE vinculo_whatsapp DROP CONSTRAINT IF EXISTS vinculo_whatsapp_motivo_check;
ALTER TABLE vinculo_whatsapp ADD CONSTRAINT vinculo_whatsapp_motivo_check
    CHECK (motivo_cierre IS NULL OR motivo_cierre IN
           ('DEJAR_DE_RECIBIR', 'CAMBIO_CELULAR', 'PROCESO_TERMINADO', 'BAJA', 'CADUCO_SIN_MENSAJE'));


-- 2 · Su preferencia, apagada. Primero, mientras sus vínculos siguen PENDIENTE y dicen quiénes son.
--     Sin fila no hay nada que apagar: sin fila WhatsApp ya está apagado.

UPDATE preferencia_aviso p
   SET whatsapp_activo = false,
       actualizado_en = now()
 WHERE p.whatsapp_activo
   AND EXISTS (SELECT 1 FROM vinculo_whatsapp v
                WHERE v.persona_id = p.persona_id AND v.estado = 'PENDIENTE')
   AND NOT EXISTS (SELECT 1 FROM vinculo_whatsapp a
                    WHERE a.persona_id = p.persona_id AND a.estado = 'ACTIVO');


-- 3 · Sus vínculos PENDIENTE, cerrados: caducados o no, con postulación o sin ella.

UPDATE vinculo_whatsapp v
   SET estado = 'REVOCADO',
       motivo_cierre = 'CADUCO_SIN_MENSAJE',
       cerrado_en = now(),
       anuncio_proximo_intento_en = NULL,
       revocacion_enviada_en = now(),
       revocacion_proximo_intento_en = NULL
 WHERE v.estado = 'PENDIENTE'
   AND NOT EXISTS (SELECT 1 FROM vinculo_whatsapp a
                    WHERE a.persona_id = v.persona_id AND a.estado = 'ACTIVO');

COMMENT ON COLUMN vinculo_whatsapp.motivo_cierre IS
    'Por qué se cerró: los motivos de /revocaciones del contrato con el bot (DEJAR_DE_RECIBIR, '
    'CAMBIO_CELULAR, PROCESO_TERMINADO), BAJA (vino del bot) y CADUCO_SIN_MENSAJE (V100: esperaba '
    'un mensaje desde el portal que nunca llegó). Los dos últimos no se revocan al bot.';
