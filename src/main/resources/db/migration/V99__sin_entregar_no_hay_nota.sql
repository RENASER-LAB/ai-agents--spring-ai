-- Sin entregar la evaluación no hay nota del Perfil Integral (08/12/2026).
--
-- Con preguntas propias (método PUNTOS), lo no respondido de quien no entregó contaba como 0: la
-- criba de la tanda armó el retrato de gente que aún no había respondido y guardó una nota con la
-- evaluación a cero, y los recálculos sin IA la volvieron a firmar. Así quedaron 24 notas en las
-- vacantes 22, 23 y 26 con la evaluación PENDIENTE, EN_CURSO o VENCIDA. La regla de la V66 (AC-09)
-- dice lo contrario: sin todas las abiertas no hay nota. Desde aquí el código ya no la escribe
-- (PuenteCalificacionIaImpl.recalcularNotaDeLaEtapa); esto quita las que quedaron.
--
-- Se quitan la nota y el grupo, que es un corte sobre esa nota: sin nota no hay grupo, y el
-- ranking ya sabe pintar ese hueco. El retrato, las notas de las respuestas y el estado de cada
-- postulación no se tocan: nadie cambia de etapa por esto. Cuando entregue, se califica como
-- siempre y la nota vuelve a salir.
--
-- Solo PUNTOS. Con el banco sin método lo no respondido no suma ningún cero y la nota es la del
-- currículum a solas (la criba de un currículum suelto), así que sus notas sin entregar son
-- correctas; y CRITERIOS ya exigía todas las respuestas calificadas.

UPDATE postulacion p
   SET grupo_prioridad = NULL
  FROM evaluacion e
  JOIN version_banco vb ON vb.id = e.version_banco_nivel_id
 WHERE p.evaluacion_id = e.id
   AND vb.metodo_calificacion = 'PUNTOS'
   AND e.estado <> 'TERMINADA'
   AND EXISTS (SELECT 1 FROM nota_etapa ne
                WHERE ne.postulacion_id = p.id AND ne.etapa_codigo = 'PERFIL_INTEGRAL');

DELETE FROM nota_etapa ne
 USING postulacion p, evaluacion e, version_banco vb
 WHERE ne.postulacion_id = p.id
   AND ne.etapa_codigo = 'PERFIL_INTEGRAL'
   AND p.evaluacion_id = e.id
   AND vb.id = e.version_banco_nivel_id
   AND vb.metodo_calificacion = 'PUNTOS'
   AND e.estado <> 'TERMINADA';
